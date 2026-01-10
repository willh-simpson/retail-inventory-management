package com.retail.inventory.inventory_service.controller.slice;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.inventory_service.api.controller.ProductController;
import com.retail.inventory.inventory_service.api.dto.inventory.request.ProductPriceRequest;
import com.retail.inventory.inventory_service.api.dto.inventory.request.ProductRequest;
import com.retail.inventory.inventory_service.application.exception.ItemNotFoundException;
import com.retail.inventory.inventory_service.application.exception.ItemProcessingException;
import com.retail.inventory.inventory_service.application.exception.ValidationException;
import com.retail.inventory.inventory_service.application.service.ProductService;
import com.retail.inventory.inventory_service.domain.model.inventory.Category;
import com.retail.inventory.inventory_service.domain.model.inventory.Product;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
@AutoConfigureMockMvc(addFilters = false)
public class ProductControllerTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper mapper;

    @MockBean
    private ProductService service;

    private final static String URI = "/api/products";

    private Category category() {
        return new Category(
                1L,
                "cat",
                "test desc"
        );
    }

    @Test
    void addProduct_201() throws Exception {
        ProductRequest req = new ProductRequest(
                null,
                "00589837",
                "pro",
                "test desc",
                9.99,
                1L
        );
        Product pro = new Product(
                1L,
                "00589837",
                "pro",
                "test desc",
                9.99,
                category()
        );

        when(service.addProduct(req))
                .thenReturn(pro);

        mvc.perform(post(URI)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req))
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sku").value("00589837"))
                .andExpect(jsonPath("$.price").value(9.99));
    }

    @Test
    void addProduct_400() throws Exception {
        ProductRequest noSku = new ProductRequest(
                null,
                "",
                "",
                "",
                9.99,
                1L
        );
        ProductRequest invalidPrice = new ProductRequest(
                null,
                "00589837",
                "pro",
                "test desc",
                -1,
                1L
        );

        when(service.addProduct(noSku))
                .thenThrow(
                        new ValidationException(
                                ValidationException.PRODUCT_SKU,
                                ValidationException.EMPTY_STRING
                        )
                );
        when(service.addProduct(invalidPrice))
                .thenThrow(
                        new ValidationException(
                                ValidationException.PRODUCT_PRICE,
                                ValidationException.ZERO_OR_LESS
                        )
                );

        mvc.perform(post(URI)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(noSku))
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("validation_error"))
                .andExpect(jsonPath("$.message").value("Product SKU must not be empty"));

        mvc.perform(post(URI)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(invalidPrice))
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("validation_error"))
                .andExpect(jsonPath("$.message").value("Product price must be greater than 0"));
    }

    @Test
    void updatePrice_200() throws Exception {
        ProductPriceRequest req = new ProductPriceRequest(8.99);
        Product updated = new Product(
                1L,
                "00589837",
                "pro",
                "test desc",
                8.99,
                category()
        );

        when(service.updatePrice(1L, 8.99))
                .thenReturn(updated);

        mvc.perform(put(URI + "/1/price")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(8.99));
    }

    @Test
    void updatePrice_404() throws Exception {
        ProductPriceRequest req = new ProductPriceRequest(.99);

        when(service.updatePrice(-1L, .99))
                .thenThrow(
                        new ItemNotFoundException(
                                ItemNotFoundException.ITEM_PRODUCT,
                                ItemNotFoundException.TYPE_ID,
                                "-1"
                        )
                );

        mvc.perform(put(URI + "/-1/price")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req))
                )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("not_found"))
                .andExpect(jsonPath("$.message").value("product_id:-1"));
    }

    @Test
    void updatePrice_409() throws Exception {
        ProductPriceRequest req = new ProductPriceRequest(9.99);

        when(service.updatePrice(1L, 9.99))
                .thenThrow(
                        new ItemProcessingException(
                                ItemProcessingException.ITEM_PRODUCT,
                                ItemProcessingException.PRICE_SAME,
                                "9.99"
                        )
                );

        mvc.perform(put(URI + "/1/price")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req))
                )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("item_processing_error"))
                .andExpect(jsonPath("$.message").value("Product price is unchanged -> 9.99"));
    }

    @Test
    void getProduct_200() throws Exception {
        Product pro = new Product(
                1L,
                "00589837",
                "pro",
                "test desc",
                9.99,
                category()
        );

        when(service.getProduct("00589837"))
                .thenReturn(pro);

        mvc.perform(get(URI + "/00589837"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sku").value("00589837"));
    }

    @Test
    void getAllProducts_200() throws Exception {
        when(service.getAllProducts())
                .thenReturn(
                        List.of(
                                new Product(
                                        1L,
                                        "00589837",
                                        "pro 1",
                                        "test desc",
                                        9.99,
                                        category()
                                ),
                                new Product(
                                        2L,
                                        "00010001",
                                        "pro 2",
                                        "test desc",
                                        19.99,
                                        category()
                                )
                        )
                );

        mvc.perform(get(URI))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].sku").value("00589837"))
                .andExpect(jsonPath("$[1].sku").value("00010001"));
    }
}
