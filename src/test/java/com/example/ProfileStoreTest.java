package com.example;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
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
        Stock apple = UserTest.stock("AAPL", 100);
        user.buy(apple, 3);
        user.sell(apple, 1);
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
        user.buy(UserTest.stock("AAPL", 100), 2);
        store.save(user, Map.of());

        assertEquals(800, store.load("bob").user().getCash(), DELTA);
        assertEquals(List.of("bob"), store.listProfiles());
        try (var files = Files.list(dir)) {
            assertTrue(files.noneMatch(path -> path.toString().endsWith(".tmp")));
        }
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