package com.example;

import com.example.exchange.Exchange;
import com.example.exchange.Order;
import com.example.exchange.OrderBook;
import com.example.exchange.OrderResult;
import com.example.exchange.Prices;
import com.example.exchange.Side;
import com.example.exchange.TimeInForce;
import com.example.exchange.Trade;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;

/**
 * Your broker: checks you can afford an order, sends it to the exchange, keeps track of your
 * open orders, and updates your account when they fill. Like a real broker, it sets aside
 * ("reserves") the cash for open buy orders and the shares for open sell orders, so the same
 * money or shares can't be promised twice.
 */
public class Broker {
    /** The name your orders carry on the exchange. */
    public static final String OWNER = "you";

    /** One of your orders resting in the book. The Order is the exchange's own, so it's always up to date. */
    public record OpenOrder(String symbol, Order order) {}

    private final User user;
    private final Market market;
    private final Exchange exchange;
    private final Map<Long, OpenOrder> openOrders = new LinkedHashMap<>();   // oldest first
    private final List<Consumer<Trade>> restingFillListeners = new ArrayList<>();

    public Broker(User user, Market market) {
        this.user = user;
        this.market = market;
        this.exchange = market.getExchange();
        exchange.addTradeListener(this::onTrade);
    }

    // ---- Placing orders ----

    public OrderResult buyMarket(Stock stock, int quantity) {
        requirePositive(quantity);
        OrderBook.FillEstimate estimate = book(stock).estimateMarketOrder(Side.BUY, quantity, OWNER);
        requireLiquidity(estimate, "sellers");
        double cost = Prices.toDollars(estimate.cost());
        if (cost > availableCash()) {
            throw new IllegalStateException(String.format(
                    "Not enough buying power: that would cost %s, and you have %s available",
                    money(cost), money(availableCash())));
        }
        return exchange.submitMarket(stock.getSymbol(), OWNER, Side.BUY, quantity);
    }

    public OrderResult sellMarket(Stock stock, int quantity) {
        requirePositive(quantity);
        requireShares(stock.getSymbol(), quantity);
        requireLiquidity(book(stock).estimateMarketOrder(Side.SELL, quantity, OWNER), "buyers");
        return exchange.submitMarket(stock.getSymbol(), OWNER, Side.SELL, quantity);
    }

    public OrderResult buyLimit(Stock stock, int quantity, double limitPrice, TimeInForce timeInForce) {
        requirePositive(quantity);
        long price = validLimitPrice(limitPrice);
        // Worst case, every share fills at the limit price, so that's what has to be available
        double worstCase = Prices.toDollars(price) * quantity;
        if (worstCase > availableCash()) {
            throw new IllegalStateException(String.format(
                    "Not enough buying power: %d at %s needs %s, and you have %s available",
                    quantity, money(Prices.toDollars(price)), money(worstCase), money(availableCash())));
        }
        return track(stock, exchange.submitLimit(stock.getSymbol(), OWNER, Side.BUY, price, quantity, timeInForce));
    }

    public OrderResult sellLimit(Stock stock, int quantity, double limitPrice, TimeInForce timeInForce) {
        requirePositive(quantity);
        long price = validLimitPrice(limitPrice);
        requireShares(stock.getSymbol(), quantity);
        return track(stock, exchange.submitLimit(stock.getSymbol(), OWNER, Side.SELL, price, quantity, timeInForce));
    }

    /** Cancel one of your open orders. Returns false if it had already filled, expired or been cancelled. */
    public boolean cancel(long orderId) {
        OpenOrder open = openOrders.remove(orderId);
        return open != null && exchange.cancel(open.symbol(), orderId);
    }

    // ---- What's reserved ----

    /** Cash set aside for open buy orders: what's left of each, at its limit price. */
    public double reservedCash() {
        double reserved = 0;
        for (OpenOrder open : getOpenOrders()) {
            if (open.order().side() == Side.BUY) {
                reserved += Prices.toDollars(open.order().price()) * open.order().remaining();
            }
        }
        return reserved;
    }

    /** Cash you can still spend: your cash minus what's reserved. Brokers call this buying power. */
    public double availableCash() {
        return user.getCash() - reservedCash();
    }

    public int reservedShares(String symbol) {
        int reserved = 0;
        for (OpenOrder open : getOpenOrders()) {
            if (open.symbol().equals(symbol) && open.order().side() == Side.SELL) {
                reserved += open.order().remaining();
            }
        }
        return reserved;
    }

    /** Shares you can still sell: the shares you hold minus those promised to open sell orders. */
    public int availableShares(String symbol) {
        return user.getShares(symbol) - reservedShares(symbol);
    }

    // ---- Open orders ----

    /** Your orders still resting in the book, oldest first. Filled, cancelled and expired ones drop off. */
    public List<OpenOrder> getOpenOrders() {
        openOrders.values().removeIf(open -> !market.orderBook(open.symbol()).contains(open.order().id()));
        return Collections.unmodifiableList(new ArrayList<>(openOrders.values()));
    }

