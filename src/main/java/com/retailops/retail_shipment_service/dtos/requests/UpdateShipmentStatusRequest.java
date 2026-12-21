package com.retailops.retail_shipment_service.dtos.requests;

import com.retailops.retail_shipment_service.enums.ShipmentStatus;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class UpdateShipmentStatusRequest {

    @NotNull
    @Schema(example = "DELAYED")
    private ShipmentStatus shipmentStatus;

    @Schema(example = "Carrier operational delay")
    private String delayReason;

    @Schema(example = "2026-12-19")
    private LocalDate estimatedDelivery;

    @NotNull
    @PositiveOrZero
    @Schema(example = "0")
    private Long expectedVersion;

    @JsonIgnore
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    private boolean estimatedDeliveryProvided = false;

    @JsonSetter(
            value = "estimatedDelivery",
            nulls = Nulls.SET
    )
    public void setEstimatedDelivery(
            LocalDate estimatedDelivery) {

        this.estimatedDelivery = estimatedDelivery;
        this.estimatedDeliveryProvided = true;
    }

    public boolean hasEstimatedDelivery() {
        return estimatedDeliveryProvided;
    }
}