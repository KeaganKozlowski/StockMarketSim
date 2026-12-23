package com.example.ui;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FormatTest {

    @Test
    void bigAmountsAreShortened() {
        assertEquals("$2.99T", Format.compactMoney(2_990_296_518_000.0));
        assertEquals("$14.41B", Format.compactMoney(14_406_264_474.0));
        assertEquals("$350.20M", Format.compactMoney(350_200_000));
        assertEquals("$12.5K", Format.compactMoney(12_500));
        assertEquals("$412", Format.compactMoney(412));
        assertEquals("1.25M", Format.compactNumber(1_250_000));
    }

    @Test
    void pricesBelowOneDollarShowFourDecimals() {
        assertEquals("$150.25", Format.price(150.25));
        assertEquals("$0.1234", Format.price(0.1234));
        assertEquals("$1.00", Format.price(1));
    }
}