package com.brandontorres.inventory.product;

import com.brandontorres.inventory.common.ConflictException;
import com.brandontorres.inventory.common.NotFoundException;
import com.brandontorres.inventory.product.ProductDtos.CreateProductRequest;
import com.brandontorres.inventory.product.ProductDtos.ProductResponse;
import com.brandontorres.inventory.product.ProductDtos.UpdateProductRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ProductService {

    private final ProductRepository products;

    public ProductService(ProductRepository products) {
        this.products = products;
    }

    public ProductResponse create(CreateProductRequest request) {
        String sku = request.sku().trim().toUpperCase();
        if (products.existsBySku(sku)) {
            throw new ConflictException("A product with SKU " + sku + " already exists");
        }
        Product saved = products.save(new Product(sku, request.name().trim(), request.price(), request.stock()));
        return ProductResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public ProductResponse get(Long id) {
        return ProductResponse.from(find(id));
    }

    /** Lists all products, or only those with stock at or below {@code lowStock} when it is given. */
    @Transactional(readOnly = true)
    public Page<ProductResponse> list(Integer lowStock, Pageable pageable) {
        Page<Product> page = lowStock == null
                ? products.findAll(pageable)
                : products.findByStockLessThanEqual(lowStock, pageable);
        return page.map(ProductResponse::from);
    }

    public ProductResponse update(Long id, UpdateProductRequest request) {
        Product product = find(id);
        product.update(request.name().trim(), request.price());
        return ProductResponse.from(product);
    }

    public ProductResponse adjustStock(Long id, int delta) {
        Product product = find(id);
        product.adjustStock(delta);
        return ProductResponse.from(product);
    }

    Product find(Long id) {
        return products.findById(id)
                .orElseThrow(() -> new NotFoundException("Product " + id + " not found"));
    }
}
