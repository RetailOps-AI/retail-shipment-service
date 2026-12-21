package com.retailops.retail_shipment_service.entities;

import com.retailops.retail_shipment_service.enums.ShipmentStatus;
import lombok.*;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.relational.core.mapping.Table;

import java.time.LocalDate;
import java.time.OffsetDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("shipments")
public class Shipment {

    @Id
    private String shipmentId;

    private String orderId;

    private String carrier;

    private String trackingNumber;

    private ShipmentStatus shipmentStatus;

    private OffsetDateTime shippedDate;

    private LocalDate estimatedDelivery;

    private OffsetDateTime deliveredDate;

    private String delayReason;

    @Version
    private Long version;

    private OffsetDateTime createdAt;

    private OffsetDateTime updatedAt;
}