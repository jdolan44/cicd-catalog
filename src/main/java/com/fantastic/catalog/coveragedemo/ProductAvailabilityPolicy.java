package com.fantastic.catalog.coveragedemo;

public class ProductAvailabilityPolicy {
    //determines if an order of the requested quantity can be fulfilled.
    public boolean canFulfill(
            boolean discontinued,
            int stockQuantity,
            int requestedQuantity) {

        if (!discontinued
                && requestedQuantity > 0
                && stockQuantity > requestedQuantity) {
            return true;
        }

        return false;
    }
}
