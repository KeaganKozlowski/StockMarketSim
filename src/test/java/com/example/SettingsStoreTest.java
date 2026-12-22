package com.example;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class SettingsStoreTest {
    @TempDir
    Path dir;

    @Test
    void missingFileGivesDefaults() {
        SettingsStore store = new SettingsStore(dir.resolve("settings.json"));
        assertEquals(Settings.defaults(), store.load());
    }

    @Test
    void savedSettingsLoadBackIdentically() throws IOException {
        SettingsStore store = new SettingsStore(dir.resolve("settings.json"));
        Settings settings = new Settings(Settings.Theme.LIGHT, 1600, 1000, true, Settings.Speed.X5);

        store.save(settings);

        assertEquals(settings, store.load());
    }

    @Test
    void corruptFileGivesDefaultsInsteadOfCrashing() throws IOException {
        Path file = dir.resolve("settings.json");
        Files.writeString(file, "{ this is not json");

        assertEquals(Settings.defaults(), new SettingsStore(file).load());
    }

    @Test
    void olderFileWithoutSpeedStillLoads() throws IOException {
        Path file = dir.resolve("settings.json");
        Files.writeString(file, """
                {"theme":"LIGHT","windowWidth":1600.0,"windowHeight":1000.0,"maximised":false}
                """);

        Settings loaded = new SettingsStore(file).load();
        assertEquals(Settings.Theme.LIGHT, loaded.theme());
        assertEquals(Settings.Speed.X1, loaded.speed());   // missing field got the default
    }

    @Test
    void saveCreatesMissingFolders() throws IOException {
        Path file = dir.resolve("nested/folder/settings.json");

        new SettingsStore(file).save(Settings.defaults());

        assertTrue(Files.exists(file));
    }
}