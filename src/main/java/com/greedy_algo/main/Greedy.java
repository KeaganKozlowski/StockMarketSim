// Package name
package com.greedy_algo.main;

// Imported packages
import java.util.ArrayList;
import java.util.Random;

public class Greedy {
    // Fields
    private ArrayList<Integer> priceHistory;
    private int randomNumber;
    private Random random;
    private double price;

    Greedy(ArrayList<Integer> priceList){
        this.priceHistory = priceList;
        this.random = new Random();
        this.randomNumber = random.nextInt(1, 100);
        if (this.randomNumber < 51){
            price = (double) increaseDecrease(this.priceHistory);
        } else {
            price = (double) -increaseDecrease(this.priceHistory);
        } 
    }

    private int increaseDecrease(ArrayList<Integer> priceList){
        int n = priceList.size();
        int total = 0;
        for (int element: priceList){
            total += element;
        }
        return (int) total/n;
    }   
    
    public double getNewStockPrice(){
        return this.price;
    }
}
