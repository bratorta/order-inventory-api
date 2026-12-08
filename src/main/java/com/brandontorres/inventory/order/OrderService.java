package com.brandontorres.inventory.order;

import com.brandontorres.inventory.common.NotFoundException;
import com.brandontorres.inventory.order.OrderDtos.ItemRequest;
import com.brandontorres.inventory.order.OrderDtos.OrderResponse;
import com.brandontorres.inventory.order.OrderDtos.PlaceOrderRequest;
import com.brandontorres.inventory.product.Product;
import com.brandontorres.inventory.product.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
@Transactional
public class OrderService {

    private final OrderRepository orders;
    private final ProductRepository products;

    public OrderService(OrderRepository orders, ProductRepository products) {
        this.orders = orders;
        this.products = products;
    }

    /**
     * Places an order in a single transaction: if any line lacks stock, nothing is reserved.
     * Repeated product ids in the request are merged into one line.
     */
    public OrderResponse place(PlaceOrderRequest request) {
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        for (ItemRequest item : request.items()) {
            quantities.merge(item.productId(), item.quantity(), Integer::sum);
        }

        Order order = new Order();
        quantities.forEach((productId, quantity) -> {
            Product product = products.findById(productId)
                    .orElseThrow(() -> new NotFoundException("Product " + productId + " not found"));
            order.addItem(product, quantity);
        });
        return OrderResponse.from(orders.save(order));
    }

    @Transactional(readOnly = true)
    public OrderResponse get(Long id) {
        return OrderResponse.from(find(id));
    }

    public OrderResponse cancel(Long id) {
        Order order = find(id);
        order.cancel();
        return OrderResponse.from(order);
    }

    private Order find(Long id) {
        return orders.findById(id).orElseThrow(() -> new NotFoundException("Order " + id + " not found"));
    }
}
