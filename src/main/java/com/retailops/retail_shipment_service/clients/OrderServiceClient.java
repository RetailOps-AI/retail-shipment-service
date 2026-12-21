package com.retailops.retail_shipment_service.clients;

import com.retailops.retail_shipment_service.dtos.responses.OrderValidationResponse;
import com.retailops.retail_shipment_service.dtos.responses.OrderOwnershipResponse;
import com.retailops.retail_shipment_service.exceptions.ShipmentCreationException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.codec.DecodingException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.concurrent.TimeoutException;

@Component
public class OrderServiceClient {

    private static final Logger log = LoggerFactory.getLogger(OrderServiceClient.class);

    private final WebClient webClient;

    public OrderServiceClient(@Qualifier("orderWebClient") WebClient webClient) {
        this.webClient = webClient;
    }


    // Used by S3 - Shipment creation

    public Mono<OrderValidationResponse> getOrderForShipment(String orderId) {
        return webClient.get()
                .uri("/api/v1/orders/{orderId}", orderId)
                .retrieve()
                .bodyToMono(OrderValidationResponse.class)
                .switchIfEmpty(Mono.error(
                        new ShipmentCreationException(
                                HttpStatus.BAD_GATEWAY,
                                "INVALID_ORDER_RESPONSE",
                                "Order Service returned an empty response"
                        )
                )).timeout(Duration.ofSeconds(5))
                .doOnError(error -> {
                    log.error("Order Service request failed", error);
                })
                .onErrorMap(
                        WebClientResponseException.class,
                        this::handleResponseError
                ).onErrorMap(
                        WebClientRequestException.class,
                        exception -> new ShipmentCreationException(
                                HttpStatus.SERVICE_UNAVAILABLE,
                                "ORDER_SERVICE_UNAVAILABLE",
                                "Unable to connect to Order Service"
                        )
                ).onErrorMap(
                        TimeoutException.class,
                        exception -> new ShipmentCreationException(
                                HttpStatus.SERVICE_UNAVAILABLE,
                                "ORDER_SERVICE_TIMEOUT",
                                "Order Service did not respond in time"
                        )
                ).onErrorMap(
                        DecodingException.class,
                        exception -> new ShipmentCreationException(
                                HttpStatus.BAD_GATEWAY,
                                "INVALID_ORDER_RESPONSE",
                                "Invalid response from Order Service"
                        )
                );
    }


    // Used by S1 and S2 - Customer ownership verification

    public Mono<OrderOwnershipResponse> getOrderById(String orderId) {

        return getOrderForShipment(orderId)
                .filter(order ->
                        orderId.equals(order.orderId())
                ).switchIfEmpty(Mono.error(
                        new IllegalStateException(
                                "Invalid order details returned"
                        )
                )).map(order -> new OrderOwnershipResponse(
                        order.orderId(),
                        order.customerId()
                )).onErrorMap(exception ->
                        new ResponseStatusException(
                                HttpStatus.BAD_GATEWAY,
                                "Unable to verify order ownership",
                                exception
                        )
                );
    }


    // Common HTTP error handling

    private ShipmentCreationException handleResponseError(
            WebClientResponseException exception) {

        if (exception.getStatusCode().value() == 404) {

            return new ShipmentCreationException(
                    HttpStatus.NOT_FOUND,
                    "ORDER_NOT_FOUND",
                    "Order does not exist"
            );
        }

        if (exception.getStatusCode().is5xxServerError()) {

            return new ShipmentCreationException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "ORDER_SERVICE_UNAVAILABLE",
                    "Order Service is currently unavailable"
            );
        }

        return new ShipmentCreationException(
                HttpStatus.BAD_GATEWAY,
                "ORDER_SERVICE_ERROR",
                "Unable to retrieve order details"
        );
    }

    public Mono<Void> verifyOrderAccess(String orderId) {
        return webClient.get()
                .uri("/api/v1/orders/{orderId}", orderId)
                .retrieve()
                .toBodilessEntity()
                .then()
                .timeout(Duration.ofSeconds(5))
                .onErrorMap(
                        WebClientResponseException.class,
                        exception -> {
                            int status = exception.getStatusCode().value();
                            if (status == 401) {
                                return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication failed");
                            }
                            if (status == 403 || status == 404) {
                                return new ResponseStatusException(HttpStatus.FORBIDDEN, "Access to shipment denied");
                            }
                            if (status >= 500) {
                                return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Order Service unavailable");
                            }
                            return new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Unable to verify order access");
                        }
                )
                .onErrorMap(WebClientRequestException.class,
                        exception -> new ResponseStatusException(
                                HttpStatus.SERVICE_UNAVAILABLE,
                                "Order Service unavailable",
                                exception
                        )
                )
                .onErrorMap(
                        TimeoutException.class,
                        exception -> new ResponseStatusException(
                                HttpStatus.SERVICE_UNAVAILABLE,
                                "Order Service timed out",
                                exception
                        )
                );
    }
}