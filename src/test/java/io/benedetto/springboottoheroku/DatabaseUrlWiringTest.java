package io.benedetto.springboottoheroku;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.context.ConfigurableApplicationContext;

/** The hosted demo is configured only through DATABASE_URL, so its registration must not break. */
class DatabaseUrlWiringTest {

    static class Empty {
    }

    @Test
    void databaseUrlBecomesDatasourceProperties() {
        SpringApplication application = new SpringApplication(Empty.class);
        application.setWebApplicationType(WebApplicationType.NONE);
        try (ConfigurableApplicationContext context =
                application.run("--DATABASE_URL=postgres://someone@db-host:6000/shop")) {
            assertEquals("jdbc:postgresql://db-host:6000/shop",
                context.getEnvironment().getProperty("spring.datasource.url"));
            assertEquals("someone", context.getEnvironment().getProperty("spring.datasource.username"));
        }
    }
}
