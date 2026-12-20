package com.example.pricemodel;

import com.example.Stock;
import com.example.StockChange;
import org.junit.jupiter.api.Test;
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
}