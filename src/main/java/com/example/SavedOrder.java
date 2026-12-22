package com.example;

import com.example.exchange.Side;
import com.example.exchange.TimeInForce;

/** One of your open orders, as written to the save file. Only good-till-cancelled orders are saved. */
public record SavedOrder(String symbol, Side side, double limitPrice, int quantity, TimeInForce timeInForce) {}