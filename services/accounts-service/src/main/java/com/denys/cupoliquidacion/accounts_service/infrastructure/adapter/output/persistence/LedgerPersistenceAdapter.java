package com.denys.cupoliquidacion.accounts_service.infrastructure.adapter.output.persistence;

import com.denys.cupoliquidacion.accounts_service.application.port.output.LedgerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

@Repository
public class LedgerPersistenceAdapter implements LedgerPort {
    private final JdbcClient jdbc;

    public LedgerPersistenceAdapter(JdbcClient jdbc) { this.jdbc = jdbc; }

    public Optional<BigDecimal> lockAvailableCredit(UUID accountId) {
        return jdbc.sql("""
                SELECT credit_limit - outstanding_debt FROM customer_accounts
                WHERE id = ? FOR UPDATE
                """).param(accountId).query(BigDecimal.class).optional();
    }

    public Optional<Entry> findByKey(String key) {
        return jdbc.sql("""
                SELECT id, account_id, amount, source_entity_id
                FROM ledger_entries WHERE idempotency_key = ?
                """).param(key)
            .query((rs, n) -> new Entry(rs.getObject("id", UUID.class),
                rs.getObject("account_id", UUID.class), rs.getBigDecimal("amount"),
                rs.getObject("source_entity_id", UUID.class)))
            .optional();
    }

    public Optional<BigDecimal> lockDebt(UUID accountId) {
        return jdbc.sql("SELECT outstanding_debt FROM customer_accounts WHERE id = ? FOR UPDATE")
            .param(accountId).query(BigDecimal.class).optional();
    }

    public void addMovement(Entry e, String key, String type, String direction,
                            String sourceService, String sourceType) {
        jdbc.sql("""
            INSERT INTO ledger_entries (id, account_id, movement_type, direction, amount,
                source_service, source_entity_type, source_entity_id, idempotency_key)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """).params(e.id(), e.accountId(), type, direction, e.amount(),
            sourceService, sourceType, e.sourceId(), key).update();
        BigDecimal delta = direction.equals("DEBIT") ? e.amount() : e.amount().negate();
        jdbc.sql("""
            UPDATE customer_accounts
            SET outstanding_debt = outstanding_debt + ?, version = version + 1
            WHERE id = ?
            """).params(delta, e.accountId()).update();
    }
}
