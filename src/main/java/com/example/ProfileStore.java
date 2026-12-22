package com.example;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

/** Saves each profile as JSON in ~/.stockmarketsim/profiles/<name>.json */
public class ProfileStore {
    private static final int FORMAT_VERSION = 3;
    private static final String EXTENSION = ".json";

    private final Path dir;

    /**
     * Exactly what goes in the file. Separate from User so the file format only changes on purpose.
     * Version 1 had no valueHistory or marketPrices. Version 2 had no fundamentals or openOrders.
     * Missing fields load as null and are defaulted in load(), so older saves still work.
     */
    record ProfileData(int version, String userName, double cash,
                       Map<String, Integer> holdings, List<Transaction> transactions,
                       List<Double> valueHistory, Map<String, Double> marketPrices,
                       Map<String, Double> fundamentals, List<SavedOrder> openOrders) {}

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

    public void save(Profile profile) throws IOException {
        User user = profile.user();
        ProfileData data = new ProfileData(FORMAT_VERSION, user.getUserName(), user.getCash(),
                user.getHoldings(), user.getTransactions(), user.getValueHistory(),
                profile.marketPrices(), profile.fundamentals(), profile.openOrders());
        JsonFiles.writeAtomically(fileFor(user.getUserName()), data);
    }

    /** Shortcut for saving a user with no fundamentals or open orders, e.g. a brand new profile. */
    public void save(User user, Map<String, Double> marketPrices) throws IOException {
        save(new Profile(user, marketPrices, Map.of(), List.of()));
    }

    public Profile load(String name) throws IOException {
        ProfileData data = JsonFiles.MAPPER.readValue(fileFor(name).toFile(), ProfileData.class);
        // Fields missing from older saves come back as null, so default them to empty
        User user = new User(data.userName(), data.cash(),
                Objects.requireNonNullElse(data.holdings(), Map.of()),
                Objects.requireNonNullElse(data.transactions(), List.of()),
                Objects.requireNonNullElse(data.valueHistory(), List.of()));
        return new Profile(user,
                Objects.requireNonNullElse(data.marketPrices(), Map.of()),
                Objects.requireNonNullElse(data.fundamentals(), Map.of()),
                Objects.requireNonNullElse(data.openOrders(), List.of()));
    }

    private Path fileFor(String name) {
        return dir.resolve(name + EXTENSION);
    }
}