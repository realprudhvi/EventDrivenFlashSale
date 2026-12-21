package com.example.eventdrivenflashsale;

import com.example.eventdrivenflashsale.entity.SaleOrder;
import com.example.eventdrivenflashsale.service.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class OrderIdempotencyTests {
    @Autowired OrderService orders;
    @Autowired JdbcClient db;

    @Test
    void concurrentRetriesShareOneOrderEvenAfterSellout() throws Exception {
        long product = ThreadLocalRandom.current().nextLong(2, Long.MAX_VALUE);
        String customer = "test-" + UUID.randomUUID();
        db.sql("INSERT INTO product (id, stock) VALUES (?, 1)").param(product).update();
        try (var pool = Executors.newFixedThreadPool(8)) {
            var start = new CountDownLatch(1);
            var results = new ArrayList<Future<SaleOrder>>();
            for (int i = 0; i < 8; i++) {
                results.add(pool.submit(() -> {
                    start.await();
                    return orders.place(product, customer, "same-purchase");
                }));
            }
            start.countDown();
            SaleOrder first = results.getFirst().get(20, SECONDS);
            for (var result : results) {
                assertEquals(first, result.get(20, SECONDS));
            }
            assertEquals(0, orders.stock(product));
            assertEquals(1, db.sql("SELECT COUNT(*) FROM sale_order WHERE product_id = ?")
                    .param(product).query(Integer.class).single());
            var conflict = assertThrows(ResponseStatusException.class,
                    () -> orders.place(1, customer, "same-purchase"));
            assertEquals(409, conflict.getStatusCode().value());
        } finally {
            db.sql("DELETE FROM order_request WHERE customer = ?").param(customer).update();
            db.sql("DELETE FROM sale_order WHERE product_id = ?").param(product).update();
            db.sql("DELETE FROM product WHERE id = ?").param(product).update();
        }
    }
}
