package com.retailops.retail_shipment_service.mappers;

import com.retailops.retail_shipment_service.entities.Shipment;
import com.retailops.retail_shipment_service.dtos.responses.ShipmentResponse;

import org.springframework.stereotype.Component;

@Component
public class ShipmentMapper {

    public ShipmentResponse toResponse(Shipment shipment) {

        return new ShipmentResponse(
                shipment.getShipmentId(),
                shipment.getOrderId(),
                shipment.getCarrier(),
                shipment.getTrackingNumber(),
                shipment.getShipmentStatus(),
                shipment.getShippedDate(),
                shipment.getEstimatedDelivery(),
                shipment.getDeliveredDate(),
                shipment.getDelayReason(),
                shipment.getVersion()
        );
    }
}