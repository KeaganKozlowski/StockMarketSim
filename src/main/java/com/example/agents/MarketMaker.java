package com.example.agents;

import com.example.Stock;
import com.example.exchange.Exchange;
import com.example.exchange.Prices;
import com.example.exchange.Side;
import com.example.exchange.TimeInForce;
import java.util.Random;

/**
 * Keeps the market liquid: every day it posts a ladder of bids below, and asks above,
 * its estimate of what the stock is worth. Its orders are DAY orders, so yesterday's
 * quotes expire and it posts fresh ones around the new fundamental.
 */
public class MarketMaker implements Agent {
    public static final String OWNER = "market-maker";
    static final int LEVELS = 5;
    private static final double DOLLARS_PER_LEVEL = 20_000;

    @Override
    public void act(Stock stock, Exchange exchange, Random random) {
        double sigma = stock.getVolatility();
        // Its estimate is close to the fundamental, but not perfect
        double estimate = stock.getFundamental() * Math.exp(random.nextGaussian() * sigma * 0.2);
        // Riskier stocks get wider spreads: 10% of a typical day's move, and never under 0.05%
        double halfSpread = estimate * Math.max(0.0005, sigma * 0.1);
        int baseSize = Math.max(1, (int) Math.round(DOLLARS_PER_LEVEL / estimate));

        for (int level = 0; level < LEVELS; level++) {
            double offset = halfSpread * (level + 1);
            int size = baseSize * (level + 2) / 2;   // deeper levels are bigger: 1×, 1.5×, 2×, 2.5×, 3×
            long bid = Prices.floorToTick(estimate - offset);
            long ask = Prices.ceilToTick(estimate + offset);
            if (bid > 0) {
                exchange.submitLimit(stock.getSymbol(), OWNER, Side.BUY, bid, size, TimeInForce.DAY);
            }
            exchange.submitLimit(stock.getSymbol(), OWNER, Side.SELL, ask, size, TimeInForce.DAY);
        }
    }
}