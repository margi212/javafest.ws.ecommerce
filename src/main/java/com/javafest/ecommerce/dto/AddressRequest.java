package com.javafest.ecommerce.dto;

public record AddressRequest(
    String label,
    String line1,
    String line2,
    String city,
    String state,
    String postalCode,
    String country,
    Boolean isDefault
) {}
