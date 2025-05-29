package com.example;

import java.util.HashMap;

public class User {
    // User attributes
    private String userName;
    private int balance;
    private HashMap<String, Integer> ownedStocks; // Company, number
    private int portfolioValue;
    private String[] transactionHistory;

    public User(String userName, int balance, String stocks, String tranactions){ // Used for loading data from a file
        // Adding username to the user
        this.userName = userName;
        // Setting balance
        this.balance = balance;
        // Adding stocks owned
        this.ownedStocks = new HashMap<>();
        String[] stockArray = stocks.split(",");
        for(String stock : stockArray){
            String[] tokens = stock.split(" - ");
            if(tokens.length == 2){
                this.ownedStocks.put(tokens[0], Integer.parseInt(tokens[1]));
            } else {
                System.err.println("Something has gone wrong here");
            }
        }
        // Calculating portfolio value
        this.portfolioValue = calculatePortfolioValue();
        // Adding transaction history
        this.transactionHistory = tranactions.split(",");

    }

    public User(String userName){ // Used for creating users
        // Adding username to user
        this.userName = userName;
        // Setting balance
        this.balance = 100000; // Same as default value on investopedia
        // Adding stocks owned
        this.ownedStocks = new HashMap<>(); // At this time they own no stocks
    }

    public void showTransactionHistory(){
        for (String transaction : transactionHistory) {
            System.out.println(transaction);
        }
    }

    public int calculatePortfolioValue(){
        return this.balance;
    }

    public void buyStocks(String stock, int quantity, int price){
        if (this.ownedStocks.containsKey(stock) && (this.balance - quantity * price >= 0)) {
            this.ownedStocks.put(stock, this.ownedStocks.get(stock) + quantity);
            this.balance -= (quantity * price);
        } else if (!this.ownedStocks.containsKey(stock) && (this.balance - quantity * price < 0)) {
            this.ownedStocks.put(stock, quantity);
            this.balance -= (quantity * price);
        } else {
            System.err.println("You don't have enough money to buy this stock");
        }
    }

    public void sellStocks(String stock, int quantity, int currentValue){
        if (this.ownedStocks.containsKey(stock) && this.ownedStocks.get(stock) >= quantity) {
            this.ownedStocks.put(stock, this.ownedStocks.get(stock) - quantity);
            this.balance += (quantity * currentValue);
        } else {
            System.err.println("You don't have enough stock to sell this stock");
        }
    }

    // Allows the user to change their current name --> in case they just created their account
    public void changeName(String newName){
        // Brings up an alert menu --> Actually I think this will be done by a button on the profile
        this.userName = newName;
    }

    // When closing the app will save the following data to a file
    public void savingData(){
        if (this.userName.equals("newUser")){
            System.out.println("You need to change your name"); // Temp this will bring up an alert that will allow them to change their name
        } else {
            ; // This option will only work if the user has changed their name
        }
    }

    // Show current information about the user
    public void showUserInformation(){
        System.out.println("Name: " + this.userName);
        System.out.println("Balance: " + this.balance);
        System.out.println("Stocks: " + this.ownedStocks);
    }
}

/*
Example user file that can be loaded would be
kevin (username)
15987 (balance)
Honda - 73, Unilever - 12, Spotify - 98,  Wells Fargo - 45, Cisco - 61
Honda = -15, Unilever = +1
// So for regex reason for this separate companies are seperated by commas, and companies and values are seperated by white space dash white space
 */
