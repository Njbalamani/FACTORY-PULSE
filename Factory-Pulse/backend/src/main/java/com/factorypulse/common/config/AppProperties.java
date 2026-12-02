package com.factorypulse.common.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private final Security security = new Security();
    private final Cors cors = new Cors();
    private final Simulation simulation = new Simulation();
    private final Uploads uploads = new Uploads();
    private final Seed seed = new Seed();

    @Getter
    @Setter
    public static class Security {
        private String jwtSecret;
        private long accessTokenMinutes = 60;
        private long refreshTokenDays = 7;
        private String issuer = "factorypulse";
    }

    @Getter
    @Setter
    public static class Cors {
        private String allowedOrigins = "http://localhost:5173";

        public List<String> originList() {
            return Arrays.stream(allowedOrigins.split(",")).map(String::trim).filter(s -> !s.isBlank()).toList();
        }
    }

    @Getter
    @Setter
    public static class Simulation {
        private boolean enabled = true;
        private long intervalMs = 12000;
        private int maxUnitsPerTick = 8;
    }

    @Getter
    @Setter
    public static class Uploads {
        private String directory = "./uploads";
    }

    @Getter
    @Setter
    public static class Seed {
        private boolean enabled = true;
    }
}
