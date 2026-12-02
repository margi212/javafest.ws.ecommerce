package com.javafest.ecommerce.dto;

public record ReviewRequest(
    Integer rating,
    String title,
    String body
) {}
