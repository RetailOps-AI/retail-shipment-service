package com.retailops.retail_shipment_service.security;

import com.retailops.retail_shipment_service.clients.OrderServiceClient;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;

import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class ShipmentAuthorizationService {

    private final OrderServiceClient orderServiceClient;

    public Mono<Void> verifyReadAccess(String orderId) {

        return ReactiveSecurityContextHolder
                .getContext()
                .map(SecurityContext::getAuthentication)
                .filter(JwtAuthenticationToken.class::isInstance)
                .cast(JwtAuthenticationToken.class)
                .filter(JwtAuthenticationToken::isAuthenticated)
                .switchIfEmpty(Mono.error(
                        new ResponseStatusException(
                                HttpStatus.UNAUTHORIZED,
                                "Authentication required"
                        )
                ))
                .flatMap(authentication -> {
                    String role = authentication
                            .getToken()
                            .getClaimAsString("role");

                    return switch (role) {
                        case "ADMIN",
                             "SUPPORT",
                             "FULFILLMENT",
                             "SYSTEM" -> Mono.empty();
                        case "CUSTOMER" ->
                                orderServiceClient
                                        .verifyOrderAccess(orderId);

                        default -> Mono.error(
                                new ResponseStatusException(
                                        HttpStatus.FORBIDDEN,
                                        "Access denied"
                                )
                        );
                    };
                });
    }
}