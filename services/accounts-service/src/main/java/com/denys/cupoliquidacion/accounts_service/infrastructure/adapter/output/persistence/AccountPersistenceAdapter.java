package com.denys.cupoliquidacion.accounts_service.infrastructure.adapter.output.persistence;

import com.denys.cupoliquidacion.accounts_service.application.port.output.AccountRepositoryPort;
import com.denys.cupoliquidacion.accounts_service.domain.model.CustomerAccount;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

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
}
