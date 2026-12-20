package com.example.pricemodel;

import com.example.Stock;

public interface PriceModel {
    double nextPrice(Stock stock);
}
