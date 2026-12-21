package com.example;

import java.util.Collections;
import java.util.List;

public class Stock {
    private String symbol;
    private String name;
    private long marketCap;
    private double price;
    private double dailyChange;
    private String industry;
    private int volume;
    private static final int MAX_HISTORY = 500;
    private final RollingHistory priceHistory = new RollingHistory(MAX_HISTORY);
    private final StockChange history;
    private final double openPrice;
    private final double basePrice;   // the CSV snapshot price: the "fair value" prices drift around

    public Stock(String symbol, String company, long marketCap, double price, double dailyChange, String industry, int volume, StockChange history) {
        this.symbol = symbol;
        this.name = company;
        this.marketCap = marketCap;
        this.price = price;
        this.dailyChange = dailyChange;
        this.openPrice = price / (1 + dailyChange / 100);
        this.basePrice = price;
        this.industry = industry;
        this.volume = volume;
        this.history = history;
        this.priceHistory.add(price);
    }

    public void updatePrice(double newPrice){
        this.price = newPrice;
        priceHistory.add(newPrice);   // once full, the oldest value drops off automatically
    }

    /**
     * Fresh independent copy at the snapshot price, so each profile starts clean
     * even if this stock has already moved.
     */
    public Stock copy(){
        return new Stock(symbol, name, marketCap, basePrice, dailyChange, industry, volume, history);
    }

    /** Set a saved price without drawing a jump on the chart. */
    void restorePrice(double savedPrice){
        this.price = savedPrice;
        priceHistory.clear();
        priceHistory.add(savedPrice);
    }

    public double getPrice(){
        return price;
    }

    public String getSymbol(){
        return symbol;
    }

    public String getName(){
        return name;
    }

    public double getChangePercent(){
        return (price / openPrice - 1) * 100;
    }

    public double getVolatility(){
        return history.dailyVolatility();
    }

    public double getFairValue(){
        return basePrice;
    }

    public String getIndustry(){
        return industry;
    }

    public List<Double> getPriceHistory(){
        return Collections.unmodifiableList(priceHistory.toList());
    }
}