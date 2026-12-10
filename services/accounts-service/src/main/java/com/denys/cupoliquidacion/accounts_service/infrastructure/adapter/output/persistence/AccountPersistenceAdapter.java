package com.denys.cupoliquidacion.accounts_service.infrastructure.adapter.output.persistence;

import com.denys.cupoliquidacion.accounts_service.application.port.output.AccountRepositoryPort;
import com.denys.cupoliquidacion.accounts_service.domain.model.AccountSummary;
import com.denys.cupoliquidacion.accounts_service.domain.model.CustomerAccount;
import com.denys.cupoliquidacion.accounts_service.domain.model.PageResult;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class AccountPersistenceAdapter implements AccountRepositoryPort {
    private final JdbcClient jdbc;

    public AccountPersistenceAdapter(JdbcClient jdbc) { this.jdbc = jdbc; }

    public boolean existsByDocument(String document) {
        return jdbc.sql("SELECT count(*) FROM customer_accounts WHERE document_number = ?")
            .param(document).query(Long.class).single() > 0;
    }

    public void create(CustomerAccount a) {
        jdbc.sql("""
                INSERT INTO customer_accounts
                    (id, customer_name, document_number, credit_limit, outstanding_debt, status)
                VALUES (?, ?, ?, ?, ?, ?)
                """)
            .params(a.id(), a.customerName(), a.documentNumber(),
                a.creditLimit(), a.outstandingDebt(), a.status())
            .update();
    }

    public Optional<CustomerAccount> findById(UUID id) {
        return jdbc.sql("SELECT * FROM customer_accounts WHERE id = ?")
            .param(id)
            .query((rs, n) -> new CustomerAccount(rs.getObject("id", UUID.class),
                rs.getString("customer_name"), rs.getString("document_number"),
                rs.getBigDecimal("credit_limit"), rs.getBigDecimal("outstanding_debt"),
                rs.getString("status")))
            .optional();
    }

    @Override
    public List<LedgerEntryView> ledger(UUID accountId, int page, int size) {
        return jdbc.sql("""
            SELECT id, movement_type, direction, amount, source_service,
                   source_entity_type, source_entity_id, occurred_at
            FROM ledger_entries WHERE account_id = ?
            ORDER BY occurred_at DESC LIMIT ? OFFSET ?
            """)
            .params(accountId, size, page * size)
            .query((rs, n) -> new LedgerEntryView(rs.getObject("id", UUID.class),
                rs.getString("movement_type"), rs.getString("direction"),
                rs.getBigDecimal("amount"), rs.getString("source_service"),
                rs.getString("source_entity_type"),
                rs.getObject("source_entity_id", UUID.class),
                rs.getObject("occurred_at", OffsetDateTime.class)))
            .list();
    }

    @Override
    public List<UUID> activeIds() {
        return jdbc.sql("SELECT id FROM customer_accounts WHERE status = 'ACTIVE' ORDER BY customer_name")
            .query(UUID.class).list();
    }

    @Override
    public PageResult<AccountSummary> findAllPaged(int page, int size) {
        long total = jdbc.sql("SELECT count(*) FROM customer_accounts")
            .query(Long.class)
            .single();

        int offset = page * size;
        List<AccountSummary> content = jdbc.sql("""
            SELECT id, status, customer_name
            FROM customer_accounts
            ORDER BY customer_name ASC, id ASC
            LIMIT ? OFFSET ?
            """)
            .params(size, offset)
            .query((rs, n) -> new AccountSummary(
                rs.getObject("id", UUID.class).toString(),
                rs.getString("status"),
                rs.getString("customer_name")
            ))
            .list();

        return new PageResult<>(content, page, size, total);
    }
}