    /** How many of your shares are resting at one price, so the order book can mark them as yours. */
    public int yourQuantityAt(String symbol, Side side, long price) {
        int quantity = 0;
        for (OpenOrder open : getOpenOrders()) {
            if (open.symbol().equals(symbol) && open.order().side() == side && open.order().price() == price) {
                quantity += open.order().remaining();
            }
        }
        return quantity;
    }

    /** Stocks you have open orders on. They need the full order-book simulation so agents can fill them. */
    public Set<String> symbolsWithOpenOrders() {
        Set<String> symbols = new TreeSet<>();
        for (OpenOrder open : getOpenOrders()) {
            symbols.add(open.symbol());
        }
        return symbols;
    }

    /** Your good-till-cancelled orders, in the form they're saved in. Day orders aren't saved. */
    public List<SavedOrder> savedOrders() {
        List<SavedOrder> saved = new ArrayList<>();
        for (OpenOrder open : getOpenOrders()) {
            Order order = open.order();
            if (order.timeInForce() == TimeInForce.GTC) {
                saved.add(new SavedOrder(open.symbol(), order.side(), Prices.toDollars(order.price()),
                        order.remaining(), order.timeInForce()));
            }
        }
        return saved;
    }

    /** Put saved orders back in the book after loading a profile. Ones that no longer make sense are skipped. */
    public void restoreOrders(List<SavedOrder> saved) {
        for (SavedOrder order : saved) {
            market.findStock(order.symbol()).ifPresent(stock -> {
                try {
                    if (order.side() == Side.BUY) {
                        buyLimit(stock, order.quantity(), order.limitPrice(), order.timeInForce());
                    } else {
                        sellLimit(stock, order.quantity(), order.limitPrice(), order.timeInForce());
                    }
                } catch (IllegalArgumentException | IllegalStateException e) {
                    System.err.println("Skipped a saved order that can't be restored: " + e.getMessage());
                }
            });
        }
    }

    public User getUser() {
        return user;
    }

    /**
     * Be told when one of your resting orders fills, e.g. during a tick while you're not watching.
     * Not called for fills of an order you've just placed: you see those straight away.
     */
    public void addRestingFillListener(Consumer<Trade> listener) {
        restingFillListeners.add(listener);
    }

    // ---- Fills ----

    /** The exchange reports every trade. Apply the ones that involve you to your account. */
    private void onTrade(Trade trade) {
        double price = Prices.toDollars(trade.price());
        if (OWNER.equals(trade.buyer())) {
            user.applyFill(trade.symbol(), Transaction.Side.BUY, trade.quantity(), price);
        }
        if (OWNER.equals(trade.seller())) {
            user.applyFill(trade.symbol(), Transaction.Side.SELL, trade.quantity(), price);
        }
        // Your order was the resting one if someone on the other side caused the trade
        boolean yourOrderWasResting = (OWNER.equals(trade.buyer()) && trade.aggressor() == Side.SELL)
                || (OWNER.equals(trade.seller()) && trade.aggressor() == Side.BUY);
        if (yourOrderWasResting) {
            for (Consumer<Trade> listener : restingFillListeners) {
                listener.accept(trade);
            }
        }
    }

    // ---- Helpers ----

    private OrderResult track(Stock stock, OrderResult result) {
        if (result.resting()) {
            openOrders.put(result.order().id(), new OpenOrder(stock.getSymbol(), result.order()));
        }
        return result;
    }

    private OrderBook book(Stock stock) {
        return market.orderBook(stock.getSymbol());
    }

    private void requirePositive(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be at least 1");
        }
    }

    private void requireShares(String symbol, int quantity) {
        int available = availableShares(symbol);
        if (quantity > available) {
            int reserved = reservedShares(symbol);
            throw new IllegalStateException(reserved == 0
                    ? "You only own " + available + " shares of " + symbol
                    : "You only have " + available + " shares of " + symbol + " free (" + reserved + " are in open sell orders)");
        }
    }

    private void requireLiquidity(OrderBook.FillEstimate estimate, String counterparties) {
        if (estimate.quantity() == 0) {
            throw new IllegalStateException(estimate.blockedBySelf()
                    ? "That would trade with your own open order. Cancel it first."
                    : "No " + counterparties + " right now. Try a limit order, or wait for the next day.");
        }
    }

    private long validLimitPrice(double dollars) {
        long price = Prices.fromDollars(dollars);
        if (price <= 0) {
            throw new IllegalArgumentException("Limit price must be above $0");
        }
        if (price % Prices.tickSize(price) != 0) {
            throw new IllegalArgumentException(price >= Prices.SCALE
                    ? "Prices of $1 and above must be in whole cents"
                    : "Prices below $1 can have at most 4 decimal places");
        }
        return price;
    }

    private static String money(double dollars) {
        return String.format("$%,.2f", dollars);
    }
}