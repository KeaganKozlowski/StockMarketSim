package com.example.pricemodel;

import com.example.Stock;
import java.util.Random;

/**
 * Mean-reverting random walk (an Ornstein–Uhlenbeck process on the log price).
 * Each tick, a stock moves randomly by an amount sized to its own volatility, plus a
 * gentle pull back towards its fair value. Crashes and rallies still happen, but they
 * fade over time instead of compounding forever. One tick = one simulated trading day.
 */
public class RandomWalkModel implements PriceModel {
    private static final double MIN_PRICE = 0.01;

    /** Share of the gap to fair value closed each day. 0.005 means a gap halves in about 139 days. */
    public static final double DEFAULT_REVERSION = 0.005;

    private final Random random;
    private final double reversion;

    public RandomWalkModel() {
        this(new Random(), DEFAULT_REVERSION);
    }

    // Pass in a seeded Random in tests so results are repeatable
    public RandomWalkModel(Random random) {
        this(random, DEFAULT_REVERSION);
    }

    public RandomWalkModel(Random random, double reversion) {
        this.random = random;
        this.reversion = reversion;
    }

    @Override
    public double nextPrice(Stock stock) {
        double sigma = stock.getVolatility();
        // Positive when the price is below fair value, negative when above
        double gap = Math.log(stock.getFairValue() / stock.getPrice());
        double logChange = reversion * gap + sigma * random.nextGaussian();
        double next = stock.getPrice() * Math.exp(logChange);
        return Math.max(next, MIN_PRICE);
    }
}