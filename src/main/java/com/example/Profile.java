package com.example;

import java.util.Map;

/** A loaded profile: the user plus the prices their market had when last saved. */
public record Profile(User user, Map<String, Double> marketPrices) {

    public static Profile newProfile(String name) {
        return new Profile(new User(name), Map.of());   // empty prices = start from the CSV
    }
}