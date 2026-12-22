package com.example.pricemodel;

import com.example.Stock;

/**
 * Decides a stock's next fundamental value: what it's "really" worth.
 * Since v1.2 this doesn't set the price directly. Agents trade around it,
 * and the price is wherever those trades happen.
 */
public interface PriceModel {
    double nextFundamental(Stock stock);
}