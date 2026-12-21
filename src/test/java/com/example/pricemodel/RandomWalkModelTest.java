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

    @Test
    void priceStaysPositiveOverManyTicks() {
        Stock stock = volatileStock();
        RandomWalkModel model = new RandomWalkModel(new Random(42));
        for (int i = 0; i < 10_000; i++) {
            stock.updatePrice(model.nextPrice(stock));
            assertTrue(stock.getPrice() > 0, "price went non-positive at tick " + i);
        }
    }

    @Test
    void sameSeedGivesSamePrices() {
        Stock a = volatileStock();
        Stock b = volatileStock();
        RandomWalkModel modelA = new RandomWalkModel(new Random(7));
        RandomWalkModel modelB = new RandomWalkModel(new Random(7));
        for (int i = 0; i < 100; i++) {
            a.updatePrice(modelA.nextPrice(a));
            b.updatePrice(modelB.nextPrice(b));
        }
        assertEquals(a.getPrice(), b.getPrice());
    }

    @Test
    void typicalStockDoesNotDriftDownOverLongRuns() {
        // The v1.0 bug: with the old model, the median of these would end near $0.82
        RandomWalkModel model = new RandomWalkModel(new Random(1));
        List<Double> finalPrices = new ArrayList<>();
        for (int s = 0; s < 200; s++) {
            Stock stock = volatileStock();   // fair value $10, 5% daily volatility
            for (int i = 0; i < 2_000; i++) {
                stock.updatePrice(model.nextPrice(stock));
            }
            finalPrices.add(stock.getPrice());
        }
        Collections.sort(finalPrices);
        double median = finalPrices.get(100);
        assertTrue(median > 8 && median < 12.5, "median drifted to " + median);
    }

    @Test
    void crashedStockRecoversTowardsFairValue() {
        StockChange calm = new StockChange(10, 0, 0, 0, 0, 0, 0, 0, 0);   // 0.5% daily volatility
        Stock stock = new Stock("CALM", "Calm", 0, 10, 0, "Test", 0, calm);
        stock.updatePrice(1);   // crash 90%
        RandomWalkModel model = new RandomWalkModel(new Random(42));

        for (int i = 0; i < 1_000; i++) {
            stock.updatePrice(model.nextPrice(stock));
        }

        assertTrue(stock.getPrice() > 8, "expected recovery towards $10, got " + stock.getPrice());
    }
}