package com.denys.cupoliquidacion.settlements_service.infrastructure.adapter.output.persistence;

import com.denys.cupoliquidacion.settlements_service.application.port.output.SettlementRepositoryPort;
import com.denys.cupoliquidacion.settlements_service.domain.enums.GenerationType;
import com.denys.cupoliquidacion.settlements_service.domain.enums.OperationalStatus;
import com.denys.cupoliquidacion.settlements_service.domain.enums.PaymentStatus;
import com.denys.cupoliquidacion.settlements_service.domain.enums.SourceType;
import com.denys.cupoliquidacion.settlements_service.domain.model.Settlement;
import com.denys.cupoliquidacion.settlements_service.domain.model.SettlementItem;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;

@Repository
public class SettlementPersistenceAdapter implements SettlementRepositoryPort {
    private final JdbcClient jdbc;
    public SettlementPersistenceAdapter(JdbcClient jdbc) { this.jdbc = jdbc; }

    private Settlement mapHead(ResultSet rs, int n) throws SQLException {
        return new Settlement(rs.getObject("id", UUID.class), rs.getObject("account_id", UUID.class),
            rs.getObject("period_start", LocalDate.class), rs.getObject("period_end", LocalDate.class),
            GenerationType.valueOf(rs.getString("generation_type")),
            OperationalStatus.valueOf(rs.getString("operational_status")),
            PaymentStatus.valueOf(rs.getString("payment_status")),
            rs.getBigDecimal("gross_amount"), rs.getBigDecimal("adjustments_amount"),
            rs.getBigDecimal("net_amount"), rs.getBigDecimal("paid_amount"),
            rs.getBigDecimal("outstanding_amount"),
            rs.getObject("generated_by", UUID.class), List.of());
    }

    private Settlement withItems(Settlement h) {
        var items = jdbc.sql("SELECT * FROM settlement_items WHERE settlement_id = ?")
            .param(h.id())
            .query((rs, n) -> new SettlementItem(rs.getObject("id", UUID.class),
                rs.getObject("ledger_entry_id", UUID.class),
                SourceType.valueOf(rs.getString("source_type")),
                rs.getObject("source_id", UUID.class), rs.getBigDecimal("amount")))
            .list();
        return new Settlement(h.id(), h.accountId(), h.periodStart(), h.periodEnd(),
            h.generationType(), h.status(), h.paymentStatus(), h.grossAmount(),
            h.adjustmentsAmount(), h.netAmount(), h.paidAmount(), h.outstandingAmount(),
            h.generatedBy(), items);
    }

    @Override
    public void lockAccount(UUID accountId) {
        jdbc.sql("SELECT pg_advisory_xact_lock(hashtext(?))").param("settlement:" + accountId)
            .query().singleRow();
    }

    @Override
    public Optional<Settlement> findActive(UUID accountId, LocalDate start, LocalDate end) {
        return jdbc.sql("""
                SELECT * FROM settlements
                WHERE account_id = ? AND period_start = ? AND period_end = ?
                  AND operational_status <> 'ANULADA'
                """).params(accountId, start, end).query(this::mapHead).optional().map(this::withItems);
    }

    @Override
    public Set<UUID> alreadySettled(Collection<UUID> ids) {
        if (ids.isEmpty()) return Set.of();
        return new HashSet<>(jdbc.sql("""
                SELECT i.ledger_entry_id FROM settlement_items i
                JOIN settlements s ON s.id = i.settlement_id
                WHERE s.operational_status <> 'ANULADA' AND i.ledger_entry_id IN (:ids)
                """).param("ids", ids).query(UUID.class).list());
    }

    @Override
    public void create(Settlement s) {
        jdbc.sql("""
                INSERT INTO settlements (id, account_id, period_start, period_end, generation_type,
                    operational_status, payment_status, gross_amount, adjustments_amount,
                    net_amount, paid_amount, outstanding_amount, generated_by)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)
                """).params(s.id(), s.accountId(), s.periodStart(), s.periodEnd(),
            s.generationType().name(), s.status().name(), s.paymentStatus().name(),
            s.grossAmount(), s.adjustmentsAmount(), s.netAmount(), s.paidAmount(),
            s.outstandingAmount(), s.generatedBy()).update();
        for (var i : s.items()) {
            jdbc.sql("""
                    INSERT INTO settlement_items (id, settlement_id, ledger_entry_id,
                        source_type, source_id, amount) VALUES (?,?,?,?,?,?)
                    """).params(i.id(), s.id(), i.ledgerEntryId(), i.sourceType().name(),
                i.sourceId(), i.amount()).update();
        }
    }

