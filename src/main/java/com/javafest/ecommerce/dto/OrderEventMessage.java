package com.javafest.ecommerce.dto;

public record OrderEventMessage(
    String orderReference,
    String customerId,
    String status,
    double totalAmount,
    long timestamp
) {}
