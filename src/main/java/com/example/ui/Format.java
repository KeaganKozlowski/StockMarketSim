package com.example.ui;

import java.text.NumberFormat;
import java.util.Locale;

final class Format {
    private static final NumberFormat MONEY = NumberFormat.getCurrencyInstance(Locale.US);

    private Format() {}

    static String money(double value) {
        return MONEY.format(value);
    }

    static String percent(double value) {
        return String.format("%+.2f%%", value);   // e.g. +1.42%
    }

    /** A share price: 2 decimals from $1, and 4 below $1, where prices go down to $0.0001. */
    static String price(double value) {
        return value >= 1 || value == 0 ? money(value) : String.format(Locale.US, "$%.4f", value);
    }

    /** Big amounts made readable: $2.99T, $14.41B, $350.20M, $12.5K. */
    static String compactMoney(double value) {
        return (value < 0 ? "-$" : "$") + compact(Math.abs(value));
    }

    /** Big counts made readable: 1.25M, 830.0K, 412. */
    static String compactNumber(double value) {
        return (value < 0 ? "-" : "") + compact(Math.abs(value));
    }

    private static String compact(double value) {
        if (value >= 1e12) return String.format(Locale.US, "%.2fT", value / 1e12);
        if (value >= 1e9)  return String.format(Locale.US, "%.2fB", value / 1e9);
        if (value >= 1e6)  return String.format(Locale.US, "%.2fM", value / 1e6);
        if (value >= 1e3)  return String.format(Locale.US, "%.1fK", value / 1e3);
        return String.format(Locale.US, "%.0f", value);
    }
}