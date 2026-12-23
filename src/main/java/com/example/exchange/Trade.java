package com.example.exchange;

/**
 * One fill between a buy order and a sell order, always at the resting (maker) order's price.
 * aggressor is the side of the incoming order that caused the trade.
 */
public record Trade(String symbol, long price, int quantity,
                    long buyOrderId, String buyer,
                    long sellOrderId, String seller,
                    Side aggressor) {}