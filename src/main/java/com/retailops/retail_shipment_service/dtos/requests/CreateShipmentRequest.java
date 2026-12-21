package com.retailops.retail_shipment_service.dtos.requests;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

public record CreateShipmentRequest(

        @NotBlank
        @Size(max = 40)
        @Schema(example = "ORD-1002")
        String orderId,

        @NotBlank
        @Size(max = 40)
        @Schema(example = "UPS")
        String carrier,

        @NotBlank
        @Size(max = 100)
        @Schema(example = "DEMO-TRACK-002")
        String trackingNumber,

        @Schema(example = "2026-12-20")
        LocalDate estimatedDelivery

) {}