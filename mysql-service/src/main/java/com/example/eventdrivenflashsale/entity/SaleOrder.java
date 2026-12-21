package com.example.eventdrivenflashsale.entity;

public record SaleOrder(String id, long productId, String customer) implements java.io.Serializable {
}
