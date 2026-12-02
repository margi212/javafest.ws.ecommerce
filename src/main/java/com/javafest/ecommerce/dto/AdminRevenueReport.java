package com.javafest.ecommerce.dto;

import java.math.BigDecimal;

public record AdminRevenueReport(
    long totalOrders,
    BigDecimal totalRevenue,
    BigDecimal avgOrderValue,
    long totalCustomers,
    long totalSellers,
    long pendingOrders,
    long cancelledOrders
) {}
