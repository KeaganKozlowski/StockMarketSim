package com.example;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import java.util.stream.Stream;

/** Reads and writes profiles. Phase 2 swaps this to JSON in ~/.stockmarketsim. */
public class ProfileStore {
    private static final Path DIR = Paths.get("src/main/resources/users");

    public List<String> listProfiles() {
        if (!Files.isDirectory(DIR)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(DIR)) {
            return files.map(path -> path.getFileName().toString())
                    .filter(name -> name.endsWith(".txt"))
                    .map(name -> name.substring(0, name.length() - 4))
                    .sorted()
                    .toList();
        } catch (IOException e) {
            System.err.println("Couldn't list profiles: " + e.getMessage());
            return List.of();
        }
    }

    public User load(String name) throws IOException {
        List<String> lines = Files.readAllLines(DIR.resolve(name + ".txt"));
        return new User(lines.get(0).trim(), Double.parseDouble(lines.get(1).trim()));
    }

    public boolean exists(String name) {
        return Files.exists(DIR.resolve(name + ".txt"));
    }
}