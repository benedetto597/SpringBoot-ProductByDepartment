package io.benedetto.springboottoheroku;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ApiBehaviourTest extends ApiTestSupport {

    @ParameterizedTest
    @ValueSource(strings = {"/api/auth/products", "/api/auth/categories", "/api/auth/users"})
    void anonymousPagesRedirectToLogin(String path) {
        HttpResponse<String> response = get(path, null);
        assertEquals(302, response.statusCode());
        assertTrue(response.headers().firstValue("location").orElseThrow().endsWith("/"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/", "/register", "/css/producthub.css", "/img/general.svg"})
    void publicResourcesStayPublic(String path) {
        assertEquals(200, get(path, null).statusCode());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/auth/products", "/api/auth/categories", "/api/auth/users"})
    void signedInPagesRender(String path) {
        assertEquals(200, get(path, guest()).statusCode());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/auth/product/getAllProducts", "/api/auth/category/getAllCategories"})
    void readsNeedASession(String path) {
        assertEquals(401, get(path, null).statusCode());
        assertEquals(200, get(path, guest()).statusCode());
        assertEquals(401, get(path, "benedetto=not-a-jwt").statusCode());
    }

    @Test
    void missingResourcesAndWrongMethodsAreClientErrors() {
        String cookie = guest();
        assertEquals(404, get("/css/nope.css", null).statusCode());
        assertEquals(404, get("/api/auth/nope", cookie).statusCode());
        assertEquals(405, put("/api/auth/product/getAllProducts", cookie, null).statusCode());
    }

    @Test
    void demoCleanupKeepsPromotedAdmins() {
        String newest = "select max(id) from app_user";
        admin();
        int adminId = jdbc.queryForObject(newest, Integer.class);
        guest();
        int visitorId = jdbc.queryForObject(newest, Integer.class);
        jdbc.update("update app_user set created_at = now() - interval '48 hours' where id in (?, ?)",
            adminId, visitorId);

        guest();

        String exists = "select count(*) from app_user where id = ?";
        assertEquals(0, jdbc.queryForObject(exists, Integer.class, visitorId));
        assertEquals(1, jdbc.queryForObject(exists, Integer.class, adminId));
    }

    @Test
    void sessionCookieIsHardened() {
        String header = post("/api/auth/guest", null, null).headers().firstValue("set-cookie").orElseThrow();
        assertTrue(header.contains("HttpOnly"), header);
        assertTrue(header.contains("Secure"), header);
        assertTrue(header.contains("SameSite=Strict"), header);
        assertTrue(header.contains("Path=/"), header);
        assertTrue(header.contains("Max-Age=86400"), header);
    }

    @Test
    void signoutExpiresTheCookie() {
        HttpResponse<String> response = post("/api/auth/signout", null, null);
        assertEquals(200, response.statusCode());
        assertTrue(response.headers().firstValue("set-cookie").orElseThrow().contains("Max-Age=0"));
    }

    @Test
    void signupCannotChooseRolesAndSigninChecksThePassword() {
        String body = "{\"username\":\"newcomer\",\"name\":\"N\",\"last_name\":\"C\","
            + "\"email\":\"newcomer@example.com\",\"password\":\"correct-horse\",\"roles\":[\"ROLE_ADMIN\"]}";
        assertEquals(200, post("/api/auth/signup", null, body).statusCode());
        HttpResponse<String> ok = post("/api/auth/signin", null,
            "{\"username\":\"newcomer\",\"password\":\"correct-horse\"}");
        assertEquals(200, ok.statusCode());
        assertEquals("[ROLE_USER]", object(ok).get("roles").toString());
        assertEquals(401, post("/api/auth/signin", null,
            "{\"username\":\"newcomer\",\"password\":\"wrong-horse\"}").statusCode());
    }

    @Test
    void invalidInputIsRejected() {
        String cookie = guest();
        int categoryId = seedCategoryId();
        String path = "/api/auth/product/createProduct";
        assertEquals(400, post(path, cookie, product("x", "-1", categoryId)).statusCode());
        assertEquals(400, post(path, cookie, product("x", "1000000.01", categoryId)).statusCode());
        assertEquals(400, post(path, cookie, product("", "1", categoryId)).statusCode());
        assertEquals(400, post(path, cookie, product("x", "1", 999999)).statusCode());
        assertEquals(400, post(path, cookie, "not json").statusCode());
        assertEquals(404, get("/api/auth/product/getProductById/999999", cookie).statusCode());
        assertEquals(404, delete("/api/auth/product/deleteProduct/999999", cookie).statusCode());
    }

    @Test
    void priceSurvivesARoundTrip() {
        String cookie = guest();
        int id = idOf(post("/api/auth/product/createProduct", cookie,
            product("Exact", "19.99", seedCategoryId())));
        HttpResponse<String> found = get("/api/auth/product/getProductById/" + id, cookie);
        assertEquals(19.99, ((Number) object(found).get("price")).doubleValue(), 0.0);
        delete("/api/auth/product/deleteProduct/" + id, cookie);
    }
}
