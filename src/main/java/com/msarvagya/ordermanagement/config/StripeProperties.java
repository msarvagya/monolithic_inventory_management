package com.msarvagya.ordermanagement.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "stripe")
public record StripeProperties(
        @NotBlank String secretKey,
        @NotBlank String webhookSecret,
        @NotBlank int connectionTimeoutMs,
        @NotBlank int readTimeoutMs,
        int maxNetworkRetries
) {}
