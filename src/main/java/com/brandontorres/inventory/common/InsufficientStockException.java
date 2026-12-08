package com.brandontorres.inventory.common;

public class InsufficientStockException extends RuntimeException {

    public InsufficientStockException(String sku, int available, int requested) {
        super("Insufficient stock for SKU " + sku + ": available " + available + ", requested " + requested);
    }
}
