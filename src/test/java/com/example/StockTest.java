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
    void restoringAPriceResetsTheChartAndTheFundamental() {
        Stock stock = UserTest.stock("AAPL", 100);

        stock.restorePrice(180);

        assertEquals(180, stock.getPrice(), DELTA);
        assertEquals(180, stock.getFundamental(), DELTA);
        assertEquals(List.of(180.0), stock.getPriceHistory());
    }

    @Test
    void copyStartsAtTheAnchorPriceEvenIfOriginalHasMoved() {
        Stock original = UserTest.stock("AAPL", 100);
        original.updatePrice(150);
        original.updateFundamental(150);

        Stock copy = original.copy();

        assertEquals(100, copy.getPrice(), DELTA);
        assertEquals(100, copy.getAnchorPrice(), DELTA);
        assertEquals(100, copy.getFundamental(), DELTA);
    }

    @Test
    void tradesMoveThePriceButTheChartOnlyUpdatesAtEndOfDay() {
        Stock stock = UserTest.stock("AAPL", 100);

        stock.recordTrade(101, 30);
        stock.recordTrade(102, 20);

        assertEquals(102, stock.getPrice(), DELTA);                // last trade wins
        assertEquals(List.of(100.0), stock.getPriceHistory());     // still just the opening point

        stock.endDay();

        assertEquals(List.of(100.0, 102.0), stock.getPriceHistory());
        assertEquals(50, stock.getLastDayVolume());
    }

    // ---- Stats ----

    @Test
    void marketCapMovesWithThePrice() {
        StockChange noHistory = new StockChange(100, 0, 0, 0, 0, 0, 0, 0, 0);
        Stock stock = new Stock("TEST", "Test", 1_000_000, 100, 0, "Test", 0, noHistory);   // 10,000 shares

        stock.recordTrade(150, 1);

        assertEquals(1_500_000, stock.getMarketCap(), DELTA);
    }

    @Test
    void peRatioMovesWithThePriceAndCarriesOverToCopies() {
        Stock stock = UserTest.stock("AAPL", 100);
        stock.setPeRatio(20);   // earnings of $5 a share

        stock.recordTrade(120, 1);
        assertEquals(24, stock.getPeRatio(), DELTA);

        Stock copy = stock.copy();
        assertEquals(20, copy.getPeRatio(), DELTA);   // a fresh copy is back at $100
    }

    @Test
    void companiesWithoutEarningsHaveNoPeRatio() {
        Stock stock = UserTest.stock("LOSS", 10);
        stock.setPeRatio(0);   // what the CSV loader passes for a blank P/E

        assertTrue(Double.isNaN(stock.getPeRatio()));
    }

    @Test
    void rangeCoversTheLastDaysAndToday() {
        Stock stock = UserTest.stock("AAPL", 100);
        stock.updatePrice(80);
        stock.updatePrice(130);
        stock.updatePrice(110);
        stock.recordTrade(115, 1);   // today's price so far

        assertEquals(new Stock.PriceRange(80, 130), stock.rangeOverLast(252));
        assertEquals(new Stock.PriceRange(110, 130), stock.rangeOverLast(2));   // just the last 2 closes, plus today
    }
}