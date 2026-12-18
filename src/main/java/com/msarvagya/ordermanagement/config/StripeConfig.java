package com.msarvagya.ordermanagement.config;

import com.stripe.StripeClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(StripeProperties.class)
public class StripeConfig {
    @Bean
    public StripeClient stripeClient(StripeProperties props) {
        return StripeClient.builder()
                .setApiKey(props.secretKey())
                .setConnectTimeout(props.connectionTimeoutMs())
                .setReadTimeout(props.readTimeoutMs())
                .setMaxNetworkRetries(props.maxNetworkRetries())
                .build();
    }
}
