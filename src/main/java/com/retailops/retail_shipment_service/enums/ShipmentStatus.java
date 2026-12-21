package com.retailops.retail_shipment_service.enums;

public enum ShipmentStatus {

    PENDING,
    LABEL_CREATED,
    IN_TRANSIT,
    DELAYED,
    OUT_FOR_DELIVERY,
    DELIVERED,
    CANCELLED;

    public boolean canTransitionTo(ShipmentStatus newStatus) {

        return switch (this) {

            case PENDING ->
                    newStatus == LABEL_CREATED ||
                            newStatus == CANCELLED;

            case LABEL_CREATED ->
                    newStatus == IN_TRANSIT ||
                            newStatus == CANCELLED;

            case IN_TRANSIT ->
                    newStatus == DELAYED ||
                            newStatus == OUT_FOR_DELIVERY;

            case DELAYED ->
                    newStatus == IN_TRANSIT ||
                            newStatus == OUT_FOR_DELIVERY ||
                            newStatus == DELIVERED;

            case OUT_FOR_DELIVERY ->
                    newStatus == DELAYED ||
                            newStatus == DELIVERED;

            case DELIVERED, CANCELLED ->
                    false;
        };
    }
}