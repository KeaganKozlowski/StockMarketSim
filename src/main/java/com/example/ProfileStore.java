package com.example;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

/** Saves each profile as JSON in ~/.stockmarketsim/profiles/<name>.json */
public class ProfileStore {
    private static final int FORMAT_VERSION = 2;
    private static final String EXTENSION = ".json";

    private final Path dir;
    private final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)   // readable dates
            .enable(SerializationFeature.INDENT_OUTPUT);               // readable file

    /**
     * Exactly what goes in the file. Separate from User so the file format only changes on purpose.
     * Version 1 had no valueHistory or marketPrices; those load as null and are defaulted in load().
     */
    record ProfileData(int version, String userName, double cash,
                       Map<String, Integer> holdings, List<Transaction> transactions,
                       List<Double> valueHistory, Map<String, Double> marketPrices) {}

    public ProfileStore() {
        this(Path.of(System.getProperty("user.home"), ".stockmarketsim", "profiles"));
    }

    // Tests pass in a temporary folder so they never touch your real saves
    public ProfileStore(Path dir) {
        this.dir = dir;
    }

    public List<String> listProfiles() {
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(dir)) {
            return files.map(path -> path.getFileName().toString())
                    .filter(name -> name.endsWith(EXTENSION))
                    .map(name -> name.substring(0, name.length() - EXTENSION.length()))
                    .sorted()
                    .toList();
        } catch (IOException e) {
            System.err.println("Couldn't list profiles: " + e.getMessage());
            return List.of();
        }
    }

    public boolean exists(String name) {
        return Files.exists(fileFor(name));
    }

    public void save(User user, Map<String, Double> marketPrices) throws IOException {
        Files.createDirectories(dir);
        ProfileData data = new ProfileData(FORMAT_VERSION, user.getUserName(), user.getCash(),
                user.getHoldings(), user.getTransactions(), user.getValueHistory(), marketPrices);

        // Write to a temp file, then swap it in. If the app dies mid-write,
        // the previous save is still intact instead of half-written.
        Path target = fileFor(user.getUserName());
        Path temp = dir.resolve(user.getUserName() + EXTENSION + ".tmp");
        mapper.writeValue(temp.toFile(), data);
        Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    public Profile load(String name) throws IOException {
        ProfileData data = mapper.readValue(fileFor(name).toFile(), ProfileData.class);
        // Fields missing from older (version 1) saves come back as null, so default them to empty
        User user = new User(data.userName(), data.cash(),
                Objects.requireNonNullElse(data.holdings(), Map.of()),
                Objects.requireNonNullElse(data.transactions(), List.of()),
                Objects.requireNonNullElse(data.valueHistory(), List.of()));
        return new Profile(user, Objects.requireNonNullElse(data.marketPrices(), Map.of()));
    }

    private Path fileFor(String name) {
        return dir.resolve(name + EXTENSION);
    }
}