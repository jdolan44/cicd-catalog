package com.fantastic.catalog.coveragedemo;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ProductAvailabilityPolicyTest {
    private ProductAvailabilityPolicy p;
    @BeforeEach void setup(){
        p = new ProductAvailabilityPolicy();
    }
    @Test void discontinuedNotAvailable(){
        boolean result = p.canFulfill(true, 500, 50);
        assertFalse(result);
    }

    @Test void isAvailableWhenConditionsMet(){
        boolean result = p.canFulfill(false, 500, 50);
        assertTrue(result);
    }

    @Test void rejectWhenRequestedExceedsStock(){
        boolean result = p.canFulfill(false, 50, 100);
        assertFalse(result);
    }

    @Test void rejectWhenRequestedEqualsStock(){
        boolean result = p.canFulfill(false, 50, 50);
        assertFalse(result);
    }

    @Test void acceptWhenRequestedIsLessThanStock(){
        boolean result = p.canFulfill(false, 50, 49);
        assertTrue(result);
    }

    @Test void rejectNegativeQuantity(){
        boolean result = p.canFulfill(false, 50, -1);
        assertFalse(result);
    }

    @Test void rejectZeroQuantity(){
        boolean result = p.canFulfill(false, 50, 0);
        assertFalse(result);
    }

    @Test void acceptPositiveQuantity() {
        boolean result = p.canFulfill(false, 50, 1);
        assertTrue(result);
    }

}
