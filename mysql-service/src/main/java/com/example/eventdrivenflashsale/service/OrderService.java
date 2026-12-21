package com.example.eventdrivenflashsale.service;

import com.example.eventdrivenflashsale.entity.SaleOrder;
import com.example.eventdrivenflashsale.repository.SaleRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class OrderService {
    private final SaleRepository sales;
    private final ApplicationEventPublisher events;

    public OrderService(SaleRepository sales, ApplicationEventPublisher events) {
        this.events = events;
        this.sales = sales;
    }

    public int stock(long productId) {
        return sales.stock(productId).orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Unknown product"));
    }

    @Transactional
    public SaleOrder place(long productId, String customer, String key) {
        if (!key.matches("[!-~]{1,128}")) {
            throw new ResponseStatusException(BAD_REQUEST, "Idempotency-Key must contain 1 to 128 visible ASCII characters");
        }
        String newOrderId = UUID.randomUUID().toString();
        String orderId = sales.claimOrderId(customer, key, newOrderId);
        if (!orderId.equals(newOrderId)) {
            SaleOrder existing = sales.findOrder(orderId, customer).orElseThrow();
            if (existing.productId() != productId) {
                throw new ResponseStatusException(CONFLICT, "Idempotency-Key already used for another product");
            }
            return existing;
        }

        int expected = stock(productId);
        if (expected == 0) {
            throw new ResponseStatusException(CONFLICT, "Sold out");
        }
        if (!sales.takeOne(productId, expected)) {
            throw new ResponseStatusException(CONFLICT, "Stock changed, try again");
        }
        var order = new SaleOrder(orderId, productId, customer);
        sales.insert(order);
        events.publishEvent(order);
        return order;
    }

    @Cacheable("receipts")
    public SaleOrder receipt(String id, String customer) {
        return sales.findOrder(id, customer).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
    }
}
