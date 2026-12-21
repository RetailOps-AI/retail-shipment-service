package com.retailops.retail_shipment_service.dtos.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderValidationResponse(
        String orderId,
        String customerId,
        String status
) {}