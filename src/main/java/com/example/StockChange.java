package com.example;

import java.util.ArrayList;

public class StockChange {
    private double price;
    private double changeWeek; // 8
    private double changeMonth; // 9
    private double changeThreeMonths; // 10
    private double changeSixMonths; // 11
    private double changeInterim; // 12
    private double changeYear; // 13
    private double changeThreeYears; // 14
    private double changeFiveYears;
    private ArrayList<Double> newChange = new ArrayList<>();

    public StockChange(double price, double changeWeek, double changeMonth, double changeThreeMonths, double changeSixMonths, double changeInterim, double changeYear, double changeThreeYears, double changeFiveYears) {
        this.price = price;
        this.changeWeek = changeWeek;
        this.changeMonth = changeMonth;
        this.changeThreeMonths = changeThreeMonths;
        this.changeSixMonths = changeSixMonths;
        this.changeInterim = changeInterim;
        this.changeYear = changeYear;
        this.changeThreeYears = changeThreeYears;
        this.changeFiveYears = changeFiveYears;
    }

    public void addNewChange(double newChange) {
        this.newChange.add(newChange);
    }

    public double averageChange() {
        double average = this.changeWeek + this.changeMonth + this.changeThreeMonths + this.changeSixMonths + this.changeInterim + this.changeYear + this.changeThreeYears + this.changeFiveYears;
        average = average / 8;
        return average;
    }

    public double[] initalDataPointsList(){
        double[] points = new double[9]; // Place to store data points
        // Adding data points to list, and converting if needed
        points[0] = this.price;
        points[1] = calculatePrice(this.price, this.changeWeek);
        points[2] = calculatePrice(this.price, this.changeMonth);
        points[3] = calculatePrice(this.price, this.changeThreeMonths);
        points[4] = calculatePrice(this.price, this.changeSixMonths);
        points[5] = calculatePrice(this.price, this.changeInterim);
        points[6] = calculatePrice(this.price, this.changeYear);
        points[7] = calculatePrice(this.price, this.changeThreeYears);
        points[8] = calculatePrice(this.price, this.changeFiveYears);
        // List to be returned
        return points;
    }

    private double calculatePrice(double originalPrice, double change){
        return ((change/100 + 1) * originalPrice);
    }

    public void showChange(){
        System.out.println(initalDataPointsList());
    }

    /**
     * Rough daily volatility from the period returns in the CSV.
     * In a random walk, a move over h days grows with sqrt(h),
     * so abs(return over h days) / sqrt(h) approximates a one-day move.
     */

    public double dailyVolatility(){
        double week = Math.abs(changeWeek) / Math.sqrt(5);
        double month = Math.abs(changeMonth) / Math.sqrt(21);
        double quarter = Math.abs(changeThreeMonths) / Math.sqrt(63);
        double estimate = (week + month + quarter) / 3 / 100; // percent to fraction
        return Math.max(0.005, Math.min(estimate, 0.05)); // Set limit of 0.5-5% per day
    }

    // Testing that graph works
    /*
    public static void main(String[] args) {
        StockChange stock = new StockChange(460.69, 0.55, 17.57, 15.25, 7.64, 9.3, 7.1, 73.26, 153.73);
        stock.plotInitialDataGraph();
    }*/
}


