package com.denys.cupoliquidacion.dispatch_service.infrastructure.adapter.output.persistence;

import com.denys.cupoliquidacion.dispatch_service.application.port.output.DispatchRepositoryPort;
import com.denys.cupoliquidacion.dispatch_service.domain.enums.DispatchStatus;
import com.denys.cupoliquidacion.dispatch_service.domain.model.Dispatch;
import com.denys.cupoliquidacion.dispatch_service.domain.model.DispatchItem;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class DispatchPersistenceAdapter implements DispatchRepositoryPort {
    private final JdbcClient jdbc;
    public DispatchPersistenceAdapter(JdbcClient jdbc) { this.jdbc = jdbc; }
    public Optional<Dispatch> findByIdForUpdate(UUID id) { return load(id, true); }
    public Optional<Dispatch> findById(UUID id) { return load(id, false); }

    private Optional<Dispatch> load(UUID id, boolean lock) {
        var head = jdbc.sql("SELECT * FROM dispatches WHERE id = ?" + (lock ? " FOR UPDATE" : ""))
            .param(id).query(this::mapHead).optional();
        return head.map(h -> withItems(h));
    }

    private record Head(UUID id, String code, UUID accountId, UUID userId, LocalDate date,
                        DispatchStatus status, UUID movementId, OffsetDateTime confirmedAt) {}

    private Head mapHead(ResultSet rs, int n) throws SQLException {
        return new Head(rs.getObject("id", UUID.class), rs.getString("code"),
            rs.getObject("account_id", UUID.class), rs.getObject("responsible_user_id", UUID.class),
            rs.getObject("dispatch_date", LocalDate.class),
            DispatchStatus.valueOf(rs.getString("status")),
            rs.getObject("financial_movement_id", UUID.class),
            rs.getObject("confirmed_at", OffsetDateTime.class));
    }

    public void create(Dispatch d) {
        jdbc.sql("""
                INSERT INTO dispatches (id, code, account_id, responsible_user_id,
                    dispatch_date, status, total_amount)
                VALUES (?,?,?,?,?,?,?)
                """).params(d.id(), d.code(), d.accountId(), d.responsibleUserId(),
            d.dispatchDate(), d.status().name(), d.total()).update();
        for (var i : d.items()) {
            jdbc.sql("""
                    INSERT INTO dispatch_items (id, dispatch_id, product_id,
                        product_code_snapshot, product_name_snapshot, quantity, unit_price, subtotal)
                    VALUES (?,?,?,?,?,?,?,?)
                    """).params(i.id(), d.id(), i.productId(), i.productCode(),
                i.productName(), i.quantity(), i.unitPrice(), i.subtotal()).update();
        }
    }

    private Dispatch withItems(Head h) {
        var items = jdbc.sql("SELECT * FROM dispatch_items WHERE dispatch_id = ?").param(h.id())
            .query((rs, n) -> new DispatchItem(rs.getObject("id", UUID.class),
                rs.getObject("product_id", UUID.class), rs.getString("product_code_snapshot"),
                rs.getString("product_name_snapshot"), rs.getBigDecimal("quantity"),
                rs.getBigDecimal("unit_price"))).list();
        return new Dispatch(h.id(), h.code(), h.accountId(), h.userId(), h.date(),
            h.status(), items, h.movementId(), h.confirmedAt());
    }

    public void markConfirmed(UUID id, UUID movementId) {
        jdbc.sql("""
            UPDATE dispatches SET status = 'CONFIRMADO', financial_movement_id = ?,
                confirmed_at = now() WHERE id = ?
            """).params(movementId, id).update();
    }

    public List<Dispatch> list(UUID accountId, DispatchStatus status, int page, int size) {
        return jdbc.sql("""
            SELECT * FROM dispatches
            WHERE (?::uuid IS NULL OR account_id = ?::uuid)
              AND (?::text IS NULL OR status = ?::text)
            ORDER BY dispatch_date DESC, code LIMIT ? OFFSET ?
            """).params(accountId, accountId, status == null ? null : status.name(),
                status == null ? null : status.name(), size, page * size)
            .query(this::mapHead).list().stream().map(this::withItems).toList();
    }

    public long count(UUID accountId, DispatchStatus status) {
        return jdbc.sql("""
            SELECT count(*) FROM dispatches
            WHERE (?::uuid IS NULL OR account_id = ?::uuid)
              AND (?::text IS NULL OR status = ?::text)
            """).params(accountId, accountId, status == null ? null : status.name(),
            status == null ? null : status.name()).query(Long.class).single();
    }

    @Override
    public void markConfirmRequested(UUID id) {
        jdbc.sql("""
            UPDATE dispatches
            SET confirm_requested_at = COALESCE(confirm_requested_at, now())
            WHERE id = ?
            """).param(id).update();
    }

    @Override
    public void clearConfirmRequested(UUID id) {
        jdbc.sql("""
            UPDATE dispatches
            SET confirm_requested_at = NULL
            WHERE id = ?
            """).param(id).update();
    }

    @Override
    public List<UUID> findStuck(Duration olderThan) {
        OffsetDateTime cutoff = OffsetDateTime.now().minus(olderThan);
        return jdbc.sql("""
            SELECT id
            FROM dispatches
            WHERE status = 'PENDIENTE'
              AND confirm_requested_at IS NOT NULL
              AND confirm_requested_at < ?
            ORDER BY confirm_requested_at
            LIMIT 50
            """).param(cutoff).query(UUID.class).list();
    }

    @Override
    public void markCancelRequested(UUID id, String reason, UUID by) {
        jdbc.sql("""
        UPDATE dispatches SET cancel_requested_at = COALESCE(cancel_requested_at, now()),
               cancel_requested_by = COALESCE(cancel_requested_by, ?),
               cancel_reason = COALESCE(cancel_reason, ?)
        WHERE id = ? AND status = 'CONFIRMADO'
        """).params(by, reason, id).update();
    }

    @Override
    public void clearCancelRequested(UUID id) {
        jdbc.sql("""
        UPDATE dispatches SET cancel_requested_at = NULL, cancel_requested_by = NULL, cancel_reason = NULL
        WHERE id = ? AND status = 'CONFIRMADO'
        """).params(id).update();
    }

    @Override
    public void markCancelled(UUID id, UUID movementId) {
        jdbc.sql("""
        UPDATE dispatches SET status = 'CANCELADO', cancellation_movement_id = ?, cancelled_at = now()
        WHERE id = ? AND status = 'CONFIRMADO'
        """).params(movementId, id).update();
    }

}
