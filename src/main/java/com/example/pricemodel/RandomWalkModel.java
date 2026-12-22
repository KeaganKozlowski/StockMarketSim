package com.example.pricemodel;

import com.example.Stock;
import java.util.Random;

/**
 * Mean-reverting random walk (an Ornstein–Uhlenbeck process on the log of the fundamental).
 * Each day, a stock's fundamental value moves randomly by an amount sized to its own volatility,
 * plus a gentle pull back towards its anchor price (the CSV snapshot). Crashes and rallies still
 * happen, but they fade over time instead of compounding forever. One tick = one simulated day.
 */
public class RandomWalkModel implements PriceModel {
    private static final double MIN_PRICE = 0.01;

    /** Share of the gap to the anchor price closed each day. 0.005 means a gap halves in about 139 days. */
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
    public double nextFundamental(Stock stock) {
        double sigma = stock.getVolatility();
        double fundamental = stock.getFundamental();
        // Positive when the fundamental is below the anchor price, negative when above
        double gap = Math.log(stock.getAnchorPrice() / fundamental);
        double logChange = reversion * gap + sigma * random.nextGaussian();
        double next = fundamental * Math.exp(logChange);
        return Math.max(next, MIN_PRICE);
    }
}