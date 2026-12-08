package com.brandontorres.inventory.product;

import com.brandontorres.inventory.common.InsufficientStockException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProductTest {

    private final Product product = new Product("SKU-1", "Mouse", new BigDecimal("25.00"), 5);

    @Test
    void addsAndRemovesStock() {
        product.adjustStock(3);
        product.adjustStock(-8);

        assertThat(product.getStock()).isZero();
    }

    @Test
    void neverGoesBelowZero() {
        assertThatThrownBy(() -> product.adjustStock(-6))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessageContaining("SKU-1");

        assertThat(product.getStock()).isEqualTo(5);
    }
}
