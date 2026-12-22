package com.example.agents;

import com.example.Stock;
import com.example.exchange.Exchange;
import java.util.Random;

/** A simulated trader. Each simulated day, it places its orders for each active stock. */
public interface Agent {
    void act(Stock stock, Exchange exchange, Random random);
}