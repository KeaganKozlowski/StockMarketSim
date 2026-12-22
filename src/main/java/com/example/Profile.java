package com.example;

import java.util.List;
import java.util.Map;

/**
 * A loaded profile: the user, plus the state of their market when it was last saved
 * (each stock's last price and fundamental value) and their open orders.
 */
public record Profile(User user, Map<String, Double> marketPrices,
                      Map<String, Double> fundamentals, List<SavedOrder> openOrders) {

    public static Profile newProfile(String name) {
        return new Profile(new User(name), Map.of(), Map.of(), List.of());   // empty = start from the CSV
    }
}