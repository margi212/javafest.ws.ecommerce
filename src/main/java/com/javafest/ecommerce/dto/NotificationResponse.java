package com.javafest.ecommerce.dto;

import java.time.LocalDateTime;

public record NotificationResponse(
    Long id,
    String type,
    String channel,
    String title,
    String body,
    String refType,
    String refId,
    Boolean read,
    LocalDateTime sentAt
) {}
