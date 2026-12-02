package com.javafest.ecommerce.dto;

import java.math.BigDecimal;
import java.util.List;

public record WarehouseRoutingResponse(
    String fulfillmentCenterId,
    String warehouseLocation,
    int estimatedTransitDays,
    BigDecimal shippingCost,
    boolean splitShipmentRequired,
    List<String> assignedSkus
) {}
