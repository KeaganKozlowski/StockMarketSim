package com.example.pricemodel;

import com.example.Stock;
import com.example.StockChange;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import static org.junit.jupiter.api.Assertions.*;

class RandomWalkModelTest {

    private static Stock volatileStock() {
        // 1W/1M/3M returns of ±50% push volatility to the 5% cap
        StockChange history = new StockChange(10, 50, 50, 50, 0, 0, 0, 0, 0);
        return new Stock("TEST", "Test", 0, 10, 0, "Test", 0, history);
    }

    /** Move a stock's fundamental on by one simulated day. */
    private static void step(Stock stock, RandomWalkModel model) {
        stock.updateFundamental(model.nextFundamental(stock));
    }

    @Test
    void fundamentalStaysPositiveOverManyDays() {
        Stock stock = volatileStock();
        RandomWalkModel model = new RandomWalkModel(new Random(42));
        for (int i = 0; i < 10_000; i++) {
            step(stock, model);
            assertTrue(stock.getFundamental() > 0, "fundamental went non-positive on day " + i);
        }
    }

    @Test
    void sameSeedGivesSameFundamentals() {
        Stock a = volatileStock();
        Stock b = volatileStock();
        RandomWalkModel modelA = new RandomWalkModel(new Random(7));
        RandomWalkModel modelB = new RandomWalkModel(new Random(7));
        for (int i = 0; i < 100; i++) {
            step(a, modelA);
            step(b, modelB);
        }
        assertEquals(a.getFundamental(), b.getFundamental());
    }

    @Test
    void typicalStockDoesNotDriftDownOverLongRuns() {
        // The v1.0 bug: with the old model, the median of these would end near $0.82
        RandomWalkModel model = new RandomWalkModel(new Random(1));
        List<Double> finalValues = new ArrayList<>();
        for (int s = 0; s < 200; s++) {
            Stock stock = volatileStock();   // anchor $10, 5% daily volatility
            for (int i = 0; i < 2_000; i++) {
                step(stock, model);
            }
            finalValues.add(stock.getFundamental());
        }
        Collections.sort(finalValues);
        double median = finalValues.get(100);
        assertTrue(median > 8 && median < 12.5, "median drifted to " + median);
    }

    @Test
    void crashedStockRecoversTowardsItsAnchor() {
        StockChange calm = new StockChange(10, 0, 0, 0, 0, 0, 0, 0, 0);   // 0.5% daily volatility
        Stock stock = new Stock("CALM", "Calm", 0, 10, 0, "Test", 0, calm);
        stock.updateFundamental(1);   // crash 90%
        RandomWalkModel model = new RandomWalkModel(new Random(42));

        for (int i = 0; i < 1_000; i++) {
            step(stock, model);
        }

        assertTrue(stock.getFundamental() > 8, "expected recovery towards $10, got " + stock.getFundamental());
    }

    @Test
    void modelMovesTheFundamentalNotThePrice() {
        Stock stock = volatileStock();
        RandomWalkModel model = new RandomWalkModel(new Random(3));

        step(stock, model);

        assertTrue(stock.getFundamental() != 10, "the fundamental should have moved");
        assertEquals(10, stock.getPrice());   // only trades (or the fast path) change the price
    }
}