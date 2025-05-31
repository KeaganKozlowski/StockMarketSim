package com.example;

public class StockChange {
    private int price;
    private double changeWeek; // 8
    private double changeMonth; // 9
    private double changeThreeMonths; // 10
    private double changeSixMonths; // 11
    private double changeInterim; // 12
    private double changeYear; // 13
    private double changeThreeYears; // 14
    private double changeFiveYears;
    public StockChange(int price, double changeWeek, double changeMonth, double changeThreeMonths, double changeSixMonths, double changeInterim, double changeYear, double changeThreeYears, double changeFiveYears) {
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
}
