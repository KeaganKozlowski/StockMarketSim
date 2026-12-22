package com.example.exchange;

import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ExchangeTest {

    private static long p(double dollars) {
        return Prices.fromDollars(dollars);
    }

    @Test
    void dayOrdersExpireButGtcOrdersStay() {
        Exchange exchange = new Exchange();
        exchange.submitLimit("AAPL", "agent", Side.SELL, p(101), 100, TimeInForce.DAY);
        OrderResult yours = exchange.submitLimit("AAPL", "you", Side.BUY, p(99), 100, TimeInForce.GTC);

        exchange.expireDayOrders();

        OrderBook book = exchange.book("AAPL");
        assertTrue(book.bestAsk().isEmpty());
        assertTrue(book.contains(yours.order().id()));
    }

    @Test
    void listenersHearEveryTrade() {
        Exchange exchange = new Exchange();
        List<Trade> heard = new ArrayList<>();
        exchange.addTradeListener(heard::add);
        exchange.submitLimit("AAPL", "bob", Side.SELL, p(100), 50, TimeInForce.GTC);
        exchange.submitLimit("AAPL", "dan", Side.SELL, p(100), 50, TimeInForce.GTC);

        exchange.submitMarket("AAPL", "you", Side.BUY, 80);

        assertEquals(2, heard.size());
        assertEquals("you", heard.get(0).buyer());
        assertEquals("bob", heard.get(0).seller());
        assertEquals(Side.BUY, heard.get(0).aggressor());
    }

    @Test
    void eachStockHasItsOwnBook() {
        Exchange exchange = new Exchange();
        exchange.submitLimit("AAPL", "bob", Side.SELL, p(100), 50, TimeInForce.GTC);

        OrderResult result = exchange.submitMarket("MSFT", "you", Side.BUY, 50);

        assertTrue(result.trades().isEmpty());
    }
}