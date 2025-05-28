package com.stockpredictor.prediction;

public class PredictionEngine {
    private String symbol;
    private String name;
    private double price;
    private double change;
    private int volume;


    public PredictionEngine(String symbol, String name, double price, double change, int volume){
        this.symbol = symbol;
        this.name = name;
        this.price = price;
        this.change = change;
        this.volume = volume;
    }


}
