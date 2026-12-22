package com.example.exchange;

import java.util.*;
import java.util.function.Predicate;

/**
 * One stock's resting orders. Each side is a sorted map of price levels, and each level
 * is a first-in, first-out queue. Together they give price-time priority.
 */
public class OrderBook {
    private final String symbol;
    private final TreeMap<Long, ArrayDeque<Order>> bids = new TreeMap<>(Comparator.reverseOrder()); // highest first
    private final TreeMap<Long, ArrayDeque<Order>> asks = new TreeMap<>();                          // lowest first
    private final Map<Long, Order> resting = new HashMap<>();                                       // id -> order, for cancels

    /** One row of the depth ladder: a price, the total shares there, and how many orders. */
    public record Level(long price, int quantity, int orders) {}
    public record FillEstimate(int quantity, long cost, boolean blockedBySelf){}

    public OrderBook(String symbol) {
        this.symbol = symbol;
    }

    public String symbol() {
        return symbol;
    }

    // ---- Used by MatchingEngine (package-private) ----

    /** A side's price levels, best price first. */
    TreeMap<Long, ArrayDeque<Order>> levels(Side side) {
        return side == Side.BUY ? bids : asks;
    }

    /** Put an order at the back of the queue at its price. */
    void rest(Order order) {
        levels(order.side()).computeIfAbsent(order.price(), price -> new ArrayDeque<>()).addLast(order);
        resting.put(order.id(), order);
    }

    /** Stop tracking an order that has been completely filled. */
    void forget(Order order) {
        resting.remove(order.id());
    }

    // ---- Public ----

    public boolean cancel(long orderId) {
        Order order = resting.remove(orderId);
        if (order == null) {
            return false;   // unknown, already filled, or already cancelled
        }
        TreeMap<Long, ArrayDeque<Order>> side = levels(order.side());
        ArrayDeque<Order> queue = side.get(order.price());
        queue.remove(order);
        if (queue.isEmpty()) {
            side.remove(order.price());   // don't leave empty price levels behind
        }
        return true;
    }

    /** Cancel every resting order that matches, e.g. all DAY orders at the end of the day. */
    public void removeIf(Predicate<Order> condition) {
        for (Order order : List.copyOf(resting.values())) {
            if (condition.test(order)) {
                cancel(order.id());
            }
        }
    }

    public boolean contains(long orderId) {
        return resting.containsKey(orderId);
    }

    public Optional<Order> find(long orderId) {
        return Optional.ofNullable(resting.get(orderId));
    }

    public OptionalLong bestBid() {
        return bids.isEmpty() ? OptionalLong.empty() : OptionalLong.of(bids.firstKey());
    }

    public OptionalLong bestAsk() {
        return asks.isEmpty() ? OptionalLong.empty() : OptionalLong.of(asks.firstKey());
    }

    public int restingOrders() {
        return resting.size();
    }

    /** Total shares resting on one side. Tests use this to check no shares appear or vanish. */
    public long totalQuantity(Side side) {
        long total = 0;
        for (ArrayDeque<Order> level : levels(side).values()) {
            for (Order order : level) {
                total += order.remaining();
            }
        }
        return total;
    }

    /**
     * Walk the book exactly as the matching engine would for a market order, without changing anything.
     * Because nothing else can happen in between, this is exactly what the order will get.
     */
    public FillEstimate estimateMarketOrder(Side side, int quantity, String owner) {
        int remaining = quantity;
        long cost = 0;
        for (Map.Entry<Long, ArrayDeque<Order>> level : levels(side.opposite()).entrySet()) {
            for (Order resting : level.getValue()) {
                if (resting.owner().equals(owner)) {
                    return new FillEstimate(quantity - remaining, cost, true);
                }
                int fill = Math.min(remaining, resting.remaining());
                cost += fill * level.getKey();
                remaining -= fill;
                if (remaining == 0) {
                    return new FillEstimate(quantity, cost, false);
                }
            }
        }
        return new FillEstimate(quantity - remaining, cost, false);
    }

    /** The top price levels of one side, best first. This is the Level 2 view. */
    public List<Level> depth(Side side, int maxLevels) {
        List<Level> result = new ArrayList<>();
        for (Map.Entry<Long, ArrayDeque<Order>> entry : levels(side).entrySet()) {
            if (result.size() == maxLevels) {
                break;
            }
            int quantity = 0;
            for (Order order : entry.getValue()) {
                quantity += order.remaining();
            }
            result.add(new Level(entry.getKey(), quantity, entry.getValue().size()));
        }
        return result;
    }
}