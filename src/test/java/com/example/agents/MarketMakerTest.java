package com.example.agents;

import com.example.Stock;
import com.example.StockChange;
import com.example.exchange.Exchange;
import com.example.exchange.OrderBook;
import com.example.exchange.Prices;
import com.example.exchange.Side;
import org.junit.jupiter.api.Test;
import java.util.Random;
import static org.junit.jupiter.api.Assertions.*;

class MarketMakerTest {

    private static Stock stock(double price) {
        StockChange history = new StockChange(price, 10, 10, 10, 0, 0, 0, 0, 0);   // about 2% daily volatility
        return new Stock("TEST", "Test", 0, price, 0, "Test", 0, history);
    }

    @Test
    void postsFiveLevelsEachSideAroundTheFundamental() {
        Exchange exchange = new Exchange();
        new MarketMaker().act(stock(150), exchange, new Random(1));

        OrderBook book = exchange.book("TEST");
        assertEquals(MarketMaker.LEVELS, book.depth(Side.BUY, 10).size());
        assertEquals(MarketMaker.LEVELS, book.depth(Side.SELL, 10).size());
        double bid = Prices.toDollars(book.bestBid().getAsLong());
        double ask = Prices.toDollars(book.bestAsk().getAsLong());
        assertTrue(bid < ask);
        assertTrue(Math.abs(bid / 150 - 1) < 0.03 && Math.abs(ask / 150 - 1) < 0.03,
                "quotes should be close to $150, got " + bid + " / " + ask);
    }

    @Test
    void neverTradesWithItselfEvenOnAPennyStock() {
        Exchange exchange = new Exchange();
        int[] trades = {0};
        exchange.addTradeListener(trade -> trades[0]++);

        new MarketMaker().act(stock(0.01), exchange, new Random(1));

        assertEquals(0, trades[0]);
        OrderBook book = exchange.book("TEST");
        assertTrue(book.bestBid().getAsLong() < book.bestAsk().getAsLong());
    }
}