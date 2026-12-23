package com.example;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import com.example.exchange.Side;
import com.example.exchange.TimeInForce;
import static org.junit.jupiter.api.Assertions.*;

class ProfileStoreTest {
    private static final double DELTA = 1e-9;

    @TempDir
    Path dir;   // JUnit makes a fresh empty folder for each test and deletes it afterwards

    // ---- Saving and loading ----

    @Test
    void savedProfileLoadsBackIdentically() throws IOException {
        ProfileStore store = new ProfileStore(dir);
        User user = new User("alice", 1_000);
        user.applyFill("AAPL", Transaction.Side.BUY, 3, 100);
        user.applyFill("AAPL", Transaction.Side.SELL, 1, 100);
        store.save(user, Map.of());

        User loaded = store.load("alice").user();
        assertEquals("alice", loaded.getUserName());
        assertEquals(user.getCash(), loaded.getCash(), DELTA);
        assertEquals(user.getHoldings(), loaded.getHoldings());
        assertEquals(user.getTransactions(), loaded.getTransactions());   // records compare every field
    }

    @Test
    void marketPricesAndValueHistoryRoundTrip() throws IOException {
        ProfileStore store = new ProfileStore(dir);
        User user = new User("carol", 1_000);
        Market market = new Market(List.of(UserTest.stock("AAPL", 100)), s -> s.getPrice());
        user.recordPortfolioValue(market);
        store.save(user, Map.of("AAPL", 123.45));

        Profile loaded = store.load("carol");
        assertEquals(Map.of("AAPL", 123.45), loaded.marketPrices());
        assertEquals(List.of(1_000.0), loaded.user().getValueHistory());
    }

    @Test
    void newProfileSavesWithEmptyMarket() throws IOException {
        ProfileStore store = new ProfileStore(dir);
        Profile fresh = Profile.newProfile("dave");
        store.save(fresh.user(), fresh.marketPrices());

        Profile loaded = store.load("dave");
        assertEquals(User.STARTING_CASH, loaded.user().getCash(), DELTA);
        assertTrue(loaded.user().getHoldings().isEmpty());
        assertTrue(loaded.marketPrices().isEmpty());
    }

    @Test
    void savingAgainOverwritesWithoutLeavingTempFiles() throws IOException {
        ProfileStore store = new ProfileStore(dir);
        User user = new User("bob", 1_000);
        store.save(user, Map.of());
        user.applyFill("AAPL", Transaction.Side.BUY, 2, 100);
        store.save(user, Map.of());

        assertEquals(800, store.load("bob").user().getCash(), DELTA);
        assertEquals(List.of("bob"), store.listProfiles());
        try (var files = Files.list(dir)) {
            assertTrue(files.noneMatch(path -> path.toString().endsWith(".tmp")));
        }
    }

        @Test
    void fundamentalsAndOpenOrdersRoundTrip() throws IOException {
        ProfileStore store = new ProfileStore(dir);
        SavedOrder order = new SavedOrder("AAPL", Side.BUY, 99.50, 40, TimeInForce.GTC);
        store.save(new Profile(new User("frank", 1_000), Map.of("AAPL", 101.0),
                Map.of("AAPL", 100.25), List.of(order)));

        Profile loaded = store.load("frank");

        assertEquals(Map.of("AAPL", 101.0), loaded.marketPrices());
        assertEquals(Map.of("AAPL", 100.25), loaded.fundamentals());
        assertEquals(List.of(order), loaded.openOrders());
    }

    @Test
    void oldVersion2SaveLoadsWithNoFundamentalsOrOpenOrders() throws IOException {
        Files.writeString(dir.resolve("v2.json"), """
                {"version":2,"userName":"v2","cash":500.0,"holdings":{},"transactions":[],
                 "valueHistory":[500.0],"marketPrices":{"AAPL":101.0}}
                """);

        Profile profile = new ProfileStore(dir).load("v2");

        assertEquals(Map.of("AAPL", 101.0), profile.marketPrices());
        assertTrue(profile.fundamentals().isEmpty());
        assertTrue(profile.openOrders().isEmpty());
    }

    // ---- Older save files ----

    @Test
    void oldVersion1SaveStillLoads() throws IOException {
        Files.writeString(dir.resolve("old.json"), """
                {"version":1,"userName":"old","cash":500.0,"holdings":{"AAPL":2},"transactions":[]}
                """);

        Profile profile = new ProfileStore(dir).load("old");
        assertEquals(500, profile.user().getCash(), DELTA);
        assertEquals(2, profile.user().getShares("AAPL"));
        assertTrue(profile.marketPrices().isEmpty());
        assertTrue(profile.user().getValueHistory().isEmpty());
    }

    // ---- Listing and lookups ----

    @Test
    void listsSavedProfilesAlphabetically() throws IOException {
        ProfileStore store = new ProfileStore(dir);
        store.save(new User("zoe"), Map.of());
        store.save(new User("adam"), Map.of());

        assertEquals(List.of("adam", "zoe"), store.listProfiles());
        assertTrue(store.exists("zoe"));
        assertFalse(store.exists("nobody"));
    }

    @Test
    void ignoresFilesThatArentProfiles() throws IOException {
        ProfileStore store = new ProfileStore(dir);
        store.save(new User("erin"), Map.of());
        Files.writeString(dir.resolve("notes.txt"), "not a profile");

        assertEquals(List.of("erin"), store.listProfiles());
    }

    @Test
    void missingFolderMeansNoProfiles() {
        ProfileStore store = new ProfileStore(dir.resolve("does-not-exist"));
        assertEquals(List.of(), store.listProfiles());
    }

    @Test
    void loadingAMissingProfileThrows() {
        ProfileStore store = new ProfileStore(dir);
        assertThrows(IOException.class, () -> store.load("ghost"));
    }
}