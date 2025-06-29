package com.scrapper;

// Internal
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.TimeUnit;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ArrayList;
// External
import io.github.cdimascio.dotenv.Dotenv;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public class FinnhubAPI {
    // Virtual Environment
    private String apiKey;
    private String url;
    private Dotenv dotenv = Dotenv.load();
    // Attributes for data
    private String stockSymbol;
    private List<Object> stockData;

    public FinnhubAPI(String stockSymbol) {
        this.apiKey = dotenv.get("FINNHUB_API_KEY");
        this.url = "https://finnhub.io/api/v1";
        this.stockSymbol = stockSymbol;
    }

    private List<Object> fetchStockQuote() {
        // Declaration to store data
        List<Object> data = new ArrayList<>();
        // Setting up the HTTP client
        HttpClient client = HttpClient.newHttpClient();
        // ObjectMapper for JSON parsing
        ObjectMapper mapper = new ObjectMapper();

        try {
            // Getting Stock quote for stock
            String quoteSymbol = this.stockSymbol;
            String quoteUrl = String.format("%s/quote?symbol=%s&token=%s", this.url, quoteSymbol, this.apiKey);
            HttpRequest quoteRequest = HttpRequest.newBuilder()
                    .uri(URI.create(quoteUrl))
                    .GET()
                    .build();
            HttpResponse<String> quoteResponse = client.send(quoteRequest, HttpResponse.BodyHandlers.ofString());

            if (quoteResponse.statusCode() == 200) { //Check if the request has been properly received
                JsonNode node = mapper.readTree(quoteResponse.body()); // Current stock json
                System.out.println("Current price (c): " + node.get("c").asDouble());
                System.out.println("High price (h)" + node.get("h").asDouble());
                System.out.println("Low price (l)" + node.get("l").asDouble());
                System.out.println("Open price (o)" + node.get("o").asDouble());
                System.out.println("Previous close price (pc)" + node.get("pc").asDouble());
            } else {
                System.err.println("Failed to retrieve quote for " + quoteSymbol);
                System.err.println("Response body" + quoteResponse.body());
            }
        } catch (java.net.ConnectException e) {
            System.err.println("Network connection error: " + e.getMessage());
            System.err.println("Please check your internet connection or the Finnhub API endpoint.");
        } catch (java.io.IOException e) {
            System.err.println("Error reading or parsing JSON response: " + e.getMessage());
            e.printStackTrace();
        } catch (java.lang.InterruptedException e) {
            System.err.println("HTTP request interrupted: " + e.getMessage());
            Thread.currentThread().interrupt(); // Restore the interrupted status
        } catch (Exception e) {
            System.err.println("An unexpected error occurred: " + e.getMessage());
            e.printStackTrace();
        }
        return data;
    }

    public List<Object> getStockData() { //Getter
        this.stockData = fetchStockQuote();
        return this.stockData;
    }

    // Using this for testing purposes
    public static void main(String[] args) {
        FinnhubAPI test1 = new FinnhubAPI("AAPL"); //When it comes to it, I'll actually call the constructor
    }
} // Note implement pojo instead of current list
