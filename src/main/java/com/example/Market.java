package com.example;/*

 */
//External Module/Packages and imports
///External
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
///Internal
import java.util.ArrayList;
import java.io.FileReader;
import java.io.IOException;
import java.io.Reader;
import java.util.Collections;

//Main Body
public class Market {
    private ArrayList<Stock> stocks;
    public Market(){
        this.stocks = createStocks();
    }

    // Reading stocks from list and creating stocks to be added to list
    public ArrayList<Stock> createStocks(){
        ArrayList<Stock> stocks = new ArrayList<>();
        String path = "src/main/resources/history/AllStocksHistory.csv";
        try (Reader in = new FileReader(path)){
            CSVParser csvParser = new CSVParser(in, CSVFormat.DEFAULT);
            int count = 1;
            for (CSVRecord record : csvParser){
                if (count > 1) {
                    // For each company taking the following information
                    String symbol = record.get(0);
                    String company = record.get(1);
                    String nonNumericMarketCap = record.get(2);
                    long marketCap = convertNonNumeric(nonNumericMarketCap);
                    double price = Double.parseDouble(record.get(3));
                    double change = Double.parseDouble(record.get(4).replace("%",""));
                    String industry = record.get(5);
                    int volume = Integer.parseInt(record.get(6));
                    double priceEarnings = Double.parseDouble(record.get(7));
                    double changeWeek = Double.parseDouble(record.get(8).replace("%",""));
                    double changeMonth = Double.parseDouble(record.get(9).replace("%",""));
                    double changeThreeMonths = Double.parseDouble(record.get(10).replace("%",""));
                    double changeSixMonths = Double.parseDouble(record.get(11).replace("%",""));
                    double changeInterim = Double.parseDouble(record.get(12).replace("%",""));
                    double changeYear = Double.parseDouble(record.get(13).replace("%",""));
                    double changeThreeYears = Double.parseDouble(record.get(14).replace("%",""));
                    double changeFiveYears = Double.parseDouble(record.get(15).replace("%",""));
                    // Creating the stock for the company
                    stocks.add(new Stock(symbol, company, marketCap, price, change, industry, volume));
                } else {
                    count++;
                }
            }
            return stocks;
        } catch (IOException e){
            System.err.println(e.getMessage());
            e.printStackTrace();
        }
        return stocks;
    }

    private long convertNonNumeric(String nonNumeric) throws NumberFormatException{
        if (nonNumeric == null || nonNumeric.trim().isEmpty()){
            throw new NumberFormatException("Input is not a valid non-numeric value");
        }
        double doubleValue;
        try {
            doubleValue = Double.parseDouble(nonNumeric);
        } catch (NumberFormatException e){
            throw new NumberFormatException("Input is not a valid non-numeric value");
        }
        // Checking for over/underflow
        if (Double.isInfinite(doubleValue)){
            throw new NumberFormatException("Value is too large for long");
        }
        // Check if value exceeds long's boundaries
        if (doubleValue > Long.MAX_VALUE || doubleValue < Long.MIN_VALUE){
            throw new NumberFormatException("Value is not within long's boundaries");
        }
        return (long) doubleValue;
    }

    public void showStocks(){
        for (Stock stock : stocks){
            stock.displayInformation();
        }
    }


}
