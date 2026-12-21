package com.retailops.retail_shipment_service.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ShipmentNotFoundException.class)
    public ProblemDetail handleShipmentNotFound(
            ShipmentNotFoundException exception) {

        ProblemDetail problemDetail =
                ProblemDetail.forStatusAndDetail(
                        HttpStatus.NOT_FOUND,
                        exception.getMessage()
                );

        problemDetail.setTitle("Shipment Not Found");

        problemDetail.setProperty(
                "errorCode",
                "SHIPMENT_NOT_FOUND"
        );

        return problemDetail;
    }

    @ExceptionHandler(ShipmentUpdateException.class)
    public ProblemDetail handleShipmentUpdateException(
            ShipmentUpdateException exception) {

        ProblemDetail problem =
                ProblemDetail.forStatusAndDetail(
                        exception.getStatus(),
                        exception.getMessage()
                );

        problem.setTitle(
                exception.getStatus().getReasonPhrase()
        );

        problem.setProperty(
                "errorCode",
                exception.getErrorCode()
        );

        return problem;
    }
}