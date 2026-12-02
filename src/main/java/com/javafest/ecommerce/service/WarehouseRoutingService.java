package com.javafest.ecommerce.service;

import com.javafest.ecommerce.dto.WarehouseRoutingResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
@Slf4j
public class WarehouseRoutingService {

    public WarehouseRoutingResponse routeFulfillment(String destinationPincode, List<String> skus) {
        String fcId = "FC-MUM-01";
        String location = "Mumbai Central Hub";
        int transitDays = 1;
        BigDecimal shippingCost = new BigDecimal("99.00");

        if (destinationPincode != null && destinationPincode.toUpperCase().startsWith("11")) {
            fcId = "FC-DEL-02";
            location = "Delhi NCR Regional Fulfillment";
            transitDays = 2;
            shippingCost = new BigDecimal("149.00");
        } else if (destinationPincode != null && destinationPincode.toUpperCase().startsWith("56")) {
            fcId = "FC-BLR-01";
            location = "Bengaluru Distribution Center";
            transitDays = 1;
            shippingCost = new BigDecimal("79.00");
        }

        log.debug("Routed SKUs {} to fulfillment center {}", skus, fcId);

        return new WarehouseRoutingResponse(
            fcId,
            location,
            transitDays,
            shippingCost,
            false,
            skus
        );
    }
}
