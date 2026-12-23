package com.example;

import com.example.agents.MarketMaker;
import com.example.agents.NoiseTrader;
import com.example.exchange.Exchange;
import com.example.exchange.OrderResult;
import com.example.exchange.Prices;
import com.example.exchange.Side;
import com.example.exchange.TimeInForce;
import com.example.exchange.Trade;
import com.example.pricemodel.RandomWalkModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class BrokerTest {
    private static final double DELTA = 1e-9;
    private Market market;
    private Exchange exchange;
    private Stock apple;
    private User user;
    private Broker broker;

    /** A quiet market with no agents, so every order in the book is one the test put there. */
    @BeforeEach
    void setUp() {
        apple = UserTest.stock("AAPL", 100);
        market = new Market(List.of(apple), s -> s.getFundamental(),
                (stock, ex, random) -> { }, List.of(), new Random(0));
        exchange = market.getExchange();
        user = new User("test", 10_000);
        broker = new Broker(user, market);
    }

    private void someoneSells(int quantity, double price) {
        exchange.submitLimit("AAPL", "seller", Side.SELL, Prices.fromDollars(price), quantity, TimeInForce.GTC);
    }

    private void someoneBuys(int quantity, double price) {
        exchange.submitLimit("AAPL", "buyer", Side.BUY, Prices.fromDollars(price), quantity, TimeInForce.GTC);
    }

    // ---- Market orders ----

    @Test
    void marketBuyFillsAgainstTheBookAndUpdatesYourAccount() {
        someoneSells(100, 100);

        OrderResult result = broker.buyMarket(apple, 30);

        assertEquals(30, result.filledQuantity());
        assertEquals(30, user.getShares("AAPL"));
        assertEquals(7_000, user.getCash(), DELTA);
        assertEquals(100, user.getTransactions().get(0).price(), DELTA);
        assertEquals(100, apple.getPrice(), DELTA);   // the trade also set the last price
    }

    @Test
    void marketBuyPaysEachLevelsRealPrice() {
        someoneSells(10, 100);
        someoneSells(10, 101);

        broker.buyMarket(apple, 15);

        assertEquals(10_000 - (10 * 100 + 5 * 101), user.getCash(), DELTA);
        assertEquals(101, apple.getPrice(), DELTA);
    }

    @Test
    void marketBuyIsRefusedIfItWouldCostMoreThanYourBuyingPower() {
        someoneSells(1_000, 100);

        assertThrows(IllegalStateException.class, () -> broker.buyMarket(apple, 200));   // $20,000

        assertEquals(10_000, user.getCash(), DELTA);
        assertEquals(0, user.getShares("AAPL"));
        assertEquals(1_000, market.orderBook("AAPL").totalQuantity(Side.SELL));   // nothing traded
    }

    @Test
    void marketOrderWithNobodyOnTheOtherSideIsRefused() {
        assertThrows(IllegalStateException.class, () -> broker.buyMarket(apple, 1));
    }

    @Test
    void youCantSellSharesYouDontHave() {
        someoneBuys(100, 100);

        assertThrows(IllegalStateException.class, () -> broker.sellMarket(apple, 1));
    }

    @Test
    void zeroOrNegativeQuantityIsRejected() {
        someoneSells(100, 100);

        assertThrows(IllegalArgumentException.class, () -> broker.buyMarket(apple, 0));
        assertThrows(IllegalArgumentException.class, () -> broker.buyLimit(apple, -1, 100, TimeInForce.GTC));
    }

    // ---- Limit orders and reservations ----

    @Test
    void restingLimitBuyReservesCash() {
        broker.buyLimit(apple, 50, 100, TimeInForce.GTC);   // nobody selling, so it rests

        assertEquals(10_000, user.getCash(), DELTA);        // nothing spent yet...
        assertEquals(5_000, broker.reservedCash(), DELTA);  // ...but $5,000 is set aside
        assertEquals(5_000, broker.availableCash(), DELTA);
        assertEquals(1, broker.getOpenOrders().size());
    }

    @Test
    void youCantPromiseTheSameCashTwice() {
        broker.buyLimit(apple, 50, 100, TimeInForce.GTC);

        assertThrows(IllegalStateException.class, () -> broker.buyLimit(apple, 60, 100, TimeInForce.GTC));
        someoneSells(100, 101);   // above your $100 bid, so it doesn't fill it
        assertThrows(IllegalStateException.class, () -> broker.buyMarket(apple, 60));   // $6,060 > $5,000 free
    }

    @Test
    void restingBuyFillsWhenASellerArrivesAndTheReservationShrinks() {
        broker.buyLimit(apple, 50, 100, TimeInForce.GTC);

        exchange.submitMarket("AAPL", "seller", Side.SELL, 20);   // someone else sells into your bid

        assertEquals(20, user.getShares("AAPL"));
        assertEquals(8_000, user.getCash(), DELTA);
        assertEquals(3_000, broker.reservedCash(), DELTA);   // 30 left at $100
        assertEquals(5_000, broker.availableCash(), DELTA);  // unchanged: the money was already set aside
    }

    @Test
    void limitBuyThatCrossesFillsAtTheBetterPriceStraightAway() {
        someoneSells(10, 95);

        OrderResult result = broker.buyLimit(apple, 10, 100, TimeInForce.GTC);

        assertFalse(result.resting());
        assertEquals(10_000 - 950, user.getCash(), DELTA);   // paid $95, not your $100 limit
        assertTrue(broker.getOpenOrders().isEmpty());
    }

    @Test
    void cancellingReleasesTheReservation() {
        OrderResult result = broker.buyLimit(apple, 50, 100, TimeInForce.GTC);

        assertTrue(broker.cancel(result.order().id()));

        assertEquals(0, broker.reservedCash(), DELTA);
        assertTrue(broker.getOpenOrders().isEmpty());
        assertTrue(market.orderBook("AAPL").bestBid().isEmpty());
        assertFalse(broker.cancel(result.order().id()));   // can't cancel twice
    }

    @Test
    void restingSellReservesShares() {
        user.applyFill("AAPL", Transaction.Side.BUY, 100, 100);
        someoneBuys(1_000, 90);

        broker.sellLimit(apple, 60, 120, TimeInForce.GTC);

        assertEquals(40, broker.availableShares("AAPL"));
        assertThrows(IllegalStateException.class, () -> broker.sellMarket(apple, 50));
        broker.sellMarket(apple, 40);   // exactly what's free is fine
        assertEquals(60, user.getShares("AAPL"));
    }

    @Test
    void limitPriceMustBeOnAValidTick() {
        assertThrows(IllegalArgumentException.class, () -> broker.buyLimit(apple, 1, 100.005, TimeInForce.GTC));
        assertThrows(IllegalArgumentException.class, () -> broker.buyLimit(apple, 1, 0, TimeInForce.GTC));
        broker.buyLimit(apple, 1, 0.1234, TimeInForce.GTC);   // sub-penny is fine below $1
    }

    @Test
    void yourQuantityAtAPriceAddsUpYourOrdersThere() {
        broker.buyLimit(apple, 20, 99, TimeInForce.GTC);
        broker.buyLimit(apple, 5, 99, TimeInForce.DAY);
        broker.buyLimit(apple, 7, 98, TimeInForce.GTC);
        someoneBuys(100, 99);   // someone else's shares at the same price don't count

        assertEquals(25, broker.yourQuantityAt("AAPL", Side.BUY, Prices.fromDollars(99)));
        assertEquals(7, broker.yourQuantityAt("AAPL", Side.BUY, Prices.fromDollars(98)));
        assertEquals(0, broker.yourQuantityAt("AAPL", Side.SELL, Prices.fromDollars(99)));
    }

    // ---- Self-trade prevention ----

    @Test
    void youCantTradeWithYourOwnOrder() {
        user.applyFill("AAPL", Transaction.Side.BUY, 10, 100);
        broker.sellLimit(apple, 10, 100, TimeInForce.GTC);   // your ask is the only one

        assertThrows(IllegalStateException.class, () -> broker.buyMarket(apple, 5));

        OrderResult result = broker.buyLimit(apple, 5, 101, TimeInForce.GTC);
        assertTrue(result.order().wasSelfTradePrevented());
        assertFalse(result.resting());   // cancelled rather than left crossed against your own ask
        assertEquals(10, user.getShares("AAPL"));
        assertTrue(market.orderBook("AAPL").bestBid().isEmpty());
    }

    // ---- Time in force, saving and restoring ----

    @Test
    void dayOrderExpiresAtTheEndOfTheDayAndReleasesItsCash() {
        broker.buyLimit(apple, 50, 100, TimeInForce.DAY);

        market.tick();

        assertTrue(broker.getOpenOrders().isEmpty());
        assertEquals(10_000, broker.availableCash(), DELTA);
    }

    @Test
    void goodTillCancelledOrderSurvivesManyDays() {
        broker.buyLimit(apple, 50, 90, TimeInForce.GTC);

        for (int day = 0; day < 100; day++) {
            market.tick();
        }

        assertEquals(1, broker.getOpenOrders().size());
        assertEquals(Set.of("AAPL"), broker.symbolsWithOpenOrders());
    }

    @Test
    void onlyGoodTillCancelledOrdersAreSavedWithWhatsLeftToFill() {
        broker.buyLimit(apple, 50, 100, TimeInForce.GTC);
        broker.buyLimit(apple, 10, 99, TimeInForce.DAY);
        exchange.submitMarket("AAPL", "seller", Side.SELL, 20);   // fills 20 of the GTC order

        assertEquals(List.of(new SavedOrder("AAPL", Side.BUY, 100.0, 30, TimeInForce.GTC)), broker.savedOrders());
    }

    @Test
    void restoredOrdersAreBackInTheBookWithTheirReservation() {
        List<SavedOrder> saved = List.of(new SavedOrder("AAPL", Side.BUY, 100.0, 30, TimeInForce.GTC));

        broker.restoreOrders(saved);

        assertEquals(saved, broker.savedOrders());
        assertEquals(3_000, broker.reservedCash(), DELTA);
        assertEquals(Prices.fromDollars(100), market.orderBook("AAPL").bestBid().getAsLong());
    }

    // ---- With real agents ----

    @Test
    void yourRestingOrderFillsWhenTheMarketComesToIt() {
        Stock aapl = new Stock("AAPL", "Apple", 0, 150, 0, "Tech", 0,
                new StockChange(150, 10, 10, 10, 0, 0, 0, 0, 0));   // about 2% daily volatility
        Market live = new Market(List.of(aapl), new RandomWalkModel(new Random(5)),
                new MarketMaker(), List.of(new NoiseTrader()), new Random(6));
        Broker yours = new Broker(new User("test", 100_000), live);
        live.setActiveSymbols(Set.of("AAPL"));
        yours.buyLimit(aapl, 10, 147.00, TimeInForce.GTC);   // 2% below the market

        int days = 0;
        while (yours.getUser().getShares("AAPL") < 10 && days < 500) {
            live.tick();
            days++;
        }

        assertEquals(10, yours.getUser().getShares("AAPL"), "should have filled within 500 days");
        assertTrue(yours.getOpenOrders().isEmpty());
        double paid = yours.getUser().getTransactions().stream().mapToDouble(Transaction::total).sum();
        assertTrue(paid <= 10 * 147.00 + DELTA, "never pays more than the limit, paid " + paid);
    }

    @Test
    void youAreToldWhenARestingOrderFillsButNotForOrdersYouJustPlaced() {
        List<Trade> told = new ArrayList<>();
        broker.addRestingFillListener(told::add);
        someoneSells(10, 100);

        broker.buyMarket(apple, 5);                        // you caused this trade, so you already know
        assertTrue(told.isEmpty());

        broker.buyLimit(apple, 20, 99, TimeInForce.GTC);   // below the $100 ask, so it rests
        exchange.submitMarket("AAPL", "seller", Side.SELL, 8);   // someone sells into your bid

        assertEquals(1, told.size());
        assertEquals(8, told.get(0).quantity());
        assertEquals(Prices.fromDollars(99), told.get(0).price());
    }
}