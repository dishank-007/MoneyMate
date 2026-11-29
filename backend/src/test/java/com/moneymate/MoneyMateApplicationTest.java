package com.moneymate;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MoneyMateApplicationTest {

    @Test
    void convertsRenderPostgresUrlWithoutPort() {
        Map<String, String> props = MoneyMateApplication.resolveDatasourceProperties(
                "postgresql://moneymate:secret%40123@dpg-abc123-a/moneymate",
                null, null, null
        );

        assertEquals("jdbc:postgresql://dpg-abc123-a/moneymate", props.get("spring.datasource.url"));
        assertEquals("org.postgresql.Driver", props.get("spring.datasource.driver-class-name"));
        assertEquals("moneymate", props.get("spring.datasource.username"));
        assertEquals("secret@123", props.get("spring.datasource.password"));
    }

    @Test
    void convertsPostgresUrlWithPortAndQuery() {
        Map<String, String> props = MoneyMateApplication.resolveDatasourceProperties(
                "postgres://user:pass@ep-host.neon.tech:5432/neondb?sslmode=require",
                null, null, null
        );

        assertEquals("jdbc:postgresql://ep-host.neon.tech:5432/neondb?sslmode=require", props.get("spring.datasource.url"));
        assertEquals("org.postgresql.Driver", props.get("spring.datasource.driver-class-name"));
        assertEquals("user", props.get("spring.datasource.username"));
        assertEquals("pass", props.get("spring.datasource.password"));
    }

    @Test
    void convertsMysqlUrlAndRespectsExplicitOverrides() {
        Map<String, String> props = MoneyMateApplication.resolveDatasourceProperties(
                "mysql://root:pass@mysql.internal:3306/moneymate?useSSL=false",
                "custom.Driver", "overrideUser", ""
        );

        assertEquals("jdbc:mysql://mysql.internal:3306/moneymate?useSSL=false", props.get("spring.datasource.url"));
        assertFalse(props.containsKey("spring.datasource.driver-class-name"));
        assertFalse(props.containsKey("spring.datasource.username"));
        assertEquals("pass", props.get("spring.datasource.password"));
    }

    @Test
    void setsDriverForJdbcPostgresUrl() {
        Map<String, String> props = MoneyMateApplication.resolveDatasourceProperties(
                "jdbc:postgresql://localhost:5432/moneymate",
                null, null, null
        );

        assertEquals("jdbc:postgresql://localhost:5432/moneymate", props.get("spring.datasource.url"));
        assertEquals("org.postgresql.Driver", props.get("spring.datasource.driver-class-name"));
    }
}
