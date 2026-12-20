package com.example;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class MarketTest {

    @Test
    void restoredPricesComeBackAndUnknownSymbolsAreIgnored() {
        Market market = new Market(
                List.of(UserTest.stock("AAPL", 100), UserTest.stock("NVDA", 50)),
                s -> s.getPrice());

        market.restorePrices(Map.of("AAPL", 120.0, "GONE", 999.0));

        assertEquals(Map.of("AAPL", 120.0, "NVDA", 50.0), market.currentPrices());
    }

    @Test
    void tickMovesEveryStock() {
        Market market = new Market(
                List.of(UserTest.stock("A", 10), UserTest.stock("B", 20)),
                s -> s.getPrice() + 1);   // simple model: +1 per tick

        market.tick();

        assertEquals(Map.of("A", 11.0, "B", 21.0), market.currentPrices());
    }

    @Test
    void findStockReturnsEmptyForUnknownSymbol() {
        Market market = new Market(List.of(UserTest.stock("AAPL", 100)), s -> s.getPrice());

        assertTrue(market.findStock("AAPL").isPresent());
        assertTrue(market.findStock("NOPE").isEmpty());
    }
}