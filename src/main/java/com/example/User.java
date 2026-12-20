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
    private final List<Double> valueHistory = new ArrayList<>();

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
        this.valueHistory.addAll(valueHistory);
    }

    public void buy(Stock stock, int quantity) {
        requirePositive(quantity);
        double cost = stock.getPrice() * quantity;
        if (cost > cash) {
            throw new IllegalStateException(
                    String.format("Not enough cash: need $%.2f, have $%.2f", cost, cash));
        }
        cash -= cost;
        holdings.merge(stock.getSymbol(), quantity, Integer::sum);
        record(stock, Transaction.Side.BUY, quantity);
    }

    public void sell(Stock stock, int quantity) {
        requirePositive(quantity);
        String symbol = stock.getSymbol();
        int owned = getShares(symbol);
        if (quantity > owned) {
            throw new IllegalStateException(
                    "You only own " + owned + " shares of " + symbol);
        }
        cash += stock.getPrice() * quantity;
        if (owned == quantity) {
            holdings.remove(symbol);
        } else {
            holdings.put(symbol, owned - quantity);
        }
        record(stock, Transaction.Side.SELL, quantity);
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

    private void requirePositive(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be at least 1");
        }
    }

    private void record(Stock stock, Transaction.Side side, int quantity) {
        transactions.add(new Transaction(
                stock.getSymbol(), side, quantity, stock.getPrice(), Instant.now()));
    }

    /**
     * 
     * Called every tick, so the portfolio graph has a point per simulated day.
     * Removing history so we don't consume too much memory.
     * 
     */
    public void recordPortfolioValue(Market market){
        valueHistory.add(portfolioValue(market));
        if (valueHistory.size() > MAX_VALUE_HISTORY){
            valueHistory.remove(0);
        }
    }

    public List<Double> getValueHistory(){
        return Collections.unmodifiableList(valueHistory);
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

    public void showUserInformation() {
        System.out.printf("Name: %s | Cash: $%.2f | Holdings: %s%n", userName, cash, holdings);
    }
}