package com.hideout.connect.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        Jwt jwt,
        Refresh refresh,
        Cors cors,
        String frontendUrl,
        Cupid cupid,
        Cloudinary cloudinary) {
    public record Jwt(String secret, Duration accessTtl) {}
    public record Refresh(Duration ttl, boolean cookieSecure) {}
    public record Cors(List<String> origins) {}
    public record Cupid(String apiKey, String model, String baseUrl, Duration timeout) {}
    public record Cloudinary(String cloudName, String apiKey, String apiSecret, String baseUrl,
            long imageMaxBytes, long voiceMaxBytes) {}
}
