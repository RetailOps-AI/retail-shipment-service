package com.retailops.retail_shipment_service.exceptions;

public class ShipmentNotFoundException extends RuntimeException {

    public ShipmentNotFoundException(String orderId) {
        super("Shipment not found for order ID: " + orderId);
    }

    public ShipmentNotFoundException(
            String fieldName, String fieldValue) {

        super("Shipment not found for "
                + fieldName + ": " + fieldValue);
    }
}