package com.example;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class StockTest {
    private static final double DELTA = 1e-9;

    @Test
    void changePercentStartsAtDailyChangeAndTracksNewPrices() {
        StockChange noHistory = new StockChange(110, 0, 0, 0, 0, 0, 0, 0, 0);
        Stock stock = new Stock("TEST", "Test", 0, 110, 10, "Test", 0, noHistory);

        assertEquals(10, stock.getChangePercent(), DELTA);   // opened at 100, now 110
        stock.updatePrice(120);
        assertEquals(20, stock.getChangePercent(), DELTA);   // opened at 100, now 120
    }

    @Test
    void copiesAreIndependent() {
        Stock original = UserTest.stock("AAPL", 100);
        Stock copy = original.copy();

        copy.updatePrice(150);

        assertEquals(100, original.getPrice(), DELTA);
        assertEquals(150, copy.getPrice(), DELTA);
    }

    @Test
    void restoringAPriceResetsTheChartInsteadOfJumping() {
        Stock stock = UserTest.stock("AAPL", 100);

        stock.restorePrice(180);

        assertEquals(180, stock.getPrice(), DELTA);
        assertEquals(List.of(180.0), stock.getPriceHistory());
    }

    @Test
    void copyStartsAtFairValueEvenIfOriginalHasMoved() {
        Stock original = UserTest.stock("AAPL", 100);
        original.updatePrice(150);

        Stock copy = original.copy();

        assertEquals(100, copy.getPrice(), DELTA);
        assertEquals(100, copy.getFairValue(), DELTA);
    }
}