package com.example;

import com.example.exchange.Side;

/**
 * One line of "time and sales": a trade as the public sees it. No names, just when, how much,
 * at what price, and which side was eager enough to cross the spread (the aggressor).
 */
public record TradePrint(long day, double price, int quantity, Side aggressor) {}