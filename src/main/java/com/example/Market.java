package com.example;/*

 */
//External Module/Packages and imports
///External
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
///Internal
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.io.FileReader;
import java.io.IOException;
import java.io.Reader;
import java.util.Collections;

import com.example.pricemodel.*;

//Main Body
public class Market {
    private final ArrayList<Stock> stocks;
    private final Map<String, Stock> bySymbol = new HashMap<>();
    private final PriceModel priceModel;

    public Market(){
        this(new RandomWalkModel());
    }

    public Market(PriceModel priceModel){
        this(loadStocksFromCSV(), priceModel);
    }

    // Will be used by tests
    public Market(List<Stock> stocks, PriceModel priceModel){
        this.stocks = new ArrayList<>(stocks);
        this.priceModel = priceModel;
        for (Stock stock: stocks){
            bySymbol.put(stock.getSymbol(), stock);
        }
    }

    public Optional<Stock> findStock(String symbol){
        return Optional.ofNullable(bySymbol.get(symbol));
    }

    // Reading stocks from list and creating stocks to be added to list
    public static ArrayList<Stock> loadStocksFromCSV(){
        ArrayList<Stock> stocks = new ArrayList<>();
        String path = "src/main/resources/history/AllStocksHistory.csv";
        try (Reader in = new FileReader(path)){
            CSVParser csvParser = new CSVParser(in, CSVFormat.DEFAULT);
            int count = 1;
            for (CSVRecord record : csvParser){
                if (count > 1) {
                    // For each company taking the following information, need to add in checking if change is null
                    String symbol = record.get(0); // Cant be null - done need to check
                    String company = record.get(1); // Cant be null - done need to check
                    long marketCap = convertNonNumeric(checkNullLong(record.get(2))); // Using checkNullLong function
                    double price = checkNullDouble(record.get(3)); // Using checkNullDouble function
                    double dailyChange = checkNullDouble(record.get(4)); // Using checkNullDouble function
                    String industry = record.get(5); // If a string is empty I am going to replace with null, so not to mess up later sections of my code
                    int volume = checkNullInteger(record.get(6)); // Using checkNullInteger function
                    double priceEarnings = checkNullDouble(record.get(7)); // Using checkNullDouble function

                    // Will keep these as variable declarations, so I don't need to define it
                    double changeWeek; // 8
                    double changeMonth; // 9
                    double changeThreeMonths; // 10
                    double changeSixMonths; // 11
                    double changeInterim; // 12
                    double changeYear; // 13
                    double changeThreeYears; // 14
                    double changeFiveYears; // 15

                    // Any variable that is of type data will be run through the checkNull function
                    /// All change function for predetermined time increments will be in reverse order
                    /// Will also introduce new variable so that if it is randomly missing will just become previous
                    boolean previousElement = false; // Done need to use current boolean as that will be done by if statement
                    if (record.get(15) == null || record.get(15).isEmpty()){ // Checking 5 years is null
                        // Not possible for this is to have a previous
                        changeFiveYears = 0.0;
                        previousElement = true;
                    } else {
                        changeFiveYears = Double.parseDouble(record.get(15).replace("%",""));
                    }

                    if (record.get(14) == null || record.get(14).isEmpty()){
                        if (previousElement){
                            changeThreeYears = 0.0;
                        } else {
                            changeThreeYears = changeFiveYears;
                        }
                        previousElement = true;
                    } else {
                        changeThreeYears = Double.parseDouble(record.get(14).replace("%",""));
                        previousElement = false;
                    }

                    if (record.get(13) == null || record.get(13).isEmpty()){
                        if (previousElement){
                            changeYear = 0.0;
                        } else {
                            changeYear = changeThreeYears;
                        }
                        previousElement = true;
                    } else {
                        changeYear = Double.parseDouble(record.get(13).replace("%",""));
                        previousElement = false;
                    }

                    if (record.get(12) == null || record.get(12).isEmpty()){
                        if (previousElement){
                            changeInterim = 0.0;
                        } else {
                            changeInterim = changeYear;
                        }
                        previousElement = true;
                    } else {
                        changeInterim = Double.parseDouble(record.get(12).replace("%",""));
                        previousElement = false;
                    }

                    if (record.get(11) == null || record.get(11).isEmpty()){
                        if (previousElement){
                            changeSixMonths = 0.0;
                        } else {
                            changeSixMonths = changeInterim;
                        }
                        previousElement = true;
                    } else {
                        changeSixMonths = Double.parseDouble(record.get(11).replace("%",""));
                        previousElement = false;
                    }

                    if (record.get(10) == null || record.get(10).isEmpty()){
                        if (previousElement){
                            changeThreeMonths = 0.0;
                        } else {
                            changeThreeMonths = changeSixMonths;
                        }
                        previousElement = true;
                    } else {
                        changeThreeMonths = Double.parseDouble(record.get(10).replace("%",""));
                        previousElement = false;
                    }

                    if (record.get(9) == null || record.get(9).isEmpty()){
                        if (previousElement){
                            changeMonth = 0.0;
                        } else {
                            changeMonth = changeThreeMonths;
                        }
                        previousElement = true;
                    } else {
                        changeMonth = Double.parseDouble(record.get(9).replace("%",""));
                        previousElement = false;
                    }

                    if (record.get(8) == null || record.get(8).isEmpty()){
                        if (previousElement){
                            changeWeek = 0.0;
                        } else {
                            changeWeek = changeMonth;
                        }
                    } else {
                        changeWeek = Double.parseDouble(record.get(8).replace("%",""));
                    }

                    StockChange history = new StockChange(price, changeWeek, changeMonth, changeThreeMonths, changeSixMonths, changeInterim, changeYear, changeThreeYears, changeFiveYears);
                    stocks.add(new Stock(symbol, company, marketCap, price, dailyChange, industry, volume, history));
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

    private static double checkNullDouble(String change){
        if (change == null || change.isEmpty()){ // Making sure the current element is not Null or empty, else returning 0
            return 0.00;
        } else {
            return Double.parseDouble(change.replace("%",""));
        }
    }

    private static String checkNullLong(String marketCap){
        if (marketCap == null || marketCap.isEmpty()){
            return "0";
        } else {
            return marketCap;
        }
    }

    private static int checkNullInteger(String volume){
        if (volume == null || volume.isEmpty()){
            return 0;
        } else {
            return Integer.parseInt(volume);
        }
    }

    private static long convertNonNumeric(String nonNumeric) throws NumberFormatException{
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
        System.out.println(stocks);
        System.out.println(stocks.size());
    }

    /**
     * 
     * Advance every stock by one simulated day.
     * 
     */
    public void tick(){
        for (Stock stock: stocks){
            stock.updatePrice(priceModel.nextPrice(stock));
        }
    }

    public Map<String, Double> currentPrices(){
        Map<String, Double> prices = new HashMap<>();
        for (Stock stock: stocks){
            prices.put(stock.getSymbol(), stock.getPrice());
        }
        return prices;
    }

    public void restorePrices(Map<String, Double> prices){
        prices.forEach((symbol, price) -> findStock(symbol).ifPresent(stock -> stock.restorePrice(price)));
    }

    public List<Stock> getStocks(){
        return Collections.unmodifiableList(stocks);
    }
}

