package com.example.exchange;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class MatchingEngineTest {
    private static final String SYMBOL = "AAPL";
    private Exchange exchange;
    private OrderBook book;

    @BeforeEach
    void setUp() {
        exchange = new Exchange();
        book = exchange.book(SYMBOL);
    }

    private static long p(double dollars) {
        return Prices.fromDollars(dollars);
    }

    private OrderResult buy(String owner, double price, int quantity) {
        return exchange.submitLimit(SYMBOL, owner, Side.BUY, p(price), quantity, TimeInForce.GTC);
    }

    private OrderResult sell(String owner, double price, int quantity) {
        return exchange.submitLimit(SYMBOL, owner, Side.SELL, p(price), quantity, TimeInForce.GTC);
    }

    // ---- Basics ----

    @Test
    void limitOrderThatDoesNotCrossRests() {
        sell("seller", 100.00, 100);

        OrderResult you = buy("you", 99.00, 100);

        assertTrue(you.trades().isEmpty());
        assertTrue(you.resting());
        assertEquals(p(99.00), book.bestBid().getAsLong());
        assertEquals(p(100.00), book.bestAsk().getAsLong());
    }

    @Test
    void tradeHappensAtTheRestingOrdersPrice() {
        sell("seller", 100.00, 100);

        OrderResult you = buy("you", 101.00, 100);

        assertEquals(1, you.trades().size());
        assertEquals(p(100.00), you.trades().get(0).price());   // price improvement for the buyer
        assertFalse(you.resting());
    }

    // ---- Price-time priority ----

    @Test
    void samePriceFillsInArrivalOrder() {   // quiz question 1
        OrderResult bob = sell("bob", 101.00, 100);
        OrderResult dan = sell("dan", 101.00, 50);
        sell("carol", 101.50, 200);

        OrderResult you = buy("you", 101.00, 120);

        List<Trade> trades = you.trades();
        assertEquals(2, trades.size());
        assertEquals("bob", trades.get(0).seller());
        assertEquals(100, trades.get(0).quantity());
        assertEquals("dan", trades.get(1).seller());
        assertEquals(20, trades.get(1).quantity());
        assertTrue(bob.order().isFilled());
        assertEquals(30, dan.order().remaining());
        assertFalse(you.resting());
        assertEquals(p(101.00), book.bestAsk().getAsLong());   // Dan's 30 are still there
    }

    @Test
    void equalBidsFillInArrivalOrder() {
        buy("you", 150, 100);
        buy("buyer_2", 150, 100);   // same price, arrived after you

        Trade trade = sell("seller", 150, 100).trades().get(0);

        assertEquals("you", trade.buyer());
    }

    // ---- Walking the book ----

    @Test
    void largeOrderWalksTheBook() {   // the worked example
        sell("bob", 101.00, 100);
        sell("dan", 101.00, 50);
        OrderResult carol = sell("carol", 101.50, 200);

        OrderResult you = buy("you", 101.50, 250);

        assertEquals(List.of(p(101.00), p(101.00), p(101.50)),
                you.trades().stream().map(Trade::price).toList());
        assertEquals(250, you.filledQuantity());
        assertEquals(p(101.20), you.averagePrice(), 1e-6);
        assertEquals(100, carol.order().remaining());
        assertEquals(p(101.50), book.bestAsk().getAsLong());
    }

    @Test
    void limitLeftoverRestsAtItsPrice() {
        sell("bob", 101.00, 100);
        sell("dan", 101.00, 50);
        sell("carol", 101.50, 200);

        OrderResult you = buy("you", 101.00, 250);

        assertEquals(150, you.filledQuantity());
        assertTrue(you.resting());
        assertEquals(100, you.order().remaining());
        assertEquals(p(101.00), book.bestBid().getAsLong());
        assertEquals(p(101.50), book.bestAsk().getAsLong());
    }

    // ---- Market orders ----

    @Test
    void marketOrderLeftoverIsCancelled() {   // quiz question 4
        buy("erin", 100.50, 300);
        buy("frank", 100.00, 100);

        OrderResult you = exchange.submitMarket(SYMBOL, "you", Side.SELL, 500);

        assertEquals(400, you.filledQuantity());
        assertEquals(100, you.cancelledQuantity());
        assertFalse(you.resting());
        assertTrue(book.bestBid().isEmpty());   // every bid was used up
        assertEquals(p(100.375), you.averagePrice(), 1e-6);
    }

    @Test
    void marketOrderOnAnEmptyBookFillsNothing() {
        OrderResult you = exchange.submitMarket(SYMBOL, "you", Side.BUY, 10);

        assertTrue(you.trades().isEmpty());
        assertEquals(10, you.cancelledQuantity());
        assertEquals(0, book.restingOrders());
    }

    // ---- Your example: same orders, different arrival order, different prices ----

    @Test
    void yourExampleWithSellersFirst() {
        sell("seller_1", 150, 100);
        sell("seller_2", 148, 100);
        sell("seller_3", 149, 100);
        sell("seller_4", 155, 100);

        assertEquals(p(148), buy("you", 150, 100).trades().get(0).price());
        assertEquals(p(149), buy("buyer_1", 151, 100).trades().get(0).price());
        assertEquals(p(150), buy("buyer_2", 150, 100).trades().get(0).price());
        assertTrue(buy("buyer_3", 152, 100).resting());

        assertEquals(p(152), book.bestBid().getAsLong());
        assertEquals(p(155), book.bestAsk().getAsLong());
    }

    @Test
    void yourExampleWithBuyersFirst() {
        buy("you", 150, 100);
        buy("buyer_1", 151, 100);
        buy("buyer_2", 150, 100);
        buy("buyer_3", 152, 100);

        Trade trade = sell("seller_1", 150, 100).trades().get(0);

        assertEquals("buyer_3", trade.buyer());   // best price wins, not first arrival
        assertEquals(p(152), trade.price());      // at the resting bid's price
    }

    // ---- Cancels, depth and validation ----

    @Test
    void cancelledOrderIsRemovedAndNeverTrades() {
        OrderResult order = sell("seller", 100, 100);

        assertTrue(exchange.cancel(SYMBOL, order.order().id()));

        assertTrue(book.bestAsk().isEmpty());   // its price level went too
        assertTrue(buy("you", 100, 100).trades().isEmpty());
        assertFalse(exchange.cancel(SYMBOL, order.order().id()));   // can't cancel twice
    }

    @Test
    void depthAddsUpEachPriceLevel() {
        sell("a", 101.00, 100);
        sell("b", 101.00, 50);
        sell("c", 101.50, 200);

        assertEquals(List.of(
                        new OrderBook.Level(p(101.00), 150, 2),
                        new OrderBook.Level(p(101.50), 200, 1)),
                book.depth(Side.SELL, 5));
    }

    @Test
    void selfTradeIsPreventedAndNothingRestsCrossed() {
        sell("you", 100, 10);

        OrderResult you = buy("you", 101, 10);

        assertTrue(you.trades().isEmpty());
        assertTrue(you.order().wasSelfTradePrevented());
        assertFalse(you.resting());
        assertEquals(10, you.cancelledQuantity());
        assertTrue(book.bestBid().isEmpty());
        assertEquals(p(100), book.bestAsk().getAsLong());   // your ask is untouched
    }

    @Test
    void selfTradePreventionStillFillsOtherPeopleFirst() {
        sell("bob", 100, 10);
        sell("you", 100.50, 10);

        OrderResult you = buy("you", 101, 15);

        assertEquals(10, you.filledQuantity());   // bob's 10, then stops at your own order
        assertTrue(you.order().wasSelfTradePrevented());
        assertEquals(5, you.cancelledQuantity());
    }

    @Test
    void marketOrderEstimateMatchesWhatActuallyHappens() {
        sell("bob", 100, 10);
        sell("dan", 101, 10);
        OrderBook.FillEstimate estimate = book.estimateMarketOrder(Side.BUY, 15, "you");

        OrderResult you = exchange.submitMarket(SYMBOL, "you", Side.BUY, 15);

        assertEquals(you.filledQuantity(), estimate.quantity());
        assertEquals(you.trades().stream().mapToLong(t -> t.price() * t.quantity()).sum(), estimate.cost());
    }

    @Test
    void invalidOrdersAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> buy("you", 100, 0));
        assertThrows(IllegalArgumentException.class, () -> buy("you", 0, 10));
    }
}