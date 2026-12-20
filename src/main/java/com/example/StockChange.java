package com.example;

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
}


