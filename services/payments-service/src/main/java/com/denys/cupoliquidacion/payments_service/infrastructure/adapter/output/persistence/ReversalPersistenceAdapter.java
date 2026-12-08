package com.denys.cupoliquidacion.payments_service.infrastructure.adapter.output.persistence;

import com.denys.cupoliquidacion.payments_service.application.port.output.ReversalRepositoryPort;
import com.denys.cupoliquidacion.payments_service.domain.enums.ReversalStatus;
import com.denys.cupoliquidacion.payments_service.domain.model.Reversal;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class ReversalPersistenceAdapter implements ReversalRepositoryPort {
    private final JdbcClient jdbc;
    public ReversalPersistenceAdapter(JdbcClient jdbc) { this.jdbc = jdbc; }

    private Reversal map(ResultSet rs, int n) throws SQLException {
        return new Reversal(rs.getObject("id", UUID.class), rs.getObject("payment_id", UUID.class),
            rs.getString("reason"), rs.getObject("requested_by", UUID.class),
            ReversalStatus.valueOf(rs.getString("status")), rs.getObject("ledger_entry_id", UUID.class));
    }

    @Override
    public boolean insertIfAbsent(Reversal r) {
        return jdbc.sql("""
                INSERT INTO payment_reversals (id, payment_id, reason, requested_by, status)
                VALUES (?,?,?,?,?)
                ON CONFLICT (payment_id) WHERE status <> 'RECHAZADA' DO NOTHING
                """).params(r.id(), r.paymentId(), r.reason(), r.requestedBy(), r.status().name())
            .update() == 1;
    }

    @Override
    public Optional<Reversal> findById(UUID id) {
        return jdbc.sql("SELECT * FROM payment_reversals WHERE id = ?").param(id).query(this::map).optional();
    }

    @Override
    public Optional<Reversal> findActiveByPayment(UUID paymentId) {
        return jdbc.sql("SELECT * FROM payment_reversals WHERE payment_id = ? AND status <> 'RECHAZADA'")
            .param(paymentId).query(this::map).optional();
    }

    @Override
    @Transactional
    public boolean complete(UUID reversalId, UUID ledgerEntryId) {
        int n = jdbc.sql("""
                UPDATE payment_reversals
                SET status = 'COMPLETADA', ledger_entry_id = ?, reversed_at = now()
                WHERE id = ? AND status = 'PENDIENTE'
                """).params(ledgerEntryId, reversalId).update();
        if (n == 1) {
            jdbc.sql("""
                UPDATE payments SET status = 'REVERTIDO'
                WHERE id = (SELECT payment_id FROM payment_reversals WHERE id = ?)
                  AND status = 'APLICADO'
                """).param(reversalId).update();
        }
        return n == 1;
    }

    @Override
    public boolean reject(UUID reversalId) {
        return jdbc.sql("UPDATE payment_reversals SET status = 'RECHAZADA' WHERE id = ? AND status = 'PENDIENTE'")
            .param(reversalId).update() == 1;
    }

    @Override
    public List<UUID> findStuck(Duration olderThan) {
        return jdbc.sql("""
                SELECT id FROM payment_reversals WHERE status = 'PENDIENTE' AND requested_at < ?
                ORDER BY requested_at LIMIT 50
                """).param(OffsetDateTime.now().minus(olderThan)).query(UUID.class).list();
    }
}
