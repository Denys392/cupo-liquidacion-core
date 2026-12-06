package com.denys.cupoliquidacion.catalog_service.infrastructure.adapter.output.persistence;

import com.denys.cupoliquidacion.catalog_service.application.port.output.ProductRepositoryPort;
import com.denys.cupoliquidacion.catalog_service.domain.model.Product;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class ProductPersistenceAdapter implements ProductRepositoryPort {
    private final JdbcClient jdbc;

    public ProductPersistenceAdapter(JdbcClient jdbc) { this.jdbc = jdbc; }

    private static Product map(ResultSet rs, int n) throws SQLException {
        return new Product(rs.getObject("id", UUID.class), rs.getString("code"),
            rs.getString("name"), rs.getBigDecimal("unit_price"), rs.getBoolean("active"));
    }

    public boolean existsByCode(String code) {
        return jdbc.sql("SELECT count(*) FROM products WHERE code = ?")
            .param(code).query(Long.class).single() > 0;
    }

    public void create(Product p) {
        jdbc.sql("INSERT INTO products (id, code, name, unit_price, active) VALUES (?,?,?,?,?)")
            .params(p.id(), p.code(), p.name(), p.unitPrice(), p.active()).update();
    }

    public Optional<Product> findById(UUID id) {
        return jdbc.sql("SELECT * FROM products WHERE id = ?")
            .param(id).query(ProductPersistenceAdapter::map).optional();
    }

    public List<Product> list(Boolean active, int page, int size) {
        return jdbc.sql("""
                SELECT * FROM products
                WHERE (?::boolean IS NULL OR active = ?::boolean)
                ORDER BY code LIMIT ? OFFSET ?
                """).params(active, active, size, page * size)
            .query(ProductPersistenceAdapter::map).list();
    }

    public long count(Boolean active) {
        return jdbc.sql("SELECT count(*) FROM products WHERE (?::boolean IS NULL OR active = ?::boolean)")
            .params(active, active).query(Long.class).single();
    }

    public void update(Product p) {
        jdbc.sql("UPDATE products SET name = ?, unit_price = ?, active = ? WHERE id = ?")
            .params(p.name(), p.unitPrice(), p.active(), p.id()).update();
    }
}
