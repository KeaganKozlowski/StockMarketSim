package com.example.agents;

import com.example.Stock;
import com.example.exchange.Exchange;
import com.example.exchange.Prices;
import com.example.exchange.Side;
import com.example.exchange.TimeInForce;
import java.util.Random;

/**
 * A crowd of ordinary traders. Each day, a few of them guess what the stock is worth
 * (right on average, but often wrong) and place a buy or sell order around their guess.
 * Their trades against the market maker, and each other, are what move the price.
 */
public class NoiseTrader implements Agent {
    public static final String OWNER_PREFIX = "trader-";
    private static final double MARKET_ORDER_CHANCE = 0.3;

    @Override
    public void act(Stock stock, Exchange exchange, Random random) {
        double sigma = stock.getVolatility();
        int orders = 2 + random.nextInt(4);   // 2–5 orders a day

        for (int i = 0; i < orders; i++) {
            String owner = OWNER_PREFIX + random.nextInt(1_000);   // a different person each time
            Side side = random.nextBoolean() ? Side.BUY : Side.SELL;
            double guess = stock.getFundamental() * Math.exp(random.nextGaussian() * sigma);
            double dollars = 1_000 + random.nextDouble() * 9_000;   // $1k–$10k per order
            int quantity = Math.max(1, (int) (dollars / guess));

            if (random.nextDouble() < MARKET_ORDER_CHANCE) {
                exchange.submitMarket(stock.getSymbol(), owner, side, quantity);
            } else {
                long price = side == Side.BUY ? Prices.floorToTick(guess) : Prices.ceilToTick(guess);
                if (price > 0) {
                    exchange.submitLimit(stock.getSymbol(), owner, side, price, quantity, TimeInForce.DAY);
                }
            }
        }
    }
}