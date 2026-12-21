package com.retailops.retail_shipment_service.controllers;

import com.retailops.retail_shipment_service.dtos.requests.CreateShipmentRequest;
import com.retailops.retail_shipment_service.dtos.requests.UpdateShipmentStatusRequest;
import com.retailops.retail_shipment_service.security.ShipmentAuthorizationService;
import com.retailops.retail_shipment_service.services.ShipmentService;
import com.retailops.retail_shipment_service.dtos.responses.ShipmentResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import reactor.core.publisher.Mono;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/shipments")
@RequiredArgsConstructor
@Tag(
        name = "Shipments",
        description = "Retail shipment and tracking APIs"
)
public class ShipmentController {

    private final ShipmentService shipmentService;
    private final ShipmentAuthorizationService authorizationService;

    @Operation(
            summary = "S1 - Retrieve shipment by order ID",
            description = "Returns shipment details for an order.",
            operationId = "getShipmentByOrderId"
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Shipment retrieved successfully"
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Shipment not found",
                    content = @Content
            )
    })
    @GetMapping("/orders/{orderId}")
    public Mono<ShipmentResponse> getShipmentByOrderId(@PathVariable String orderId) {
        return shipmentService.getShipmentByOrderId(orderId)
                .flatMap(shipment ->
                        authorizationService
                                .verifyReadAccess(shipment.orderId())
                                .thenReturn(shipment)
                );
    }

    @Operation(
            summary = "S2 - Retrieve shipment by shipment ID",
            description = "Returns shipment and tracking details.",
            operationId = "getShipmentById"
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Shipment retrieved successfully"
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Shipment not found",
                    content = @Content
            )
    })
    @GetMapping("/{shipmentId}")
    public Mono<ShipmentResponse> getShipmentById(@PathVariable String shipmentId) {
        return shipmentService.getShipmentById(shipmentId)
                .flatMap(shipment ->
                        authorizationService
                                .verifyReadAccess(shipment.orderId())
                                .thenReturn(shipment)
                );
    }

    @Operation(
            summary = "S3 - Create shipment",
            description = """
        Creates a shipment for an order in PROCESSING status.
        Validates the order through Order Service.
        Initial shipment status is LABEL_CREATED.
        """,
            operationId = "createShipment"
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Shipment created successfully"
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid shipment request",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Order not found",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Duplicate shipment or invalid order status",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "502",
                    description = "Invalid Order Service response",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "503",
                    description = "Order Service unavailable",
                    content = @Content
            )
    })
    @PostMapping
    public Mono<ResponseEntity<ShipmentResponse>> createShipment(@Valid @RequestBody CreateShipmentRequest request) {
        return shipmentService.createShipment(request)
                .map(response ->
                        ResponseEntity.created(
                                URI.create(
                                        "/api/v1/shipments/" + response.shipmentId()
                                )
                        ).body(response)
                );
    }

    @Operation(
            summary = "S4 - Update shipment status",
            description = """
        Updates shipment status using optimistic locking.
        Validates shipment lifecycle transitions.
        Automatically manages shipment dates and delay reasons.
        """,
            operationId = "updateShipmentStatus"
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Shipment updated successfully"
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid shipment update request",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Shipment not found",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Stale version or invalid status transition",
                    content = @Content
            )
    })
    @PatchMapping("/{shipmentId}/status")
    public Mono<ShipmentResponse> updateShipmentStatus(@Parameter(example = "SHP-1001") @PathVariable("shipmentId") String shipmentId, @Valid @RequestBody UpdateShipmentStatusRequest request) {
        return shipmentService.updateShipmentStatus(shipmentId, request);
    }
}