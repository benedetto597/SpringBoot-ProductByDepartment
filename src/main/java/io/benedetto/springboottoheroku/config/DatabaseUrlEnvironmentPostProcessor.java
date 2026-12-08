package io.benedetto.springboottoheroku.config;

import java.util.HashMap;
import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

public class DatabaseUrlEnvironmentPostProcessor implements EnvironmentPostProcessor {

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        String databaseUrl = environment.getProperty("DATABASE_URL");
        if (databaseUrl == null || databaseUrl.trim().isEmpty()) {
            return;
        }
        DatabaseUrlParser.ParsedDatabaseUrl parsed = DatabaseUrlParser.parse(databaseUrl);
        Map<String, Object> props = new HashMap<>();
        props.put("spring.datasource.url", parsed.getJdbcUrl());
        if (parsed.getUsername() != null) {
            props.put("spring.datasource.username", parsed.getUsername());
        }
        if (parsed.getPassword() != null) {
            props.put("spring.datasource.password", parsed.getPassword());
        }
        environment.getPropertySources().addFirst(new MapPropertySource("databaseUrlProperties", props));
    }
}
