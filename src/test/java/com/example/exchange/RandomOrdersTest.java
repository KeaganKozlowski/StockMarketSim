package com.example.exchange;

import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import static org.junit.jupiter.api.Assertions.*;

class RandomOrdersTest {

    @Test
    void bookNeverCrossesAndNoSharesAppearOrVanish() {
        Random random = new Random(2026);   // seeded, so a failure is always reproducible
        Exchange exchange = new Exchange();
        OrderBook book = exchange.book("TEST");
        List<Long> maybeResting = new ArrayList<>();
        long expectedBids = 0;
        long expectedAsks = 0;

        for (int i = 0; i < 10_000; i++) {

            // 1 in 10: cancel an order that might still be resting
            if (!maybeResting.isEmpty() && random.nextInt(10) == 0) {
                long id = maybeResting.remove(random.nextInt(maybeResting.size()));
                Optional<Order> order = book.find(id);
                if (order.isPresent() && exchange.cancel("TEST", id)) {
                    if (order.get().side() == Side.BUY) {
                        expectedBids -= order.get().remaining();
                    } else {
                        expectedAsks -= order.get().remaining();
                    }
                }
                continue;
            }

            Side side = random.nextBoolean() ? Side.BUY : Side.SELL;
            int quantity = 1 + random.nextInt(500);
            OrderResult result;

            if (random.nextInt(5) == 0) {   // 1 in 5 is a market order
                result = exchange.submitMarket("TEST", "trader", side, quantity);
            } else {
                long price = Prices.fromDollars(98 + random.nextInt(401) / 100.0);   // $98.00–$102.00
                result = exchange.submitLimit("TEST", "trader", side, price, quantity, TimeInForce.GTC);
                for (Trade trade : result.trades()) {
                    assertTrue(side == Side.BUY ? trade.price() <= price : trade.price() >= price,
                            "trade outside the limit price at order " + i);
                }
            }

            // Every share of the order is filled, resting or cancelled: never more, never less
            int traded = result.trades().stream().mapToInt(Trade::quantity).sum();
            assertEquals(traded, result.filledQuantity());
            assertEquals(quantity, traded + result.order().remaining());

            // Shares traded came off the other side of the book; anything resting was added to this side
            for (Trade trade : result.trades()) {
                if (side == Side.BUY) {
                    expectedAsks -= trade.quantity();
                } else {
                    expectedBids -= trade.quantity();
                }
            }
            if (result.resting()) {
                maybeResting.add(result.order().id());
                if (side == Side.BUY) {
                    expectedBids += result.order().remaining();
                } else {
                    expectedAsks += result.order().remaining();
                }
            }

            // The invariants
            if (book.bestBid().isPresent() && book.bestAsk().isPresent()) {
                assertTrue(book.bestBid().getAsLong() < book.bestAsk().getAsLong(),
                        "crossed or locked book after order " + i);
            }
            assertEquals(expectedBids, book.totalQuantity(Side.BUY), "bids out of balance after order " + i);
            assertEquals(expectedAsks, book.totalQuantity(Side.SELL), "asks out of balance after order " + i);
        }
    }
}