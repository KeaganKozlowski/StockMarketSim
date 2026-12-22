package com.example.exchange;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PricesTest {

    @Test
    void pricesAtOrAboveOneDollarUseWholeCents() {
        assertEquals(Prices.fromDollars(101.23), Prices.floorToTick(101.2399));
        assertEquals(Prices.fromDollars(101.24), Prices.ceilToTick(101.2301));
    }

    @Test
    void pricesBelowOneDollarUseHundredthsOfACent() {
        assertEquals(Prices.fromDollars(0.1234), Prices.floorToTick(0.12349));
        assertEquals(Prices.fromDollars(0.1235), Prices.ceilToTick(0.12341));
    }

    @Test
    void pricesAlreadyOnATickDoNotMove() {
        assertEquals(Prices.fromDollars(101.50), Prices.floorToTick(101.50));
        assertEquals(Prices.fromDollars(101.50), Prices.ceilToTick(101.50));
        assertEquals(Prices.fromDollars(0.07), Prices.ceilToTick(0.07));     // 0.07 * 10_000 is 700.0000000000001
        assertEquals(Prices.fromDollars(0.0012), Prices.floorToTick(0.0012)); // 0.0012 * 10_000 is 11.999999999999998
    }
}