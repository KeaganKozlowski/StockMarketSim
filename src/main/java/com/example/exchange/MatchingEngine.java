package com.example.exchange;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Price-time priority matching. Stateless: all the state lives in the OrderBook,
 * so this is just the algorithm, which makes it easy to test and reason about.
 */
public final class MatchingEngine {

    private MatchingEngine() {}

    /** Match an incoming order against the book. Returns its trades in the order they happened. */
    public static List<Trade> submit(OrderBook book, Order incoming) {
        List<Trade> trades = new ArrayList<>();
        TreeMap<Long, ArrayDeque<Order>> opposite = book.levels(incoming.side().opposite());

        while (incoming.remaining() > 0 && !opposite.isEmpty()) {
            Map.Entry<Long, ArrayDeque<Order>> bestLevel = opposite.firstEntry();
            long bestPrice = bestLevel.getKey();
            if (!crosses(incoming, bestPrice)) {
                break;   // the best price on the other side is worse than this order will accept
            }

            ArrayDeque<Order> queue = bestLevel.getValue();
            Order resting = queue.peekFirst();   // time priority: first in, first filled
            if (resting.owner().equals(incoming.owner())){
                incoming.preventSelfTrade();
                break;
            }
            int quantity = Math.min(incoming.remaining(), resting.remaining());

            incoming.fill(quantity);
            resting.fill(quantity);
            trades.add(trade(book.symbol(), bestPrice, quantity, incoming, resting));   // at the RESTING price

            if (resting.isFilled()) {
                queue.pollFirst();
                book.forget(resting);
                if (queue.isEmpty()) {
                    opposite.pollFirstEntry();   // remove the empty price level
                }
            }
        }

        if (incoming.remaining() > 0 && incoming.type() == OrderType.LIMIT && !incoming.wasSelfTradePrevented()) {
            book.rest(incoming);
        }
        // Market order leftovers, and anything stopped by self-trade prevention, are never rested: that's the cancellation.
        // A market order's leftovers are simply never rested: that's the cancellation.
        return trades;
    }

    private static boolean crosses(Order incoming, long bestOppositePrice) {
        if (incoming.type() == OrderType.MARKET) {
            return true;   // a market order accepts any price
        }
        return incoming.side() == Side.BUY
                ? incoming.price() >= bestOppositePrice
                : incoming.price() <= bestOppositePrice;
    }

    private static Trade trade(String symbol, long price, int quantity, Order incoming, Order resting) {
        Order buy = incoming.side() == Side.BUY ? incoming : resting;
        Order sell = incoming.side() == Side.SELL ? incoming : resting;
        return new Trade(symbol, price, quantity,
                buy.id(), buy.owner(), sell.id(), sell.owner(), incoming.side());
    }
}