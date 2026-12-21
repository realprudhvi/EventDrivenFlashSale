package com.example.eventdrivenflashsale.controller;

import com.example.eventdrivenflashsale.entity.SaleOrder;
import com.example.eventdrivenflashsale.service.OrderService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
public class OrderController {
    private final OrderService orders;

    public OrderController(OrderService orders) {
        this.orders = orders;
    }

    @GetMapping("/stock/{productId}")
    public int stock(@PathVariable long productId) {
        return orders.stock(productId);
    }

    @PostMapping("/orders/{productId}")
    @ResponseStatus(HttpStatus.CREATED)
    public SaleOrder place(@PathVariable long productId, Principal user,
                           @RequestHeader("Idempotency-Key") String key) {
        return orders.place(productId, user.getName(), key);
    }

    @GetMapping("/orders/{id}")
    public SaleOrder receipt(@PathVariable String id, Principal user) {
        return orders.receipt(id, user.getName());
    }
}
