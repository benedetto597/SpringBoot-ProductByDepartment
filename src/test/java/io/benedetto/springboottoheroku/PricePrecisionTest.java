package io.benedetto.springboottoheroku;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PricePrecisionTest extends ApiTestSupport {

    @Test
    void pricesAreStoredAsExactDecimalsWithTwoPlaces() {
        String cookie = guest();
        int categoryId = seedCategoryId();
        assertEquals(400, post("/api/auth/product/createProduct", cookie,
            product("Too precise", "1.005", categoryId)).statusCode());

        int id = idOf(post("/api/auth/product/createProduct", cookie,
            product("Cents", "0.10", categoryId)));
        assertEquals(new BigDecimal("0.10"),
            jdbc.queryForObject("select price from product where id = ?", BigDecimal.class, id));
        delete("/api/auth/product/deleteProduct/" + id, cookie);
    }
}
