package com.example;/*

 */
//External Module/Packages and imports
///External

///Internal
import java.util.ArrayList;

//Main Body
public class Market {
    private ArrayList<Stock> stocks;
    public Market(){
        this.stocks = createStocks();
    }

    // Reading stocks from list and creating stocks to be added to list
    public void readFile(){

    }

    // Reading stocks from list and creating stocks to be added to list
    public ArrayList<Stock> createStocks(){
        ArrayList<Stock> stocks = new ArrayList<>();

        return stocks;
    }

    public void showStocks(){
        for (Stock stock : stocks){
            stock.displayInformation();
        }
    }


}
