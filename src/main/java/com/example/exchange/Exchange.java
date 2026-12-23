package com.example.exchange;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Every stock's order book, plus order ids, expiring day orders and telling
 * listeners about trades. It never needs to know who the user is: anyone who
 * cares about fills (like the user's account in Part 3) registers a listener.
 */
public class Exchange {
    private final Map<String, OrderBook> books = new HashMap<>();
    private final List<Consumer<Trade>> tradeListeners = new ArrayList<>();
    private long nextOrderId = 1;

    /** The book for a symbol, created empty the first time it's asked for. */
    public OrderBook book(String symbol) {
        return books.computeIfAbsent(symbol, OrderBook::new);
    }

    public OrderResult submitLimit(String symbol, String owner, Side side,
                                   long price, int quantity, TimeInForce timeInForce) {
        return submit(symbol, Order.limit(nextOrderId++, owner, side, price, quantity, timeInForce));
    }

    public OrderResult submitMarket(String symbol, String owner, Side side, int quantity) {
        return submit(symbol, Order.market(nextOrderId++, owner, side, quantity));
    }

    private OrderResult submit(String symbol, Order order) {
        OrderBook book = book(symbol);
        List<Trade> trades = MatchingEngine.submit(book, order);
        for (Trade trade : trades) {
            for (Consumer<Trade> listener : tradeListeners) {
                listener.accept(trade);
            }
        }
        return new OrderResult(order, List.copyOf(trades), book.contains(order.id()));
    }

    public boolean cancel(String symbol, long orderId) {
        OrderBook book = books.get(symbol);
        return book != null && book.cancel(orderId);
    }

    /** End of a simulated day: remove every DAY order still resting. GTC orders stay. */
    public void expireDayOrders() {
        for (OrderBook book : books.values()) {
            book.removeIf(order -> order.timeInForce() == TimeInForce.DAY);
        }
    }

    public void addTradeListener(Consumer<Trade> listener) {
        tradeListeners.add(listener);
    }
}