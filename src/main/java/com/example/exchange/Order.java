package com.example.exchange;

/**
 * One order. Everything is fixed except how much is left to fill.
 * Prices are in Prices units ($0.0001). Market orders have no price, stored as 0.
 */
public final class Order {
    private final long id;
    private final String owner;
    private final Side side;
    private final OrderType type;
    private final long price;
    private final int quantity;
    private final TimeInForce timeInForce;
    private int remaining;
    private boolean selfTradePrevented;

    private Order(long id, String owner, Side side, OrderType type,
                  long price, int quantity, TimeInForce timeInForce) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be at least 1");
        }
        if (type == OrderType.LIMIT && price <= 0) {
            throw new IllegalArgumentException("Limit price must be above zero");
        }
        this.id = id;
        this.owner = owner;
        this.side = side;
        this.type = type;
        this.price = price;
        this.quantity = quantity;
        this.timeInForce = timeInForce;
        this.remaining = quantity;
    }

    public static Order limit(long id, String owner, Side side, long price, int quantity, TimeInForce timeInForce) {
        return new Order(id, owner, side, OrderType.LIMIT, price, quantity, timeInForce);
    }

    public static Order market(long id, String owner, Side side, int quantity) {
        // Market orders never rest, so time in force doesn't apply; DAY is just a placeholder
        return new Order(id, owner, side, OrderType.MARKET, 0, quantity, TimeInForce.DAY);
    }

    /** Package-private: only the matching engine is allowed to fill orders. */
    void fill(int amount) {
        if (amount <= 0 || amount > remaining) {
            throw new IllegalStateException("Can't fill " + amount + " when " + remaining + " remain");
        }
        remaining -= amount;
    }

    void preventSelfTrade(){
        selfTradePrevented = true;
    }

    public boolean wasSelfTradePrevented(){
        return selfTradePrevented;
    }

    public long id()                  { return id; }
    public String owner()             { return owner; }
    public Side side()                { return side; }
    public OrderType type()           { return type; }
    public long price()               { return price; }
    public int quantity()             { return quantity; }
    public int remaining()            { return remaining; }
    public int filled()               { return quantity - remaining; }
    public boolean isFilled()         { return remaining == 0; }
    public TimeInForce timeInForce()  { return timeInForce; }

    @Override
    public String toString() {
        String at = type == OrderType.MARKET ? "MKT" : "@" + Prices.toDollars(price);
        return "#" + id + " " + owner + " " + side + " " + remaining + "/" + quantity + " " + at;
    }
}