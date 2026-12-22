package com.example.exchange;

/**
 * Prices are stored as whole numbers of $0.0001, so they're exact: no floating-point drift,
 * and the same price is always the same map key. $101.50 is stored as 1_015_000.
 * Sub-penny precision matters because hundreds of stocks trade below $1.
 */
public final class Prices {
    public static final long SCALE = 10_000;

    private Prices() {}

    public static long fromDollars(double dollars) {
        return Math.round(dollars * SCALE);
    }

    public static double toDollars(long units) {
        return units / (double) SCALE;
    }
}