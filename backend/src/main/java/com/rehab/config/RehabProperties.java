package com.rehab.config;

import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

import lombok.Data;

@Data
@ConfigurationProperties(prefix = "rehab")
public class RehabProperties {
    private Jwt jwt = new Jwt();
    private Upload upload = new Upload();
    private Cors cors = new Cors();

    @Data
    public static class Jwt {
        private String secret = "rehab-system-jwt-secret-key-please-change-me-2025";
        private long expireHours = 72;
    }

    @Data
    public static class Upload {
        private String baseDir = "./uploads";
        private long signExpireSeconds = 300;
        private String signSecret = "rehab-video-sign-secret-key-2025";
    }

    @Data
    public static class Cors {
        private List<String> allowedOrigins = new ArrayList<>(List.of("http://localhost:5173"));
    }
}
