package com.scrapper;

import io.github.cdimascio.dotenv.Dotenv;

public class FinnhubAPI {
    // Virtual Environment
    String apiKey;
    Dotenv dotenv = Dotenv.load();
    // Attributes for data
    public FinnhubAPI() {
        apiKey = dotenv.get("FINNHUB_API_KEY");
    }
}
