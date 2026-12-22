package com.example.exchange;

/**
 * LIMIT: fill at this price or better, and rest whatever's left in the book.
 * MARKET: fill now at any price, and cancel whatever's left.
 */
public enum OrderType {
    LIMIT, MARKET
}