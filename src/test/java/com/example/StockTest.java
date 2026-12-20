package com.example;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StockTest {

    @Test
    void changePercentStartsAtDailyChangeAndTracksNewPrices() {
        StockChange noHistory = new StockChange(110, 0, 0, 0, 0, 0, 0, 0, 0);
        Stock stock = new Stock("TEST", "Test", 0, 110, 10, "Test", 0, noHistory);

        assertEquals(10, stock.getChangePercent(), 1e-9);   // opened at 100, now 110
        stock.updatePrice(120);
        assertEquals(20, stock.getChangePercent(), 1e-9);   // opened at 100, now 120
    }
}