package com.example.exchange;

import java.util.List;

/** What happened to a submitted order: its trades, and whether any of it is now resting in the book. */
public record OrderResult(Order order, List<Trade> trades, boolean resting) {

    public int filledQuantity() {
        return order.filled();
    }

    /** Shares that were neither filled nor left resting, i.e. a market order's leftovers. */
    public int cancelledQuantity() {
        return resting ? 0 : order.remaining();
    }

    /** Average fill price in Prices units, or 0 if nothing filled. */
    public double averagePrice() {
        if (trades.isEmpty()) {
            return 0;
        }
        long totalValue = 0;
        for (Trade trade : trades) {
            totalValue += trade.price() * trade.quantity();
        }
        return totalValue / (double) filledQuantity();
    }
}