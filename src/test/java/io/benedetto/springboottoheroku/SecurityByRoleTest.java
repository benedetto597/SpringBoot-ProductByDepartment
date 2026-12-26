package io.benedetto.springboottoheroku;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Every route that changes data, tried as anonymous, guest and admin. */
class SecurityByRoleTest extends ApiTestSupport {

    @ParameterizedTest(name = "anonymous {0} {1} -> 401")
    @CsvSource({
        "POST,   /api/auth/product/createProduct",
        "PUT,    /api/auth/product/updateProduct/1",
        "DELETE, /api/auth/product/deleteProduct/1",
        "POST,   /api/auth/category/createCategory",
        "PUT,    /api/auth/category/updateCategory/1",
        "DELETE, /api/auth/category/deleteCategory/1",
        "POST,   /api/auth/user/createUser",
        "PUT,    /api/auth/user/updateUser/1",
        "DELETE, /api/auth/user/deleteUser/1"
    })
    void anonymousCannotModifyData(String method, String path) {
        int products = count("product");
        int categories = count("category");
        int accounts = count("app_user");

        assertEquals(401, send(method, path, null, "DELETE".equals(method) ? null : "{}").statusCode());

        assertEquals(products, count("product"));
        assertEquals(categories, count("category"));
        assertEquals(accounts, count("app_user"));
    }

    @Test
    void guestManagesVisitorRows() {
        assertVisitorLifecycle(guest());
    }

    @Test
    void adminManagesVisitorRows() {
        assertVisitorLifecycle(admin());
    }

    @Test
    void seedRowsAreReadOnlyForGuestAndAdmin() {
        int productId = seedProductId();
        int categoryId = seedCategoryId();
        for (String cookie : new String[] {guest(), admin()}) {
            assertEquals(403, put("/api/auth/product/updateProduct/" + productId, cookie,
                product("hacked", "1.00", categoryId)).statusCode());
            assertEquals(403, delete("/api/auth/product/deleteProduct/" + productId, cookie).statusCode());
            assertEquals(403, put("/api/auth/category/updateCategory/" + categoryId, cookie,
                category("hacked")).statusCode());
            assertEquals(403, delete("/api/auth/category/deleteCategory/" + categoryId, cookie).statusCode());
        }
        assertEquals(12, jdbc.queryForObject("select count(*) from product where seed", Integer.class));
        assertEquals(4, jdbc.queryForObject("select count(*) from category where seed", Integer.class));
    }

    @Test
    void guestCannotReadOrManageUsers() {
        String cookie = guest();
        int accounts = count("app_user");
        assertEquals(403, get("/api/auth/user/getAllUsers", cookie).statusCode());
        assertEquals(403, get("/api/auth/user/getUserById/1", cookie).statusCode());
        assertEquals(403, post("/api/auth/user/createUser", cookie, user("intruder1")).statusCode());
        assertEquals(403, put("/api/auth/user/updateUser/1", cookie, user("intruder2")).statusCode());
        assertEquals(403, delete("/api/auth/user/deleteUser/1", cookie).statusCode());
        assertEquals(accounts, count("app_user"));
    }

    @Test
    void adminManagesUsersWithoutExposingPasswords() {
        String cookie = admin();
        HttpResponse<String> created = post("/api/auth/user/createUser", cookie, user("managed1"));
        int id = idOf(created);
        assertFalse(created.body().contains("password"));
        assertEquals(200, put("/api/auth/user/updateUser/" + id, cookie, user("managed2")).statusCode());
        HttpResponse<String> all = get("/api/auth/user/getAllUsers", cookie);
        assertEquals(200, all.statusCode());
        assertFalse(all.body().contains("password"));
        assertEquals(200, delete("/api/auth/user/deleteUser/" + id, cookie).statusCode());
        assertEquals(404, get("/api/auth/user/getUserById/" + id, cookie).statusCode());
    }

    private void assertVisitorLifecycle(String cookie) {
        int categoryId = idOf(post("/api/auth/category/createCategory", cookie, category("Temp")));
        assertEquals(200, put("/api/auth/category/updateCategory/" + categoryId, cookie,
            category("Temp 2")).statusCode());
        int productId = idOf(post("/api/auth/product/createProduct", cookie,
            product("Widget", "19.99", categoryId)));
        assertEquals(200, put("/api/auth/product/updateProduct/" + productId, cookie,
            product("Widget 2", "20.50", categoryId)).statusCode());
        assertEquals(409, delete("/api/auth/category/deleteCategory/" + categoryId, cookie).statusCode());
        assertEquals(200, delete("/api/auth/product/deleteProduct/" + productId, cookie).statusCode());
        assertEquals(200, delete("/api/auth/category/deleteCategory/" + categoryId, cookie).statusCode());
    }
}
