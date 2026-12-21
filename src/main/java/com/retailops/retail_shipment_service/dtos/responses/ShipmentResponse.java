package com.retailops.retail_shipment_service.dtos.responses;

import com.retailops.retail_shipment_service.enums.ShipmentStatus;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record ShipmentResponse(

        String shipmentId,
        String orderId,
        String carrier,
        String trackingNumber,
        ShipmentStatus shipmentStatus,
        OffsetDateTime shippedDate,
        LocalDate estimatedDelivery,
        OffsetDateTime deliveredDate,
        String delayReason,
        Long version

) {}
