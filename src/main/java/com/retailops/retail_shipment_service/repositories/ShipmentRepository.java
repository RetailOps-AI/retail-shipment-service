package com.retailops.retail_shipment_service.repositories;

import com.retailops.retail_shipment_service.entities.Shipment;

import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;

import reactor.core.publisher.Mono;

@Repository
public interface ShipmentRepository
        extends ReactiveCrudRepository<Shipment, String> {

    Mono<Shipment> findByOrderId(String orderId);
}