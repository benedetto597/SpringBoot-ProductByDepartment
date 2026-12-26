package io.benedetto.springboottoheroku;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.benedetto.springboottoheroku.model.ERole;
import io.benedetto.springboottoheroku.model.User;
import io.benedetto.springboottoheroku.repository.RepoRole;
import io.benedetto.springboottoheroku.repository.RepoUser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.json.JsonParserFactory;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Black-box HTTP tests: only the JDK client talks to the running application, so the same
 * assertions hold before and after a framework upgrade.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "app.demo-mode=true", "app.cookie-secure=true",
    "app.max-demo-rows=1000", "app.max-demo-users=10000"
})
abstract class ApiTestSupport {

    @Value("${local.server.port}")
    private int port;

    @Autowired
    protected RepoUser users;
    @Autowired
    protected RepoRole roles;
    @Autowired
    protected PasswordEncoder encoder;
    @Autowired
    protected JdbcTemplate jdbc;

    private final HttpClient http = HttpClient.newHttpClient();

    protected HttpResponse<String> send(String method, String path, String cookie, String json) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
            .method(method, json == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(json));
        if (json != null) {
            request.header("Content-Type", "application/json");
        }
        if (cookie != null) {
            request.header("Cookie", cookie);
        }
        try {
            return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        } catch (Exception e) {
            throw new IllegalStateException(method + " " + path, e);
        }
    }

    protected HttpResponse<String> get(String path, String cookie) {
        return send("GET", path, cookie, null);
    }

    protected HttpResponse<String> post(String path, String cookie, String json) {
        return send("POST", path, cookie, json);
    }

    protected HttpResponse<String> put(String path, String cookie, String json) {
        return send("PUT", path, cookie, json);
    }

    protected HttpResponse<String> delete(String path, String cookie) {
        return send("DELETE", path, cookie, null);
    }

    protected static String cookieOf(HttpResponse<String> response) {
        return response.headers().firstValue("set-cookie").orElseThrow().split(";", 2)[0];
    }

    protected static Map<String, Object> object(HttpResponse<String> response) {
        return JsonParserFactory.getJsonParser().parseMap(response.body());
    }

    protected static List<Object> array(HttpResponse<String> response) {
        return JsonParserFactory.getJsonParser().parseList(response.body());
    }

    protected static int idOf(HttpResponse<String> response) {
        assertEquals(200, response.statusCode(), response.body());
        return ((Number) object(response).get("id")).intValue();
    }

    protected String guest() {
        HttpResponse<String> response = post("/api/auth/guest", null, null);
        assertEquals(200, response.statusCode(), response.body());
        return cookieOf(response);
    }

    /** No API grants ROLE_ADMIN, so the account is created directly in the database. */
    protected String admin() {
        String name = "adm" + UUID.randomUUID().toString().substring(0, 8);
        String secret = UUID.randomUUID().toString();
        User user = new User("Admin", name, "Tester", name + "@example.com", encoder.encode(secret));
        user.setRoles(new HashSet<>(Set.of(roles.findByName(ERole.ROLE_ADMIN).orElseThrow())));
        users.save(user);
        HttpResponse<String> response = post("/api/auth/signin", null,
            "{\"username\":\"" + name + "\",\"password\":\"" + secret + "\"}");
        assertEquals(200, response.statusCode(), response.body());
        return cookieOf(response);
    }

    protected int seedProductId() {
        return jdbc.queryForObject("select min(id) from product where seed", Integer.class);
    }

    protected int seedCategoryId() {
        return jdbc.queryForObject("select min(id) from category where seed", Integer.class);
    }

    protected int count(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Integer.class);
    }

    protected static String category(String name) {
        return "{\"name\":\"" + name + "\",\"description\":\"test\"}";
    }

    protected static String product(String name, String price, int categoryId) {
        return "{\"name\":\"" + name + "\",\"description\":\"test\",\"price\":" + price
            + ",\"quantity\":3,\"image\":\"\",\"category\":{\"id\":" + categoryId + "}}";
    }

    protected static String user(String username) {
        return "{\"username\":\"" + username + "\",\"name\":\"A\",\"last_name\":\"B\",\"email\":\""
            + username + "@example.com\",\"password\":\"" + UUID.randomUUID() + "\"}";
    }
}
