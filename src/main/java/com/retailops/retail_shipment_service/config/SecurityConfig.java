package com.retailops.retail_shipment_service.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.http.HttpMethod;

import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;

import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(
            ServerHttpSecurity http) {

        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .logout(ServerHttpSecurity.LogoutSpec::disable)
                .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
                .authorizeExchange(auth -> auth
                        // Swagger and health endpoints
                        .pathMatchers(
                                HttpMethod.GET,
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/v3/api-docs/**",
                                "/webjars/**",
                                "/actuator/health"
                        ).permitAll()
                        // S1 - Retrieve shipment by order ID
                        .pathMatchers(HttpMethod.GET,"/api/v1/shipments/orders/{orderId}"
                        ).hasAnyRole(
                                "CUSTOMER",
                                "SUPPORT",
                                "FULFILLMENT",
                                "ADMIN",
                                "SYSTEM"
                        )
                        // S2 - Retrieve shipment by shipment ID
                        .pathMatchers(HttpMethod.GET,"/api/v1/shipments/{shipmentId}"
                        ).hasAnyRole(
                                "CUSTOMER",
                                "SUPPORT",
                                "FULFILLMENT",
                                "ADMIN",
                                "SYSTEM"
                        )
                        // S3 - Create shipment
                        .pathMatchers(HttpMethod.POST,"/api/v1/shipments"
                        ).hasRole("FULFILLMENT")
                        // S4 - Update shipment status
                        .pathMatchers(HttpMethod.PATCH,"/api/v1/shipments/{shipmentId}/status"
                        ).hasRole("FULFILLMENT")
                        .anyExchange().denyAll()
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                )
                .build();
    }


    @Bean
    public ReactiveJwtAuthenticationConverterAdapter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authoritiesConverter = new JwtGrantedAuthoritiesConverter();
        authoritiesConverter.setAuthoritiesClaimName("role");
        authoritiesConverter.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);
        return new ReactiveJwtAuthenticationConverterAdapter(converter);
    }
}