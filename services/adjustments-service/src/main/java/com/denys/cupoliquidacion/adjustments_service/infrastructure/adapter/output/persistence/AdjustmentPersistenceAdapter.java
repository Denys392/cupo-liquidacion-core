package com.denys.cupoliquidacion.adjustments_service.infrastructure.adapter.output.persistence;

import com.denys.cupoliquidacion.adjustments_service.application.port.output.AdjustmentRepositoryPort;
import com.denys.cupoliquidacion.adjustments_service.domain.enums.AdjustmentStatus;
import com.denys.cupoliquidacion.adjustments_service.domain.enums.AdjustmentType;
import com.denys.cupoliquidacion.adjustments_service.domain.model.Adjustment;
import com.denys.cupoliquidacion.adjustments_service.domain.model.AdjustmentItem;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class AdjustmentPersistenceAdapter implements AdjustmentRepositoryPort {
    private final JdbcClient jdbc;
    public AdjustmentPersistenceAdapter(JdbcClient jdbc) { this.jdbc = jdbc; }

    private record Head(UUID id, UUID dispatchId, UUID accountId, AdjustmentType type,
                        String reason, AdjustmentStatus status, UUID requestedBy, UUID movementId) {}

    private Head mapHead(ResultSet rs, int n) throws SQLException {
        return new Head(rs.getObject("id", UUID.class), rs.getObject("dispatch_id", UUID.class),
            rs.getObject("account_id", UUID.class),
            AdjustmentType.valueOf(rs.getString("adjustment_type")), rs.getString("reason"),
            AdjustmentStatus.valueOf(rs.getString("status")),
            rs.getObject("requested_by", UUID.class),
            rs.getObject("financial_movement_id", UUID.class));
    }

    private Adjustment withItems(Head h) {
        var items = jdbc.sql("SELECT * FROM adjustment_items WHERE adjustment_request_id = ?")
            .param(h.id())
            .query((rs, n) -> new AdjustmentItem(rs.getObject("id", UUID.class),
                rs.getObject("dispatch_item_id", UUID.class),
                rs.getObject("product_id", UUID.class),
                rs.getBigDecimal("quantity"), rs.getBigDecimal("unit_amount")))
            .list();
        return new Adjustment(h.id(), h.dispatchId(), h.accountId(), h.type(), h.reason(),
            h.status(), h.requestedBy(), items, h.movementId());
    }

    @Override
    public void lockDispatch(UUID dispatchId) {
        jdbc.sql("SELECT pg_advisory_xact_lock(hashtext(?))").param(dispatchId.toString())
            .query().singleRow();
    }

    @Override
    public BigDecimal reservedQuantity(UUID dispatchItemId) {
        return jdbc.sql("""
                SELECT COALESCE(SUM(i.quantity), 0)
                FROM adjustment_items i
                JOIN adjustment_requests r ON r.id = i.adjustment_request_id
                WHERE i.dispatch_item_id = ? AND r.status IN ('PENDIENTE','APROBADA')
                """).param(dispatchItemId).query(BigDecimal.class).single();
    }

    @Override
    public void create(Adjustment a) {
        jdbc.sql("""
                INSERT INTO adjustment_requests (id, dispatch_id, account_id, adjustment_type,
                    reason, status, requested_by)
                VALUES (?,?,?,?,?,?,?)
                """).params(a.id(), a.dispatchId(), a.accountId(), a.type().name(),
            a.reason(), a.status().name(), a.requestedBy()).update();
        for (var i : a.items()) {
            jdbc.sql("""
                    INSERT INTO adjustment_items (id, adjustment_request_id, dispatch_item_id,
                        product_id, quantity, unit_amount, total_amount)
                    VALUES (?,?,?,?,?,?,?)
                    """).params(i.id(), a.id(), i.dispatchItemId(), i.productId(),
                i.quantity(), i.unitAmount(), i.total()).update();
        }
    }

    @Override
    public Optional<Adjustment> findById(UUID id) {
        return jdbc.sql("SELECT * FROM adjustment_requests WHERE id = ?")
            .param(id).query(this::mapHead).optional().map(this::withItems);
    }

    @Override
    public boolean markApproveRequested(UUID id, UUID approver, String reason) {
        return jdbc.sql("""
                UPDATE adjustment_requests
                SET approve_requested_at = COALESCE(approve_requested_at, now()),
                    approve_requested_by = COALESCE(approve_requested_by, ?),
                    approve_reason       = COALESCE(approve_reason, ?)
                WHERE id = ? AND status = 'PENDIENTE'
                """).params(approver, reason, id).update() == 1;
    }

    @Override
    @Transactional
    public boolean complete(UUID id, UUID movementId) {
        var intent = jdbc.sql("""
                UPDATE adjustment_requests
                SET status = 'APROBADA', financial_movement_id = ?, processed_at = now()
                WHERE id = ? AND status = 'PENDIENTE'
                RETURNING approve_requested_by, approve_reason
                """).params(movementId, id)
            .query((rs, n) -> new Intent(rs.getObject("approve_requested_by", UUID.class),
                rs.getString("approve_reason")))
            .optional();
        intent.ifPresent(i -> insertDecision(id, "APROBADA", i.by(), i.reason()));
        return intent.isPresent();
    }

    @Override
    @Transactional
    public boolean reject(UUID id, UUID decidedBy, String reason) {
        int n = jdbc.sql("""
                UPDATE adjustment_requests SET status = 'RECHAZADA', processed_at = now()
                WHERE id = ? AND status = 'PENDIENTE' AND approve_requested_at IS NULL
                """).param(id).update();
        if (n == 1) insertDecision(id, "RECHAZADA", decidedBy, reason);
        return n == 1;
    }

    private void insertDecision(UUID requestId, String decision, UUID by, String reason) {
        jdbc.sql("""
                INSERT INTO adjustment_decisions (id, adjustment_request_id, decision, decided_by, reason)
                VALUES (?,?,?,?,?)
                """).params(UUID.randomUUID(), requestId, decision, by, reason).update();
    }

    @Override
    public void clearApproveRequested(UUID id) {
        jdbc.sql("""
                UPDATE adjustment_requests
                SET approve_requested_at = NULL, approve_requested_by = NULL, approve_reason = NULL
                WHERE id = ? AND status = 'PENDIENTE'
                """).param(id).update();
    }

    @Override
    public Optional<Intent> findIntent(UUID id) {
        return jdbc.sql("""
                SELECT approve_requested_by, approve_reason FROM adjustment_requests
                WHERE id = ? AND approve_requested_by IS NOT NULL
                """).param(id)
            .query((rs, n) -> new Intent(rs.getObject("approve_requested_by", UUID.class),
                rs.getString("approve_reason")))
            .optional();
    }

    @Override
    public List<UUID> findStuck(Duration olderThan) {
        return jdbc.sql("""
                SELECT id FROM adjustment_requests
                WHERE status = 'PENDIENTE' AND approve_requested_at IS NOT NULL
                  AND approve_requested_at < ?
                ORDER BY approve_requested_at LIMIT 50
                """).param(OffsetDateTime.now().minus(olderThan)).query(UUID.class).list();
    }

    @Override
    public List<Adjustment> list(UUID dispatchId, AdjustmentStatus status, int page, int size) {
        String st = status == null ? null : status.name();
        return jdbc.sql("""
                SELECT * FROM adjustment_requests
                WHERE (?::uuid IS NULL OR dispatch_id = ?::uuid)
                  AND (?::text IS NULL OR status = ?::text)
                ORDER BY requested_at DESC LIMIT ? OFFSET ?
                """).params(dispatchId, dispatchId, st, st, size, page * size)
            .query(this::mapHead).list().stream().map(this::withItems).toList();
    }

    @Override
    public long count(UUID dispatchId, AdjustmentStatus status) {
        String st = status == null ? null : status.name();
        return jdbc.sql("""
                SELECT count(*) FROM adjustment_requests
                WHERE (?::uuid IS NULL OR dispatch_id = ?::uuid)
                  AND (?::text IS NULL OR status = ?::text)
                """).params(dispatchId, dispatchId, st, st).query(Long.class).single();
    }

    @Override
    public boolean hasActiveForDispatch(UUID dispatchId) {
        return jdbc.sql("""
        SELECT EXISTS (SELECT 1 FROM adjustment_requests
                       WHERE dispatch_id = ? AND status IN ('PENDIENTE','APROBADA'))
        """).param(dispatchId).query(Boolean.class).single();
    }
}
