import java.util.HashMap;

public class User {
    // User attributes
    private String userName;
    private int balance;
    private HashMap<String, Integer> ownedStocks; // Company, number

    private void User(String userName, int balance, String stocks){ // Used for loading data from a file
        this.userName = userName;
        this.balance = balance;
        // Adding stocks owned
        this.ownedStocks = new HashMap<>();
        String[] stockArray = stocks.split(",");


    }

    private void User(String userName){ // Used for creating users
        this.userName = userName;
        this.balance = 100000; // Same as default value on investopedia
        this.ownedStocks = new HashMap<>(); // At this time they own no stocks
    }

    private void buyStocks(){
        ;
    }

    private void sellStocks(){
        ;
    }
}

/*
Example user file that can be loaded would be
kevin (username)
15987 (balance)
Honda - 73, Unilever - 12, Spotify - 98,  Wells Fargo - 45, Cisco - 61

// So for regex reason for this separate companies are seperated by commas, and companies and values are seperated by white space dash white space
 */
