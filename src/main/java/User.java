import java.util.HashMap;
import java.io.IOException;
import java.io.File;

public class User {
    // User attributes
    private String userName;
    private int balance;
    private HashMap<String, Integer> ownedStocks; // Company, number
    private int portfolioValue;
    private String[] transactionHistory;

    private void User(String userName, int balance, String stocks, String tranactions){ // Used for loading data from a file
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

    private void User(String userName){ // Used for creating users
        // Adding username to user
        this.userName = userName;
        // Setting balance
        this.balance = 100000; // Same as default value on investopedia
        // Adding stocks owned
        this.ownedStocks = new HashMap<>(); // At this time they own no stocks
    }

    private void showTransactionHistory(){
        for (String transaction : transactionHistory) {
            System.out.println(transaction);
        }
    }

    private int calculatePortfolioValue(){
        return this.balance;
    }

    private void buyStocks(String stock, int quantity, int price){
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

    private void sellStocks(String stock, int quantity, int currentValue){
        if (this.ownedStocks.containsKey(stock) && this.ownedStocks.get(stock) >= quantity) {
            this.ownedStocks.put(stock, this.ownedStocks.get(stock) - quantity);
            this.balance += (quantity * currentValue);
        } else {
            System.err.println("You don't have enough stock to sell this stock");
        }
    }

    // When closing the app will save the following data to a file
    private void savingData(){
        ;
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
