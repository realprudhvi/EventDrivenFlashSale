package com.example.eventdrivenflashsale.repository;

import com.example.eventdrivenflashsale.entity.SaleOrder;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class SaleRepository {
    private final JdbcClient db;

    public SaleRepository(JdbcClient db) {
        this.db = db;
    }

    public String claimOrderId(String customer, String key, String newOrderId) {
        // A concurrent retry waits for the first transaction to commit or roll back.
        db.sql("""
                INSERT INTO order_request (customer, request_key, order_id) VALUES (?, ?, ?)
                ON DUPLICATE KEY UPDATE order_id = order_id
                """)
                .param(customer).param(key).param(newOrderId).update();
        return db.sql("SELECT order_id FROM order_request WHERE customer = ? AND request_key = ?")
                .param(customer).param(key).query(String.class).single();
    }

    public Optional<Integer> stock(long productId) {
        return db.sql("SELECT stock FROM product WHERE id = ?")
                .param(productId).query(Integer.class).optional();
    }

    public boolean takeOne(long productId, int expectedStock) {
        return db.sql("UPDATE product SET stock = stock - 1 WHERE id = ? AND stock = ? AND stock > 0")
                .param(productId).param(expectedStock).update() == 1;
    }

    public void insert(SaleOrder order) {
        db.sql("INSERT INTO sale_order (id, product_id, customer) VALUES (?, ?, ?)")
                .param(order.id()).param(order.productId()).param(order.customer()).update();
    }

    public Optional<SaleOrder> findOrder(String id, String customer) {
        return db.sql("SELECT id, product_id, customer FROM sale_order WHERE id = ? AND customer = ?")
                .param(id).param(customer).query(SaleOrder.class).optional();
    }
}
