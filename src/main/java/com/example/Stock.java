package com.example;

import com.stockpredictor.prediction.PredictionEngine;

public class Stock {
    private String symbol;
    private String name;
    private int marketCap;
    private double price;
    private double dailyChange;
    private String industry;
    private int volume;
    private PredictionEngine predictionEngine;

    private Stock(String symbol, String company, int marketCap,  double price, double dailyChange, String industry, int volume) {
        this.symbol = symbol;
        this.name = company;
        this.marketCap = marketCap;
        this.price = price;
        this.dailyChange = dailyChange;
        this.industry = industry;
        this.volume = volume;
        this.predictionEngine = new PredictionEngine(this.symbol, this.name, this.price, this.dailyChange, this.volume);
    }

    private void updatePrice(){
        ;
    }

    private void updateDailyChange(){
        ;
    }

    private void sellStock(int quantity){
        this.volume -= quantity;
    }

    private void buyBackStock(int quantity){
        this.volume += quantity;
    }

    private void showVolume(){
        System.out.println("This is the current volume of the " + this.name + " stock = " + this.volume);
    }

    public void displayInformation(){
        System.out.println(this.symbol + this.name + this.marketCap + this.price + this.dailyChange + this.industry + this.volume);
    }
}
