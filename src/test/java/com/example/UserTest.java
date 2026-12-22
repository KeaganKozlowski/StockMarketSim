package com.example;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

/** The account itself. The trading rules (buying power, shares available) are tested in BrokerTest. */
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
    void buyFillReducesCashAndAddsShares() {
        user.applyFill("AAPL", Transaction.Side.BUY, 3, 100);

        assertEquals(700, user.getCash(), DELTA);
        assertEquals(3, user.getShares("AAPL"));
    }

    @Test
    void sellFillAddsCashAndRemovesSharesAtTheFillPrice() {
        user.applyFill("AAPL", Transaction.Side.BUY, 3, 100);

        user.applyFill("AAPL", Transaction.Side.SELL, 1, 120);

        assertEquals(820, user.getCash(), DELTA);
        assertEquals(2, user.getShares("AAPL"));
    }

    @Test
    void sellingAllSharesRemovesTheHolding() {
        user.applyFill("AAPL", Transaction.Side.BUY, 2, 100);
        user.applyFill("AAPL", Transaction.Side.SELL, 2, 100);

        assertFalse(user.getHoldings().containsKey("AAPL"));
        assertEquals(1_000, user.getCash(), DELTA);
    }

    @Test
    void portfolioValueUsesCurrentPrices() {
        Market market = new Market(List.of(apple), s -> s.getFundamental());
        user.applyFill("AAPL", Transaction.Side.BUY, 5, 100);   // cash 500, 5 shares at 100
        apple.updatePrice(150);                                 // shares now worth 750

        assertEquals(1_250, user.portfolioValue(market), DELTA);
    }

    @Test
    void fillsAreRecordedInOrderWithTheirPrices() {
        user.applyFill("AAPL", Transaction.Side.BUY, 2, 100);
        user.applyFill("AAPL", Transaction.Side.SELL, 1, 105);

        List<Transaction> history = user.getTransactions();
        assertEquals(2, history.size());
        assertEquals(Transaction.Side.BUY, history.get(0).side());
        assertEquals(Transaction.Side.SELL, history.get(1).side());
        assertEquals(105, history.get(1).price(), DELTA);
    }

    @Test
    void recordingPortfolioValueBuildsHistory() {
        Market market = new Market(List.of(apple), s -> s.getFundamental());
        user.applyFill("AAPL", Transaction.Side.BUY, 5, 100);
        user.recordPortfolioValue(market);   // 500 cash + 5 × 100
        apple.updatePrice(150);
        user.recordPortfolioValue(market);   // 500 cash + 5 × 150

        assertEquals(List.of(1_000.0, 1_250.0), user.getValueHistory());
    }
}