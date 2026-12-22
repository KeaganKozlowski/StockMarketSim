package com.example.exchange;

/** How long an unfilled limit order stays in the book. */
public enum TimeInForce {
    /** Removed at the end of the simulated day. Used by the agents. */
    DAY,
    /** Stays until it fills or is cancelled. The default for your orders. */
    GTC
}