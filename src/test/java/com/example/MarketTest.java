package com.example;

import com.example.agents.MarketMaker;
import com.example.agents.NoiseTrader;
import com.example.exchange.OrderBook;
import com.example.pricemodel.RandomWalkModel;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class MarketTest {

    /** A realistic market with seeded randomness, so every run is identical. */
    private static Market simulatedMarket(Stock... stocks) {
        return new Market(List.of(stocks), new RandomWalkModel(new Random(1)),
                new MarketMaker(), List.of(new NoiseTrader()), new Random(2));
    }

    /** A stock with about 2% daily volatility. */
    private static Stock normalStock(String symbol, double price) {
        StockChange history = new StockChange(price, 10, 10, 10, 0, 0, 0, 0, 0);
        return new Stock(symbol, symbol + " Inc", 0, price, 0, "Test", 0, history);
    }

    // ---- From before v1.2 ----

    @Test
    void restoredPricesComeBackAndUnknownSymbolsAreIgnored() {
        Market market = new Market(
                List.of(UserTest.stock("AAPL", 100), UserTest.stock("NVDA", 50)),
                s -> s.getFundamental());

        market.restorePrices(Map.of("AAPL", 120.0, "GONE", 999.0));

        assertEquals(Map.of("AAPL", 120.0, "NVDA", 50.0), market.currentPrices());
    }

    @Test
    void inactiveStocksFollowTheirFundamental() {
        Market market = new Market(
                List.of(UserTest.stock("A", 10), UserTest.stock("B", 20)),
                s -> s.getFundamental() + 1);   // simple model: +1 per day

        market.tick();

        assertEquals(Map.of("A", 11.0, "B", 21.0), market.currentPrices());
    }

    @Test
    void findStockReturnsEmptyForUnknownSymbol() {
        Market market = new Market(List.of(UserTest.stock("AAPL", 100)), s -> s.getFundamental());

        assertTrue(market.findStock("AAPL").isPresent());
        assertTrue(market.findStock("NOPE").isEmpty());
    }

    // ---- Active stocks and the order book ----

    @Test
    void activatingAStockQuotesItStraightAway() {
        Stock aapl = normalStock("AAPL", 150);
        Market market = simulatedMarket(aapl);

        market.setActiveSymbols(Set.of("AAPL"));

        OrderBook book = market.orderBook("AAPL");
        assertTrue(book.bestBid().isPresent());
        assertTrue(book.bestAsk().isPresent());
    }

    @Test
    void unknownSymbolsAreNotMadeActive() {
        Market market = simulatedMarket(normalStock("AAPL", 150));

        market.setActiveSymbols(Set.of("AAPL", "NOPE"));

        assertEquals(Set.of("AAPL"), market.getActiveSymbols());
    }

    @Test
    void activeStockPriceComesFromTradesAndStaysNearTheFundamental() {
        Stock aapl = normalStock("AAPL", 150);
        Market market = simulatedMarket(aapl);
        market.setActiveSymbols(Set.of("AAPL"));
        boolean priceDifferedFromFundamental = false;
        long totalVolume = 0;

        for (int day = 0; day < 300; day++) {
            market.tick();
            double gap = Math.abs(aapl.getPrice() / aapl.getFundamental() - 1);
            assertTrue(gap < 0.05, "price drifted " + gap * 100 + "% from the fundamental on day " + day);
            if (aapl.getPrice() != aapl.getFundamental()) {
                priceDifferedFromFundamental = true;
            }
            totalVolume += aapl.getLastDayVolume();
        }

        assertTrue(priceDifferedFromFundamental, "price should come from trades, not be copied from the fundamental");
        assertTrue(totalVolume > 0, "agents should have traded");
    }

    @Test
    void activeBookIsNeverCrossedAfterADay() {
        Stock aapl = normalStock("AAPL", 150);
        Market market = simulatedMarket(aapl);
        market.setActiveSymbols(Set.of("AAPL"));
        OrderBook book = market.orderBook("AAPL");

        for (int day = 0; day < 300; day++) {
            market.tick();
            assertTrue(book.bestBid().isPresent() && book.bestAsk().isPresent(), "book should be two-sided on day " + day);
            assertTrue(book.bestBid().getAsLong() < book.bestAsk().getAsLong(), "crossed book on day " + day);
        }
    }

    @Test
    void agentOrdersDoNotPileUpOverTime() {
        Stock aapl = normalStock("AAPL", 150);
        Market market = simulatedMarket(aapl);
        market.setActiveSymbols(Set.of("AAPL"));

        for (int day = 0; day < 1_000; day++) {
            market.tick();
        }

        // 5 bid + 5 ask market-maker levels, plus a few trader orders: day orders expire daily
        assertTrue(market.orderBook("AAPL").restingOrders() < 20);
    }

    // ---- Time and sales ----

    @Test
    void tradesAppearOnTheTapeNewestFirstAndOnlyTheLast50AreKept() {
        Stock aapl = normalStock("AAPL", 150);
        Market market = simulatedMarket(aapl);
        market.setActiveSymbols(Set.of("AAPL"));

        for (int day = 0; day < 200; day++) {
            market.tick();
        }

        List<TradePrint> tape = market.recentTrades("AAPL");
        assertEquals(50, tape.size());
        assertEquals(aapl.getPrice(), tape.get(0).price(), 1e-9);   // newest first: the last trade is the last price
        assertTrue(tape.get(0).day() >= tape.get(49).day());
        assertEquals(200, market.getDay());
    }

    @Test
    void stocksThatNeverTradedHaveAnEmptyTape() {
        Market market = simulatedMarket(normalStock("AAPL", 150));

        assertTrue(market.recentTrades("AAPL").isEmpty());
    }
}