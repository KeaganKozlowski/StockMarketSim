package com.scrapper;

// Libraries to import
/// Internal
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URL;
import java.net.HttpURLConnection;
import java.net.URLConnection;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
/// External

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public class YahooScrapper {
    String stockSymbol;
    List<Object> stockData;

    public static void main(String[] args) {
        String stockSymbol = "AAPL"; // This si just an example one for now, later I'll change it to dynamic input
        List<Object> data = fetchStockData(stockSymbol);
    }

    public YahooScrapper(String stockSymbol) {
        this.stockSymbol = stockSymbol;
        this.stockData = fetchStockData(this.stockSymbol);
    }

    private static List<Object> fetchStockData(String symbol) {
        List<Object> data = new ArrayList<Object>();
        try {
            // Implementing delay before making a request
            TimeUnit.SECONDS.sleep(2);

            String urlString = "https://query1.finance.yahoo.com/v7/finance/quote?symbols=" + symbol;
            URL url = new URL(urlString);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();

            connection.setRequestMethod("GET");
            connection.setRequestProperty("Accept", "application/json");

            // Adding a User-Agent Header to get behind scrapping
            connection.setRequestProperty("User-Agent","Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/123.0.0.0 Safari/537.36");

            // Use try-with-resources for automatic closing of the BufferedReader
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream()))) {

                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }

                // --- Jackson Equivalent for JSON Parsing ---
                ObjectMapper objectMapper = new ObjectMapper();
                // Parse the entire JSON response into a JsonNode tree
                JsonNode rootNode = objectMapper.readTree(response.toString());

                // Navigate the JSON tree to get to the desired stock data
                // Equivalent to Gson's .getAsJsonObject("quoteResponse").getAsJsonArray("result").get(0).getAsJsonObject()
                JsonNode stockDataNode = rootNode
                        .path("quoteResponse") // Use path() for robustness (returns missingNode if not found)
                        .path("result")
                        .get(0); // get(0) for the first element in the array

                // Extract values, checking if nodes exist before getting text/numeric values
                String longName = stockDataNode.path("longName").asText();
                double price = stockDataNode.path("regularMarketPrice").asDouble();
                double change = stockDataNode.path("regularMarketChange").asDouble();
                double percentChange = stockDataNode.path("regularMarketChangePercent").asDouble();

                System.out.printf("Stock: %s (%.2f)\n", longName, price);
                System.out.printf("Change: %.2f (%.2f%%)\n", change, percentChange);

                // Adding values to a list


            } finally {
                if (connection != null) {
                    connection.disconnect(); // Ensure connection is disconnected
                }
            }
        } catch (Exception e) {
            System.err.println("Error fetching stock data: " + e.getMessage());
            e.printStackTrace(); // Print stack trace for more detailed error info
        }
        return data;
    }

    public void showStockData(){

    }
}
