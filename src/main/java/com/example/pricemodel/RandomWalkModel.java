package com.example.pricemodel;

import com.example.Stock;
import java.util.Random;

/**
 * 
 * Geometric random walk -> each tick the price moves by a random percentage,
 * sized by own stock's volatility. One tick = one simulated trading day.
 * 
 */

public class RandomWalkModel implements PriceModel{
    private static final double MIN_PRICE = 0.01;
    private final Random random;

    public RandomWalkModel(){
        this(new Random());
    }

    // Passing in a seeded Random in tests so results are repeatable
    public RandomWalkModel(Random random){
        this.random = random;
    }

    @Override
    public double nextPrice(Stock stock){
        double sigma = stock.getVolatility();
        // Subtracting sigma^2/2 stops exp() from nudging prices upward on average
        double shock = random.nextGaussian() * sigma - (sigma * sigma) / 2;
        double next = stock.getPrice() * Math.exp(shock);
        return Math.max(next, MIN_PRICE);
    }
}
