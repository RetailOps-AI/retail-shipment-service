package com.retailops.retail_shipment_service.services;

import com.retailops.retail_shipment_service.clients.OrderServiceClient;
import com.retailops.retail_shipment_service.dtos.requests.CreateShipmentRequest;
import com.retailops.retail_shipment_service.dtos.requests.UpdateShipmentStatusRequest;
import com.retailops.retail_shipment_service.dtos.responses.ShipmentResponse;
import com.retailops.retail_shipment_service.entities.Shipment;
import com.retailops.retail_shipment_service.enums.ShipmentStatus;
import com.retailops.retail_shipment_service.exceptions.ShipmentNotFoundException;
import com.retailops.retail_shipment_service.exceptions.ShipmentCreationException;
import com.retailops.retail_shipment_service.exceptions.ShipmentUpdateException;
import com.retailops.retail_shipment_service.mappers.ShipmentMapper;
import com.retailops.retail_shipment_service.repositories.ShipmentRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import reactor.core.publisher.Mono;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ShipmentService {

    private final ShipmentRepository shipmentRepository;
    private final ShipmentMapper shipmentMapper;
    private final OrderServiceClient orderServiceClient;
    private final R2dbcEntityTemplate r2dbcEntityTemplate;


    // =====================================================
    // S1 - Retrieve shipment by Order ID
    // =====================================================

    public Mono<ShipmentResponse> getShipmentByOrderId(
            String orderId) {

        return shipmentRepository.findByOrderId(orderId)

                .switchIfEmpty(Mono.defer(() ->
                        Mono.error(
                                new ShipmentNotFoundException(
                                        "order ID", orderId
                                )
                        )
                ))

                .map(shipmentMapper::toResponse);
    }


    // =====================================================
    // S2 - Retrieve shipment by Shipment ID
    // =====================================================

    public Mono<ShipmentResponse> getShipmentById(
            String shipmentId) {

        return shipmentRepository.findById(shipmentId)

                .switchIfEmpty(Mono.defer(() ->
                        Mono.error(
                                new ShipmentNotFoundException(
                                        "shipment ID", shipmentId
                                )
                        )
                ))

                .map(shipmentMapper::toResponse);
    }


    // =====================================================
    // S3 - Create Shipment
    // =====================================================

    public Mono<ShipmentResponse> createShipment(CreateShipmentRequest request) {
        return orderServiceClient
                .getOrderForShipment(request.orderId())
                .flatMap(order -> {
                    // Validate Order Service response
                    if (!request.orderId().equals(order.orderId()) ||
                            order.status() == null ||
                            order.status().isBlank()) {
                        return Mono.error(
                                new ShipmentCreationException(
                                        HttpStatus.BAD_GATEWAY,
                                        "INVALID_ORDER_RESPONSE",
                                        "Invalid order details returned"
                                )
                        );
                    }
                    // Validate order status
                    if (!"PROCESSING".equals(order.status())) {
                        return Mono.error(
                                new ShipmentCreationException(
                                        HttpStatus.CONFLICT,
                                        "INVALID_ORDER_STATUS",
                                        "Shipment can only be created for " +
                                                "orders with PROCESSING status. " +
                                                "Current status: " + order.status()
                                )
                        );
                    }
                    // Build Shipment entity
                    Shipment shipment = buildShipment(request);
                    // Insert Shipment
                    return r2dbcEntityTemplate.insert(shipment)
                            .onErrorMap(
                                    DuplicateKeyException.class,
                                    exception -> new ShipmentCreationException(
                                            HttpStatus.CONFLICT,
                                            "DUPLICATE_SHIPMENT",
                                            "Shipment already exists for this order, " +
                                                    "or carrier and tracking number " +
                                                    "are already registered"
                                    )
                            )

                            .map(shipmentMapper::toResponse);
                });
    }


    // =====================================================
    // Helper - Build Shipment Entity
    // =====================================================

    private Shipment buildShipment(CreateShipmentRequest request) {
        OffsetDateTime now =
                OffsetDateTime.now(ZoneOffset.UTC)
                        .truncatedTo(ChronoUnit.MICROS);

        return Shipment.builder()
                .shipmentId("SHP-" + UUID.randomUUID())
                .orderId(request.orderId())
                .carrier(request.carrier().trim())
                .trackingNumber(request.trackingNumber().trim())
                .shipmentStatus(ShipmentStatus.LABEL_CREATED)
                .estimatedDelivery(request.estimatedDelivery())
                .shippedDate(null)
                .deliveredDate(null)
                .delayReason(null)
                .createdAt(now)
                .updatedAt(now)
                .build();
    }


    // =====================================================
    // S1 - Customer-scoped shipment retrieval
    // For future security integration
    // =====================================================

    public Mono<ShipmentResponse> getCustomerShipmentByOrderId(String orderId, String authenticatedCustomerId) {
        return getShipmentByOrderId(orderId)
                .flatMap(shipment ->
                        verifyOrderOwnership(
                                shipment.orderId(),
                                authenticatedCustomerId
                        ).thenReturn(shipment)
                );
    }


    // =====================================================
    // S2 - Customer-scoped shipment retrieval
    // For future security integration
    // =====================================================

    public Mono<ShipmentResponse> getCustomerShipmentById(
            String shipmentId,
            String authenticatedCustomerId) {

        return getShipmentById(shipmentId)
                .flatMap(shipment ->
                        verifyOrderOwnership(
                                shipment.orderId(),
                                authenticatedCustomerId
                        ).thenReturn(shipment)
                );
    }


    // =====================================================
    // Helper - Verify Customer Ownership
    // =====================================================

    private Mono<Void> verifyOrderOwnership(
            String orderId,
            String authenticatedCustomerId) {

        return orderServiceClient.getOrderById(orderId)
                .flatMap(order -> {
                    if (authenticatedCustomerId == null || authenticatedCustomerId.isBlank() || !authenticatedCustomerId.equals(order.customerId())) {
                        return Mono.<Void>error(
                                new ResponseStatusException(
                                        HttpStatus.FORBIDDEN,
                                        "Customer does not own this order"
                                )
                        );
                    }
                    return Mono.<Void>empty();
                });
    }

    public Mono<ShipmentResponse> updateShipmentStatus(String shipmentId, UpdateShipmentStatusRequest request) {

        return shipmentRepository.findById(shipmentId)
                .switchIfEmpty(
                        Mono.error(
                                new ShipmentNotFoundException(
                                        "shipment ID",
                                        shipmentId
                                )
                        )
                )
                .flatMap(shipment -> {
                    // Step 1: Validate version
                    if (!Objects.equals(shipment.getVersion(), request.getExpectedVersion())) {
                        return Mono.error(
                                new ShipmentUpdateException(
                                        HttpStatus.CONFLICT,
                                        "SHIPMENT_VERSION_CONFLICT",
                                        "Shipment version conflict for: " +
                                                shipmentId
                                )
                        );
                    }
                    // Step 2: Validate business rules
                    validateStatusTransition(shipment, request);

                    // Step 3: Update shipment fields
                    applyStatusUpdate(shipment, request);

                    // Step 4: Save using optimistic locking
                    return shipmentRepository.save(shipment)
                            .onErrorMap(
                                    OptimisticLockingFailureException.class,
                                    exception -> new ShipmentUpdateException(
                                            HttpStatus.CONFLICT,
                                            "SHIPMENT_VERSION_CONFLICT",
                                            "Shipment was modified by another request"
                                    )
                            )

                            .map(shipmentMapper::toResponse);
                });
    }

    private void validateStatusTransition(Shipment shipment, UpdateShipmentStatusRequest request) {
        ShipmentStatus currentStatus = shipment.getShipmentStatus();
        ShipmentStatus newStatus = request.getShipmentStatus();

        // Validate allowed transition
        if (!currentStatus.canTransitionTo(newStatus)) {

            throw new ShipmentUpdateException(
                    HttpStatus.CONFLICT,
                    "INVALID_SHIPMENT_STATUS_TRANSITION",
                    "Shipment cannot transition from " +
                            currentStatus + " to " + newStatus
            );
        }

        // Delay reason is mandatory for DELAYED status
        if (newStatus == ShipmentStatus.DELAYED &&
                (request.getDelayReason() == null ||
                        request.getDelayReason().isBlank())) {

            throw new ShipmentUpdateException(
                    HttpStatus.BAD_REQUEST,
                    "DELAY_REASON_REQUIRED",
                    "Delay reason is required for DELAYED status"
            );
        }
    }

    private void applyStatusUpdate(Shipment shipment, UpdateShipmentStatusRequest request) {
        ShipmentStatus newStatus = request.getShipmentStatus();
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
        // Update shipment status
        shipment.setShipmentStatus(newStatus);
        // Record shipped date only the first time
        // shipment enters IN_TRANSIT
        if (newStatus == ShipmentStatus.IN_TRANSIT && shipment.getShippedDate() == null) {
            shipment.setShippedDate(now);
        }
        // Record delivered date
        if (newStatus == ShipmentStatus.DELIVERED) {
            if (shipment.getShippedDate() == null || now.isBefore(shipment.getShippedDate())) {
                throw new ShipmentUpdateException(
                        HttpStatus.CONFLICT,
                        "INVALID_DELIVERY_DATE",
                        "Delivery cannot precede shipment"
                );
            }
            shipment.setDeliveredDate(now);
        }

        // Update or clear delay reason
        if (newStatus == ShipmentStatus.DELAYED) {
            shipment.setDelayReason(request.getDelayReason());
        } else {
            shipment.setDelayReason(null);
        }

        // Update estimated delivery only if supplied
        if (request.hasEstimatedDelivery()) {
            shipment.setEstimatedDelivery(request.getEstimatedDelivery());
        }
        // Update last modified timestamp
        shipment.setUpdatedAt(now);
    }

}