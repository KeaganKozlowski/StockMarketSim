package com.example;/*

 */
//External Module/Packages and imports
///External

///Internal
import java.util.ArrayList;

//Main Body
public class Market {
    private ArrayList<Stock> stocks;
    private Market(){
        stocks = createStocks();
    }

    // Reading stocks from list and creating stocks to be added to list
    private void readFile(){

    }

    // Reading stocks from list and creating stocks to be added to list
    private ArrayList<Stock> createStocks(){
        ArrayList<Stock> stocks = new ArrayList<>();

        return stocks;
    }

    private void showStocks(){
        for (Stock stock : stocks){
            stock.displayInformation();
        }
    }


}
