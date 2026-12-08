package com.brandontorres.inventory;

import com.fasterxml.jackson.databind.JsonNode;
import com.brandontorres.inventory.product.ProductRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.util.UUID;

import static org.mockito.Mockito.doReturn;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** End-to-end tests through HTTP, against an in-memory H2 database migrated by Flyway. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    @MockitoSpyBean
    ProductRepository products;

    @Test
    void createsAndReadsAProduct() throws Exception {
        long id = createProduct("Keyboard", "49.90", 10);

        mvc.perform(get("/api/products/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Keyboard"))
                .andExpect(jsonPath("$.stock").value(10));
    }

    @Test
    void rejectsDuplicateSku() throws Exception {
        String body = """
                {"sku": "DUP-1", "name": "A", "price": 1.00, "stock": 1}
                """;
        postJson("/api/products", body).andExpect(status().isCreated());
        postJson("/api/products", body.replace("DUP-1", "dup-1"))
                .andExpect(status().isConflict());
    }

    @Test
    void duplicateSkuRaceReturns409NotServerError() throws Exception {
        String body = """
                {"sku": "RACE-1", "name": "A", "price": 1.00, "stock": 1}
                """;
        postJson("/api/products", body).andExpect(status().isCreated());

        // Simulate a concurrent request that checked before the first insert committed:
        // the service check passes, and only the database UNIQUE constraint stops it.
        doReturn(false).when(products).existsBySku("RACE-1");

        postJson("/api/products", body)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("duplicate SKU")));
    }

    @Test
    void rejectsInvalidProduct() throws Exception {
        postJson("/api/products", """
                {"sku": "", "name": "A", "price": -1, "stock": -5}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.sku").exists())
                .andExpect(jsonPath("$.errors.price").exists())
                .andExpect(jsonPath("$.errors.stock").exists());
    }

    @Test
    void placingAnOrderReservesStockAndCancellingReturnsIt() throws Exception {
        long mouse = createProduct("Mouse", "20.00", 5);
        long cable = createProduct("Cable", "3.50", 10);

        JsonNode order = read(postJson("/api/orders", """
                {"items": [
                  {"productId": %d, "quantity": 2},
                  {"productId": %d, "quantity": 4},
                  {"productId": %d, "quantity": 1}
                ]}
                """.formatted(mouse, cable, mouse))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PLACED"))
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.total").value(74.00)));

        stockShouldBe(mouse, 2);
        stockShouldBe(cable, 6);

        long orderId = order.get("id").asLong();
        mvc.perform(post("/api/orders/{id}/cancel", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        stockShouldBe(mouse, 5);
        stockShouldBe(cable, 10);

        mvc.perform(post("/api/orders/{id}/cancel", orderId))
                .andExpect(status().isConflict());
    }

    @Test
    void orderWithoutEnoughStockReservesNothing() throws Exception {
        long plenty = createProduct("Pen", "1.00", 100);
        long scarce = createProduct("Monitor", "180.00", 1);

        postJson("/api/orders", """
                {"items": [
                  {"productId": %d, "quantity": 10},
                  {"productId": %d, "quantity": 2}
                ]}
                """.formatted(plenty, scarce))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("Insufficient stock")));

        stockShouldBe(plenty, 100);
        stockShouldBe(scarce, 1);
    }

    @Test
    void unknownProductReturns404() throws Exception {
        mvc.perform(get("/api/products/{id}", 999_999))
                .andExpect(status().isNotFound());
    }

    @Test
    void stockAdjustmentCannotGoNegative() throws Exception {
        long id = createProduct("Chair", "60.00", 2);

        postJson("/api/products/" + id + "/stock-adjustments", "{\"delta\": 5}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(7));
        postJson("/api/products/" + id + "/stock-adjustments", "{\"delta\": -8}")
                .andExpect(status().isConflict());
    }

    private long createProduct(String name, String price, int stock) throws Exception {
        String sku = "SKU-" + UUID.randomUUID().toString().substring(0, 8);
        String body = """
                {"sku": "%s", "name": "%s", "price": %s, "stock": %d}
                """.formatted(sku, name, price, stock);
        return read(postJson("/api/products", body).andExpect(status().isCreated())).get("id").asLong();
    }

    private void stockShouldBe(long productId, int expected) throws Exception {
        mvc.perform(get("/api/products/{id}", productId))
                .andExpect(jsonPath("$.stock").value(expected));
    }

    private ResultActions postJson(String url, String body) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private JsonNode read(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsString());
    }
}
