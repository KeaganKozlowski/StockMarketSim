package com.example;

import java.time.Instant;

/** One completed trade. Records are immutable, so history can't be edited after the fact. */
public record Transaction(String symbol, Side side, int quantity, double price, Instant time) {

    public enum Side { BUY, SELL }

    public double total() {
        return quantity * price;
    }
}