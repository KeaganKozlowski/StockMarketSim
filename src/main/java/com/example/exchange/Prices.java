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

        /** The smallest price step: 1 cent at $1 and above, $0.0001 below $1 (like US exchanges). */
    public static long tickSize(long units) {
        return units >= SCALE ? 100 : 1;
    }

    /** The highest valid price at or below this many dollars. Bids round down. */
    public static long floorToTick(double dollars) {
        // The tiny nudge stops floating-point error moving a price a whole step:
        // 0.0012 * 10_000 is 11.999999999999998, which would otherwise floor to 11
        long units = (long) Math.floor(dollars * SCALE + 1e-6);
        return units - Math.floorMod(units, tickSize(units));
    }

    /** The lowest valid price at or above this many dollars. Asks round up. */
    public static long ceilToTick(double dollars) {
        // Same idea: 0.07 * 10_000 is 700.0000000000001, which would otherwise ceil to 701
        long units = (long) Math.ceil(dollars * SCALE - 1e-6);
        long remainder = Math.floorMod(units, tickSize(units));
        return remainder == 0 ? units : units + tickSize(units) - remainder;
    }
}