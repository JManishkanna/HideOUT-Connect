package com.hideout.connect.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        Jwt jwt,
        Refresh refresh,
        Cors cors,
        String frontendUrl) {
    public record Jwt(String secret, Duration accessTtl) {}
    public record Refresh(Duration ttl, boolean cookieSecure) {}
    public record Cors(List<String> origins) {}
}
