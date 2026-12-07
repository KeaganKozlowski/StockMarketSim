package com.example;

import com.stockpredictor.prediction.PredictionEngine;
import com.greedy_algo.main.Greedy;
import java.util.ArrayList;

public class Stock {
    private String symbol;
    private String name;
    private long marketCap;
    private double price;
    private double dailyChange;
    private String industry;
    private int volume;
    private PredictionEngine predictionEngine;
    private Greedy greedyPrediction;
    private ArrayList<Double> allPrices;

    public Stock(String symbol, String company, long marketCap,  double price, double dailyChange, String industry, int volume) {
        this.symbol = symbol;
        this.name = company;
        this.marketCap = marketCap;
        this.price = price;
        this.dailyChange = dailyChange;
        this.industry = industry;
        this.volume = volume;
        this.allprices = new ArrayList()<Double>;
        //this.predictionEngine = new PredictionEngine(this.symbol, this.name, this.price, this.dailyChange, this.volume);
        this.greedyPrediction = new Greedy(this.allprices);
    }

    public void updatePrice(double newPrice){
        price += newPrice;
        allPrices.add(newPrice); // Allows me to keep track of all prices so that it is easier to plot
    }

    public void updateDailyChange(){
        updatePrice(this.greedyPrediction.getNewStockPrice());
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
