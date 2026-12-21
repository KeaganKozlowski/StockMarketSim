package com.example;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Loads and saves ~/.stockmarketsim/settings.json */
public class SettingsStore {
    private final Path file;

    public SettingsStore() {
        this(Path.of(System.getProperty("user.home"), ".stockmarketsim", "settings.json"));
    }

    // Tests pass in a temporary file so they never touch your real settings
    public SettingsStore(Path file) {
        this.file = file;
    }

    /** Never throws: a missing or broken settings file just means defaults. */
    public Settings load() {
        if (!Files.exists(file)) {
            return Settings.defaults();
        }
        try {
            return JsonFiles.MAPPER.readValue(file.toFile(), Settings.class);
        } catch (IOException e) {
            System.err.println("Couldn't read settings, using defaults: " + e.getMessage());
            return Settings.defaults();
        }
    }

    public void save(Settings settings) throws IOException {
        JsonFiles.writeAtomically(file, settings);
    }
}