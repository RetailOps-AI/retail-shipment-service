package com.retailops.retail_shipment_service.dtos.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderOwnershipResponse(

        String orderId,
        String customerId

) {}