package com.retailops.retail_shipment_service.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;

import java.io.IOException;
import java.io.InputStream;
import java.security.interfaces.RSAPublicKey;
import java.util.List;

@Configuration
public class JwtConfig {

    @Value("${jwt.public-key}")
    private Resource publicKeyResource;

    @Value("${jwt.issuer}")
    private String issuer;

    @Value("${jwt.audience}")
    private String audience;


    @Bean
    public ReactiveJwtDecoder jwtDecoder() throws IOException {
        RSAPublicKey publicKey;
        try (InputStream input = publicKeyResource.getInputStream()) {
            publicKey = RsaKeyConverters.x509().convert(input);
        }
        NimbusReactiveJwtDecoder decoder = NimbusReactiveJwtDecoder.withPublicKey(publicKey).build();
        OAuth2TokenValidator<Jwt> issuerValidator = JwtValidators.createDefaultWithIssuer(issuer);
        OAuth2TokenValidator<Jwt> audienceValidator = this::validateAudience;

        OAuth2TokenValidator<Jwt> claimsValidator = this::validateRequiredClaims;
        decoder.setJwtValidator(
                new DelegatingOAuth2TokenValidator<>(
                        issuerValidator,
                        audienceValidator,
                        claimsValidator
                )
        );

        return decoder;
    }


    private OAuth2TokenValidatorResult validateAudience(Jwt jwt) {
        if (jwt.getAudience() != null && jwt.getAudience().contains(audience)) {
            return OAuth2TokenValidatorResult.success();
        }
        return OAuth2TokenValidatorResult.failure(
                new OAuth2Error(
                        "invalid_token",
                        "Invalid token audience",
                        null
                )
        );
    }


    private OAuth2TokenValidatorResult validateRequiredClaims(Jwt jwt) {
        String role = jwt.getClaimAsString("role");
        String customerId = jwt.getClaimAsString("customerId");

        boolean valid = jwt.getExpiresAt() != null
                            && jwt.getSubject() != null
                            && !jwt.getSubject().isBlank()
                            && role != null
                            && List.of(
                            "CUSTOMER",
                            "SUPPORT",
                            "FULFILLMENT",
                            "ADMIN",
                            "SYSTEM"
        ).contains(role);

        if ("CUSTOMER".equals(role)) {
            valid = valid
                    && customerId != null
                    && !customerId.isBlank();
        }

        if (valid) {
            return OAuth2TokenValidatorResult.success();
        }

        return OAuth2TokenValidatorResult.failure(
                new OAuth2Error(
                        "invalid_token",
                        "Required JWT claims are missing or invalid",
                        null
                )
        );
    }
}