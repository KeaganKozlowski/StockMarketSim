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
}