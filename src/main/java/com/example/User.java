package com.example;

import java.time.Instant;
import java.util.*;

public class User {
    public static final double STARTING_CASH = 100_000;

    private final String userName;
    private double cash;
    private final Map<String, Integer> holdings = new HashMap<>();   // ticker -> shares
    private final List<Transaction> transactions = new ArrayList<>();
    private static final int MAX_VALUE_HISTORY = 500;
    private final RollingHistory valueHistory = new RollingHistory(MAX_VALUE_HISTORY);

    public User(String userName) {
        this(userName, STARTING_CASH);
    }

    public User(String userName, double cash) {
        this.userName = userName;
        this.cash = cash;
    }

    User(String userName, double cash, Map<String, Integer> holdings, List<Transaction> transactions, List<Double> valueHistory){
        this(userName, cash);
        this.holdings.putAll(holdings);
        this.transactions.addAll(transactions);
        for (double value: valueHistory){
            this.valueHistory.add(value);
        }
    }

    /**
     * Apply one fill from the exchange: pay for (or get paid for) shares at the price they traded at.
     * Package-private: only the Broker calls this, after the exchange reports a trade of yours.
     * The Broker checks buying power and shares before the order is sent, so this never refuses.
     */
    void applyFill(String symbol, Transaction.Side side, int quantity, double price) {
        if (side == Transaction.Side.BUY) {
            cash -= price * quantity;
            holdings.merge(symbol, quantity, Integer::sum);
        } else {
            cash += price * quantity;
            int left = getShares(symbol) - quantity;
            if (left > 0) {
                holdings.put(symbol, left);
            } else {
                holdings.remove(symbol);
            }
        }
        transactions.add(new Transaction(symbol, side, quantity, price, Instant.now()));
    }

    /** Cash plus every holding valued at its current market price. */
    public double portfolioValue(Market market) {
        double value = cash;
        for (Map.Entry<String, Integer> holding : holdings.entrySet()) {
            value += market.findStock(holding.getKey())
                    .map(stock -> stock.getPrice() * holding.getValue())
                    .orElse(0.0);   // unknown ticker (e.g. old save file): ignore, don't crash
        }
        return value;
    }

    /**
     * 
     * Called every tick, so the portfolio graph has a point per simulated day.
     * Removing history so we don't consume too much memory.
     * 
     */
    public void recordPortfolioValue(Market market){
        valueHistory.add(portfolioValue(market));
    }

    public List<Double> getValueHistory(){
        return Collections.unmodifiableList(valueHistory.toList());
    }

    public String getUserName(){
        return userName; 
    }
    
    public double getCash(){ 
        return cash; 
    }

    public int getShares(String symbol){ 
        return holdings.getOrDefault(symbol, 0); 
    }

    public Map<String, Integer> getHoldings(){ 
        return Collections.unmodifiableMap(holdings); 
    }

    public List<Transaction> getTransactions(){ 
        return Collections.unmodifiableList(transactions); 
    }
}