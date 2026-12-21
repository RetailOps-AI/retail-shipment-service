package com.retailops.retail_shipment_service.exceptions;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class ShipmentUpdateException extends RuntimeException {

    private final HttpStatus status;
    private final String errorCode;

    public ShipmentUpdateException(
            HttpStatus status,
            String errorCode,
            String message) {

        super(message);

        this.status = status;
        this.errorCode = errorCode;
    }
}