package com.brandontorres.inventory.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class OrderDtos {

    private OrderDtos() {
    }

    public record PlaceOrderRequest(@NotEmpty List<@Valid ItemRequest> items) {
    }

    public record ItemRequest(@NotNull Long productId, @Min(1) int quantity) {
    }

    public record ItemResponse(Long productId, String sku, int quantity, BigDecimal unitPrice) {
    }

    public record OrderResponse(Long id, OrderStatus status, Instant createdAt, Instant cancelledAt,
                                List<ItemResponse> items, BigDecimal total) {

        static OrderResponse from(Order order) {
            List<ItemResponse> items = order.getItems().stream()
                    .map(i -> new ItemResponse(i.getProduct().getId(), i.getProduct().getSku(),
                            i.getQuantity(), i.getUnitPrice()))
                    .toList();
            return new OrderResponse(order.getId(), order.getStatus(), order.getCreatedAt(),
                    order.getCancelledAt(), items, order.total());
        }
    }
}
