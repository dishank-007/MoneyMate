package com.moneymate;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

@SpringBootApplication
public class MoneyMateApplication {

    private static final Map<String, String[]> URI_SCHEME_TO_JDBC = Map.of(
            "postgres", new String[]{"jdbc:postgresql://", "org.postgresql.Driver"},
            "postgresql", new String[]{"jdbc:postgresql://", "org.postgresql.Driver"},
            "mysql", new String[]{"jdbc:mysql://", "com.mysql.cj.jdbc.Driver"}
    );

    public static void main(String[] args) {
        configureDatasourceFromEnv();
        SpringApplication.run(MoneyMateApplication.class, args);
    }

    /**
     * Normalizes cloud DATABASE_URL / DB_URL values (e.g. Render postgres:// or mysql:// URLs)
     * into JDBC URLs, credentials, and driver class names before Spring initializes HikariCP.
     */
    static void configureDatasourceFromEnv() {
        String rawUrl = firstNonBlank(System.getenv("DB_URL"), System.getenv("DATABASE_URL"));
        Map<String, String> resolved = resolveDatasourceProperties(
                rawUrl,
                System.getenv("DB_DRIVER"),
                System.getenv("DB_USERNAME"),
                System.getenv("DB_PASSWORD")
        );
        resolved.forEach(System::setProperty);
    }

    static Map<String, String> resolveDatasourceProperties(
            String rawUrl,
            String explicitDriver,
            String explicitUsername,
            String explicitPassword) {
        Map<String, String> props = new LinkedHashMap<>();
        if (isBlank(rawUrl)) {
            return props;
        }
        String trimmedUrl = rawUrl.trim();

        if (trimmedUrl.startsWith("jdbc:")) {
            props.put("spring.datasource.url", trimmedUrl);
            if (isBlank(explicitDriver)) {
                if (trimmedUrl.startsWith("jdbc:postgresql://")) {
                    props.put("spring.datasource.driver-class-name", "org.postgresql.Driver");
                } else if (trimmedUrl.startsWith("jdbc:mysql://")) {
                    props.put("spring.datasource.driver-class-name", "com.mysql.cj.jdbc.Driver");
                }
            }
            return props;
        }

        int schemeIdx = trimmedUrl.indexOf("://");
        if (schemeIdx <= 0) {
            return props;
        }
        String scheme = trimmedUrl.substring(0, schemeIdx).toLowerCase();
        String[] jdbcTarget = URI_SCHEME_TO_JDBC.get(scheme);
        if (jdbcTarget == null) {
            return props;
        }

        try {
            URI uri = new URI(trimmedUrl);
            String host = uri.getHost();
            if (host == null) {
                return props;
            }
            String portPart = uri.getPort() > 0 ? ":" + uri.getPort() : "";
            String pathPart = uri.getRawPath() != null ? uri.getRawPath() : "";
            String queryPart = (uri.getRawQuery() != null && !uri.getRawQuery().isEmpty())
                    ? "?" + uri.getRawQuery()
                    : "";

            props.put("spring.datasource.url", jdbcTarget[0] + host + portPart + pathPart + queryPart);
            if (isBlank(explicitDriver)) {
                props.put("spring.datasource.driver-class-name", jdbcTarget[1]);
            }

            String userInfo = uri.getRawUserInfo();
            if (userInfo != null && !userInfo.isEmpty()) {
                String[] parts = userInfo.split(":", 2);
                if (isBlank(explicitUsername)) {
                    props.put("spring.datasource.username", URLDecoder.decode(parts[0], StandardCharsets.UTF_8));
                }
                if (parts.length > 1 && isBlank(explicitPassword)) {
                    props.put("spring.datasource.password", URLDecoder.decode(parts[1], StandardCharsets.UTF_8));
                }
            }
        } catch (Exception ignored) {
            // Fall back to Spring Boot's standard environment binding
        }
        return props;
    }

    private static String firstNonBlank(String a, String b) {
        if (!isBlank(a)) return a.trim();
        if (!isBlank(b)) return b.trim();
        return null;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