    @Override
    public Optional<Settlement> findById(UUID id) {
        return jdbc.sql("SELECT * FROM settlements WHERE id = ?").param(id)
            .query(this::mapHead).optional().map(this::withItems);
    }

    @Override
    public boolean close(UUID id, UUID by) {
        return jdbc.sql("""
                UPDATE settlements SET operational_status = 'CERRADA', closed_by = ?, closed_at = now()
                WHERE id = ? AND operational_status IN ('ABIERTA','EN_REVISION')
                  AND outstanding_amount <= 0
                """).params(by, id).update() == 1;
    }

    @Override
    public boolean annul(UUID id, String reason) {
        return jdbc.sql("""
                UPDATE settlements SET operational_status = 'ANULADA', cancel_reason = ?
                WHERE id = ? AND operational_status IN ('ABIERTA','EN_REVISION') AND paid_amount = 0
                """).params(reason, id).update() == 1;
    }

    @Override
    public List<Settlement> list(UUID accountId, OperationalStatus status, int page, int size) {
        String st = status == null ? null : status.name();
        return jdbc.sql("""
                SELECT * FROM settlements
                WHERE (?::uuid IS NULL OR account_id = ?::uuid)
                  AND (?::text IS NULL OR operational_status = ?::text)
                ORDER BY period_start DESC, generated_at DESC LIMIT ? OFFSET ?
                """).params(accountId, accountId, st, st, size, page * size)
            .query(this::mapHead).list().stream().map(this::withItems).toList();
    }

    @Override
    public long count(UUID accountId, OperationalStatus status) {
        String st = status == null ? null : status.name();
        return jdbc.sql("""
                SELECT count(*) FROM settlements
                WHERE (?::uuid IS NULL OR account_id = ?::uuid)
                  AND (?::text IS NULL OR operational_status = ?::text)
                """).params(accountId, accountId, st, st).query(Long.class).single();
    }

    @Override
    public boolean registerPayment(UUID paymentId, UUID settlementId, BigDecimal amount) {
        return jdbc.sql("""
            INSERT INTO settlement_payments (payment_id, settlement_id, amount)
            VALUES (?,?,?) ON CONFLICT (payment_id) DO NOTHING
            """).params(paymentId, settlementId, amount).update() == 1;
    }

    @Override
    public boolean applyPayment(UUID settlementId, BigDecimal amount) {
        return jdbc.sql("""
            UPDATE settlements
            SET paid_amount = paid_amount + :amount,
                outstanding_amount = outstanding_amount - :amount,
                payment_status = CASE WHEN outstanding_amount - :amount <= 0
                                      THEN 'PAGADA' ELSE 'PARCIAL' END
            WHERE id = :id
              AND operational_status IN ('ABIERTA','EN_REVISION')
              AND outstanding_amount >= :amount
            """).param("amount", amount).param("id", settlementId).update() == 1;
    }

    @Override
    public Optional<PaymentRecord> findPayment(UUID paymentId) {
        return jdbc.sql("""
            SELECT settlement_id, amount, reversed_at IS NOT NULL AS reversed
            FROM settlement_payments WHERE payment_id = ?
            """).param(paymentId)
            .query((rs, n) -> new PaymentRecord(rs.getObject("settlement_id", UUID.class),
                rs.getBigDecimal("amount"), rs.getBoolean("reversed")))
            .optional();
    }

    @Override
    public boolean markPaymentReversed(UUID paymentId) {
        return jdbc.sql("UPDATE settlement_payments SET reversed_at = now() WHERE payment_id = ? AND reversed_at IS NULL")
            .param(paymentId).update() == 1;
    }

    @Override
    public boolean releasePayment(UUID settlementId, BigDecimal amount) {
        return jdbc.sql("""
            UPDATE settlements
            SET paid_amount = paid_amount - :amount,
                outstanding_amount = outstanding_amount + :amount,
                payment_status = CASE WHEN paid_amount - :amount <= 0
                                      THEN 'PENDIENTE' ELSE 'PARCIAL' END
            WHERE id = :id AND operational_status IN ('ABIERTA','EN_REVISION')
            """).param("amount", amount).param("id", settlementId).update() == 1;
    }

    @Override
    public boolean submitReview(UUID id) {
        return jdbc.sql("""
            UPDATE settlements SET operational_status = 'EN_REVISION'
            WHERE id = ? AND operational_status = 'ABIERTA'
            """).params(id).update() == 1;
    }

    @Override
    public boolean reopen(UUID id) {
        return jdbc.sql("""
            UPDATE settlements SET operational_status = 'ABIERTA', closed_by = NULL, closed_at = NULL
            WHERE id = ? AND operational_status = 'CERRADA'
            """).params(id).update() == 1;
    }
}
