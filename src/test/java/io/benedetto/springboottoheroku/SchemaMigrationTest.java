package io.benedetto.springboottoheroku;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

/** A database created by the previous release must be upgraded in place, keeping its rows. */
class SchemaMigrationTest {

    @Test
    void upgradesAnExistingDatabaseWithoutLosingData() throws Exception {
        String url = System.getenv("SPRING_DATASOURCE_URL");
        String username = System.getenv("SPRING_DATASOURCE_USERNAME");
        String password = System.getenv("SPRING_DATASOURCE_PASSWORD");
        new JdbcTemplate(new DriverManagerDataSource(url, username, password))
            .execute("create database legacy");
        String legacyUrl = url.substring(0, url.lastIndexOf('/') + 1) + "legacy";

        DriverManagerDataSource legacy = new DriverManagerDataSource(legacyUrl, username, password);
        new ResourceDatabasePopulator(new ClassPathResource("db/legacy-schema.sql")).execute(legacy);
        JdbcTemplate jdbc = new JdbcTemplate(legacy);
        jdbc.execute("insert into role(name) values ('ROLE_USER')");
        jdbc.execute("insert into category(created_at, name, seed) values (now(), 'Old', false)");
        jdbc.execute("insert into product(created_at, name, price, quantity, seed, category_id) "
            + "select now(), 'Old item', 19.99, 7, false, id from category");
        jdbc.execute("insert into app_user(created_at, email, last_name, name, password, seed, username) "
            + "values (now(), 'old@example.com', 'L', 'N', 'x', false, 'olduser')");
        jdbc.execute("insert into user_roles select u.id, r.id from app_user u, role r");

        SpringApplication application = new SpringApplication(SpringboottoherokuApplication.class);
        try (ConfigurableApplicationContext context = application.run(
                "--spring.datasource.url=" + legacyUrl, "--server.port=0", "--app.demo-mode=false")) {
            assertEquals(0, new BigDecimal("19.99").compareTo(
                jdbc.queryForObject("select price from product where name = 'Old item'", BigDecimal.class)));
            assertEquals("numeric(12,2)", jdbc.queryForObject(
                "select data_type || '(' || numeric_precision || ',' || numeric_scale || ')' "
                    + "from information_schema.columns where table_name = 'product' and column_name = 'price'",
                String.class));
            assertEquals(1, jdbc.queryForObject("select count(*) from product", Integer.class));
            assertEquals(1, jdbc.queryForObject("select count(*) from user_roles", Integer.class));
            assertEquals(2, jdbc.queryForObject(
                "select count(*) from flyway_schema_history where success", Integer.class));
            assertEquals("validate",
                context.getEnvironment().getProperty("spring.jpa.hibernate.ddl-auto"));

            String port = context.getEnvironment().getProperty("local.server.port");
            HttpResponse<String> guest = HttpClient.newHttpClient().send(
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/auth/guest"))
                    .POST(HttpRequest.BodyPublishers.noBody()).build(),
                HttpResponse.BodyHandlers.ofString());
            assertEquals(404, guest.statusCode(), "guest access only exists in demo mode");
        }
    }
}
