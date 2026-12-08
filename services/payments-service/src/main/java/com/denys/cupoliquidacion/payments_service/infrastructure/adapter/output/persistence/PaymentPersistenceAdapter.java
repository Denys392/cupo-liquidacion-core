package com.denys.cupoliquidacion.payments_service.infrastructure.adapter.output.persistence;

import com.denys.cupoliquidacion.payments_service.application.port.output.PaymentRepositoryPort;
import com.denys.cupoliquidacion.payments_service.domain.enums.PaymentMethod;
import com.denys.cupoliquidacion.payments_service.domain.enums.PaymentStatus;
import com.denys.cupoliquidacion.payments_service.domain.model.Payment;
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
public class PaymentPersistenceAdapter implements PaymentRepositoryPort {
    private final JdbcClient jdbc;
    public PaymentPersistenceAdapter(JdbcClient jdbc) { this.jdbc = jdbc; }

    private Payment map(ResultSet rs, int n) throws SQLException {
        return new Payment(rs.getObject("id", UUID.class), rs.getObject("settlement_id", UUID.class),
            rs.getObject("account_id", UUID.class), rs.getBigDecimal("amount"),
            rs.getObject("payment_date", LocalDate.class),
            PaymentMethod.valueOf(rs.getString("payment_method")), rs.getString("reference"),
            rs.getObject("registered_by", UUID.class),
            PaymentStatus.valueOf(rs.getString("status")),
            rs.getObject("ledger_entry_id", UUID.class), rs.getString("idempotency_key"));
    }

    @Override
    public boolean insertIfAbsent(Payment p) {
        return jdbc.sql("""
                INSERT INTO payments (id, settlement_id, account_id, amount, payment_date,
                    payment_method, reference, registered_by, status, idempotency_key)
                VALUES (?,?,?,?,?,?,?,?,?,?)
                ON CONFLICT (idempotency_key) DO NOTHING
                """).params(p.id(), p.settlementId(), p.accountId(), p.amount(), p.paymentDate(),
            p.method().name(), p.reference(), p.registeredBy(), p.status().name(),
            p.idempotencyKey()).update() == 1;
    }

    @Override
    public Optional<Payment> findById(UUID id) {
        return jdbc.sql("SELECT * FROM payments WHERE id = ?").param(id).query(this::map).optional();
    }

    @Override
    public Optional<Payment> findByKey(String key) {
        return jdbc.sql("SELECT * FROM payments WHERE idempotency_key = ?").param(key)
            .query(this::map).optional();
    }

    @Override
    public boolean complete(UUID id, UUID ledgerEntryId) {
        return jdbc.sql("""
                UPDATE payments SET status = 'APLICADO', ledger_entry_id = ?
                WHERE id = ? AND status = 'PENDIENTE'
                """).params(ledgerEntryId, id).update() == 1;
    }

    @Override
    public boolean reject(UUID id) {
        return jdbc.sql("UPDATE payments SET status = 'RECHAZADO' WHERE id = ? AND status = 'PENDIENTE'")
            .param(id).update() == 1;
    }

    @Override
    public List<UUID> findStuck(Duration olderThan) {
        return jdbc.sql("""
                SELECT id FROM payments WHERE status = 'PENDIENTE' AND registered_at < ?
                ORDER BY registered_at LIMIT 50
                """).param(OffsetDateTime.now().minus(olderThan)).query(UUID.class).list();
    }

    @Override
    public List<Payment> list(UUID settlementId, PaymentStatus status, int page, int size) {
        String st = status == null ? null : status.name();
        return jdbc.sql("""
                SELECT * FROM payments
                WHERE (?::uuid IS NULL OR settlement_id = ?::uuid)
                  AND (?::text IS NULL OR status = ?::text)
                ORDER BY registered_at DESC LIMIT ? OFFSET ?
                """).params(settlementId, settlementId, st, st, size, page * size)
            .query(this::map).list();
    }

    @Override
    public long count(UUID settlementId, PaymentStatus status) {
        String st = status == null ? null : status.name();
        return jdbc.sql("""
                SELECT count(*) FROM payments
                WHERE (?::uuid IS NULL OR settlement_id = ?::uuid)
                  AND (?::text IS NULL OR status = ?::text)
                """).params(settlementId, settlementId, st, st).query(Long.class).single();
    }
}
