package com.denys.cupoliquidacion.dispatch_service.infrastructure.adapter.output.persistence;

import com.denys.cupoliquidacion.dispatch_service.application.port.output.DispatchRepositoryPort;
import com.denys.cupoliquidacion.dispatch_service.domain.model.Dispatch;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class DispatchPersistenceAdapter implements DispatchRepositoryPort {
    private final JdbcClient jdbc;
    public DispatchPersistenceAdapter(JdbcClient jdbc) { this.jdbc = jdbc; }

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
}
