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
    private final double basePrice;   // the CSV snapshot price: the long-run level the fundamental drifts around
    private double fundamental;       // what the stock is "really" worth today: moved by the PriceModel, hidden from the user
    private long volumeToday;         // shares traded so far today
    private long lastDayVolume;       // shares traded in the last full day
    private double earningsPerShare = Double.NaN;

    public record PriceRange(double low, double high){}

    public Stock(String symbol, String company, long marketCap, double price, double dailyChange, String industry, int volume, StockChange history) {
        this.symbol = symbol;
        this.name = company;
        this.marketCap = marketCap;
        this.price = price;
        this.dailyChange = dailyChange;
        this.openPrice = price / (1 + dailyChange / 100);
        this.basePrice = price;
        this.fundamental = price;
        this.industry = industry;
        this.volume = volume;
        this.history = history;
        this.priceHistory.add(price);
    }

    /** Set the price directly and close the day. Used for stocks that skip the order book. */
    public void updatePrice(double newPrice){
        this.price = newPrice;
        endDay();
    }

    /** The PriceModel has moved what the stock is really worth. Agents trade around this. */
    public void updateFundamental(double newFundamental){
        this.fundamental = newFundamental;
    }

    /** A trade happened: the last price moves to it. The chart only updates when the day ends. */
    public void recordTrade(double tradePrice, int quantity){
        this.price = tradePrice;
        this.volumeToday += quantity;
    }

    /** Close the simulated day: today's last price goes on the chart, and volume resets. */
    public void endDay(){
        priceHistory.add(price);   // once full, the oldest value drops off automatically
        lastDayVolume = volumeToday;
        volumeToday = 0;
    }

    /**
     * Fresh independent copy at the snapshot price, so each profile starts clean
     * even if this stock has already moved.
     */
    public Stock copy(){
        Stock copy = new Stock(symbol, name, marketCap, basePrice, dailyChange, industry, volume, history);
        copy.earningsPerShare = earningsPerShare;
        return copy;
    }

    /**
     * Package-private: set once by the CSV loader. Earnings per share are worked out from the
     * snapshot's price and P/E, so the P/E can then move with the live price.
     */
    void setPeRatio(double peRatio){
        earningsPerShare = peRatio > 0 ? basePrice / peRatio : Double.NaN;
    }

    /** Set a saved price without drawing a jump on the chart. */
    void restorePrice(double savedPrice){
        this.price = savedPrice;
        this.fundamental = savedPrice;   // best guess until saves include the fundamental (Part 3)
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

    /** The CSV snapshot price: where the fundamental is pulled back to over time. */
    public double getAnchorPrice(){
        return basePrice;
    }

    public double getFundamental(){
        return fundamental;
    }

    public long getLastDayVolume(){
        return lastDayVolume;
    }

    /** Live price-to-earnings ratio: today's price over the snapshot's earnings per share. NaN with no earnings. */
    public double getPeRatio(){
        return price / earningsPerShare;   // NaN carries through when there are no earnings
    }

    /** Live market cap: the snapshot's number of shares times today's price. */
    public double getMarketCap(){
        return basePrice > 0 ? marketCap / basePrice * price : 0;
    }

    /** Lowest and highest daily closing prices over the last few days, including today's price. */
    public PriceRange rangeOverLast(int days){
        List<Double> closes = priceHistory.toList();
        double low = price;
        double high = price;
        for (double close : closes.subList(Math.max(0, closes.size() - days), closes.size())){
            low = Math.min(low, close);
            high = Math.max(high, close);
        }
        return new PriceRange(low, high);
    }

    public String getIndustry(){
        return industry;
    }

    public List<Double> getPriceHistory(){
        return Collections.unmodifiableList(priceHistory.toList());
    }
}