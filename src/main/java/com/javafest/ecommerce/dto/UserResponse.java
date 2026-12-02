package com.javafest.ecommerce.dto;

import java.time.LocalDateTime;

public record UserResponse(
    Long id,
    String email,
    String firstName,
    String lastName,
    String phone,
    String role,
    String provider,
    Boolean verified,
    Boolean active,
    LocalDateTime createdAt
) {}
