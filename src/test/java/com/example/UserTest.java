package com.example;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class UserTest {
    private static final double DELTA = 1e-9;
    private User user;
    private Stock apple;

    static Stock stock(String symbol, double price) {
        StockChange noHistory = new StockChange(price, 0, 0, 0, 0, 0, 0, 0, 0);
        return new Stock(symbol, symbol + " Inc", 0, price, 0, "Test", 0, noHistory);
    }

    @BeforeEach
    void setUp() {
        user = new User("test", 1_000);
        apple = stock("AAPL", 100);
    }

    @Test
    void buyingReducesCashAndAddsShares() {
        user.buy(apple, 3);
        assertEquals(700, user.getCash(), DELTA);
        assertEquals(3, user.getShares("AAPL"));
    }

    @Test
    void buyingMoreThanYouCanAffordThrowsAndChangesNothing() {
        assertThrows(IllegalStateException.class, () -> user.buy(apple, 11));
        assertEquals(1_000, user.getCash(), DELTA);
        assertEquals(0, user.getShares("AAPL"));
        assertTrue(user.getTransactions().isEmpty());
    }

    @Test
    void sellingMoreThanYouOwnThrows() {
        user.buy(apple, 2);
        assertThrows(IllegalStateException.class, () -> user.sell(apple, 3));
        assertEquals(2, user.getShares("AAPL"));
    }

    @Test
    void sellingAllSharesRemovesTheHolding() {
        user.buy(apple, 2);
        user.sell(apple, 2);
        assertFalse(user.getHoldings().containsKey("AAPL"));
        assertEquals(1_000, user.getCash(), DELTA);
    }

    @Test
    void zeroOrNegativeQuantityIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> user.buy(apple, 0));
        assertThrows(IllegalArgumentException.class, () -> user.sell(apple, -1));
    }

    @Test
    void portfolioValueUsesCurrentPrices() {
        Market market = new Market(List.of(apple), s -> s.getPrice());
        user.buy(apple, 5);          // cash 500, 5 shares at 100
        apple.updatePrice(150);      // shares now worth 750
        assertEquals(1_250, user.portfolioValue(market), DELTA);
    }

    @Test
    void tradesAreRecordedInOrder() {
        user.buy(apple, 2);
        user.sell(apple, 1);
        List<Transaction> history = user.getTransactions();
        assertEquals(2, history.size());
        assertEquals(Transaction.Side.BUY, history.get(0).side());
        assertEquals(Transaction.Side.SELL, history.get(1).side());
    }

    @Test
    void recordingPortfolioValueBuildsHistory() {
    Market market = new Market(List.of(apple), s -> s.getPrice());
    user.buy(apple, 5);
    user.recordPortfolioValue(market);   // 500 cash + 5 × 100
    apple.updatePrice(150);
    user.recordPortfolioValue(market);   // 500 cash + 5 × 150
    assertEquals(List.of(1_000.0, 1_250.0), user.getValueHistory());
}
}