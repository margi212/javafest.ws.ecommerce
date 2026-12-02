package com.javafest.ecommerce.domain;

public enum PaymentStatus {
    PENDING,
    AUTHORISED,
    CAPTURED,
    FAILED,
    REFUNDED,
    DUPLICATE_BLOCKED
}
