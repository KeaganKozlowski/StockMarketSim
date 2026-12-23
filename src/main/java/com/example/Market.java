package com.example;/*

 */
//External Module/Packages and imports
///External
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
///Internal
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.io.FileReader;
import java.io.IOException;
import java.io.Reader;
import java.util.Collections;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.ArrayDeque;

import com.example.pricemodel.*;
import com.example.agents.Agent;
import com.example.agents.MarketMaker;
import com.example.agents.NoiseTrader;
import com.example.exchange.Exchange;
import com.example.exchange.OrderBook;
import com.example.exchange.Prices;
import com.example.exchange.Trade;

//Main Body
public class Market {
    private final ArrayList<Stock> stocks;
    private final Map<String, Stock> bySymbol = new HashMap<>();
    private final PriceModel priceModel;
    private final Exchange exchange = new Exchange();
    private final Agent marketMaker;
    private final List<Agent> traders;
    private final Random random;
    private final Set<String> activeSymbols = new HashSet<>();   // stocks with a full order-book simulation
    private static final int TAPE_SIZE = 50;
    private final Map<String, ArrayDeque<TradePrint>> tapes = new HashMap<>();   // recent trades per stock, newest first
    private long day = 0;                                                         // simulated days since this market opened

    public Market(){
        this(new RandomWalkModel());
    }

    public Market(PriceModel priceModel){
        this(loadStocksFromCSV(), priceModel);
    }

    public Market(List<Stock> stocks, PriceModel priceModel){
        this(stocks, priceModel, new MarketMaker(), List.of(new NoiseTrader()), new Random());
    }

    // Tests pass in their own agents and a seeded Random so runs are repeatable
    public Market(List<Stock> stocks, PriceModel priceModel, Agent marketMaker, List<Agent> traders, Random random){
        this.stocks = new ArrayList<>(stocks);
        this.priceModel = priceModel;
        this.marketMaker = marketMaker;
        this.traders = List.copyOf(traders);
        this.random = random;
        for (Stock stock: stocks){
            bySymbol.put(stock.getSymbol(), stock);
        }
        exchange.addTradeListener(this::onTrade);   // every trade moves that stock's last price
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
                    Stock stock = new Stock(symbol, company, marketCap, price, dailyChange, industry, volume, history);
                    stock.setPeRatio(priceEarnings);   // blank in the CSV for companies without earnings
                    stocks.add(stock);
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

    /**
     * 
     * Advance every stock by one simulated day.
     * 
     */
        /**
     * Advance every stock by one simulated day:
     * 1. yesterday's agent orders expire (your good-till-cancelled orders stay)
     * 2. each stock's fundamental value moves
     * 3. active stocks: the market maker re-quotes and traders place orders, and trades set the price
     *    other stocks: fast path, so the price simply follows the fundamental
     */
    public void tick(){
        day++;
        exchange.expireDayOrders();
        for (Stock stock: stocks){
            stock.updateFundamental(priceModel.nextFundamental(stock));
            if (activeSymbols.contains(stock.getSymbol())){
                marketMaker.act(stock, exchange, random);
                for (Agent trader: traders){
                    trader.act(stock, exchange, random);
                }
                stock.endDay();
            } else {
                stock.updatePrice(stock.getFundamental());
            }
        }
    }

    /**
     * Choose which stocks get a full order-book simulation, e.g. the one you're looking at
     * and the ones you own. A stock that's newly active gets quotes straight away,
     * so there's something to trade against before the next tick.
     */
    public void setActiveSymbols(Collection<String> symbols){
        Set<String> next = new HashSet<>();
        for (String symbol: symbols){
            findStock(symbol).ifPresent(stock -> {
                next.add(symbol);
                if (!activeSymbols.contains(symbol)){
                    marketMaker.act(stock, exchange, random);
                }
            });
        }
        activeSymbols.clear();
        activeSymbols.addAll(next);
    }

    public Set<String> getActiveSymbols(){
        return Collections.unmodifiableSet(activeSymbols);
    }

    public Exchange getExchange(){
        return exchange;
    }

    public OrderBook orderBook(String symbol){
        return exchange.book(symbol);
    }

    private void onTrade(Trade trade){
        double price = Prices.toDollars(trade.price());
        findStock(trade.symbol()).ifPresent(stock -> stock.recordTrade(price, trade.quantity()));

        ArrayDeque<TradePrint> tape = tapes.computeIfAbsent(trade.symbol(), symbol -> new ArrayDeque<>());
        tape.addFirst(new TradePrint(day, price, trade.quantity(), trade.aggressor()));
        if (tape.size() > TAPE_SIZE) {
            tape.removeLast();
        }
    }

    /** The most recent trades in a stock, newest first (up to 50). */
    public List<TradePrint> recentTrades(String symbol){
        ArrayDeque<TradePrint> tape = tapes.get(symbol);
        return tape == null ? List.of() : List.copyOf(tape);
    }

    /** How many simulated days this market has run since it was opened (not saved). */
    public long getDay(){
        return day;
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

    /** Every stock's fundamental value, for saving. */
    public Map<String, Double> currentFundamentals(){
        Map<String, Double> fundamentals = new HashMap<>();
        for (Stock stock: stocks){
            fundamentals.put(stock.getSymbol(), stock.getFundamental());
        }
        return fundamentals;
    }

    /** Put saved fundamentals back. Call after restorePrices, which sets each fundamental to the price. */
    public void restoreFundamentals(Map<String, Double> fundamentals){
        fundamentals.forEach((symbol, value) -> findStock(symbol).ifPresent(stock -> stock.updateFundamental(value)));
    }

    public List<Stock> getStocks(){
        return Collections.unmodifiableList(stocks);
    }
}

