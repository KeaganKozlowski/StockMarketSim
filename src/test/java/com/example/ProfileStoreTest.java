package com.example;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ProfileStoreTest {
    @TempDir
    Path dir;   // JUnit makes a fresh empty folder for each test and deletes it afterwards

    @Test
    void savedProfileLoadsBackIdentically() throws IOException {
        ProfileStore store = new ProfileStore(dir);
        User user = new User("alice", 1_000);
        Stock apple = UserTest.stock("AAPL", 100);
        user.buy(apple, 3);
        user.sell(apple, 1);
        store.save(user);

        User loaded = store.load("alice");
        assertEquals("alice", loaded.getUserName());
        assertEquals(user.getCash(), loaded.getCash());
        assertEquals(user.getHoldings(), loaded.getHoldings());
        assertEquals(user.getTransactions(), loaded.getTransactions());
    }

    @Test
    void listsSavedProfilesAlphabetically() throws IOException {
        ProfileStore store = new ProfileStore(dir);
        store.save(new User("zoe"));
        store.save(new User("adam"));
        assertEquals(List.of("adam", "zoe"), store.listProfiles());
        assertTrue(store.exists("zoe"));
        assertFalse(store.exists("nobody"));
    }

    @Test
    void savingAgainOverwritesWithoutLeavingTempFiles() throws IOException {
        ProfileStore store = new ProfileStore(dir);
        User user = new User("bob", 1_000);
        store.save(user);
        user.buy(UserTest.stock("AAPL", 100), 2);
        store.save(user);

        assertEquals(800, store.load("bob").getCash(), 1e-9);
        assertEquals(List.of("bob"), store.listProfiles());
    }

    @Test
    void missingFolderMeansNoProfiles() {
        ProfileStore store = new ProfileStore(dir.resolve("does-not-exist"));
        assertEquals(List.of(), store.listProfiles());
    }
}