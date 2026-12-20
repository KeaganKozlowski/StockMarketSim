package com.example;

import java.util.ArrayList;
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
    private final List<Double> priceHistory = new ArrayList<>();
    private final StockChange history;
    private final double openPrice;

    public Stock(String symbol, String company, long marketCap,  double price, double dailyChange, String industry, int volume, StockChange history) {
        this.symbol = symbol;
        this.name = company;
        this.marketCap = marketCap;
        this.price = price;
        this.dailyChange = dailyChange;
        this.openPrice = price / (1 + dailyChange / 100);
        this.industry = industry;
        this.volume = volume;
        this.history = history;
        this.priceHistory.add(price);
    }

    public void updatePrice(double newPrice){
        this.price = newPrice;
        priceHistory.add(newPrice);
        if (priceHistory.size() > MAX_HISTORY){
            priceHistory.remove(0); // 5484 stocks x unlimited ticks will eat memory
        }
    }

    /**
     * 
     * Fresh independent copy, calls on the template csv so each profile starts clean.
     * 
     */
    public Stock copy(){
        return new Stock(symbol, name, marketCap, price, dailyChange, industry, volume, history);
    }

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

    public String getIndustry(){
        return industry;
    }

    public StockChange getHistory(){
        return history;
    }

    public List<Double> getPriceHistory(){
        return Collections.unmodifiableList(priceHistory); 
    }

    public void sellStock(int quantity){
        this.volume -= quantity;
    }

    public void buyBackStock(int quantity){
        this.volume += quantity;
    }

    public void showVolume(){
        System.out.println("This is the current volume of the " + this.name + " stock = " + this.volume);
    }

    public void displayInformation(){
        System.out.println(this.symbol + this.name + this.marketCap + this.price + this.dailyChange + this.industry + this.volume);
    }
}
