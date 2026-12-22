# StockMarketSim

A desktop stock market trading simulator built with Java and JavaFX. Create a profile, trade more than 5,000 real US-listed stocks with virtual money, and watch prices move through a simulated market.

[![Java CI with Gradle](https://github.com/KeaganKozlowski/StockMarketSim/actions/workflows/gradle.yml/badge.svg)](https://github.com/KeaganKozlowski/StockMarketSim/actions/workflows/gradle.yml)
![Java 21](https://img.shields.io/badge/Java-21-orange)
![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)

> **v1.1 released.** Adds a settings screen (theme, window size, simulation speed up to 10×), more realistic long-running markets, and faster performance in long sessions. See the [Roadmap](#roadmap) for what's coming in v1.2 onwards.

---

## Table of contents

- [StockMarketSim](#stockmarketsim)
  - [Table of contents](#table-of-contents)
  - [About](#about)
  - [Features](#features)
  - [Getting started](#getting-started)
    - [Prerequisites](#prerequisites)
    - [Clone and run](#clone-and-run)
    - [Run the tests](#run-the-tests)
    - [Where your data is saved](#where-your-data-is-saved)
    - [Troubleshooting](#troubleshooting)
  - [How it works](#how-it-works)
    - [What happens when you…](#what-happens-when-you)
    - [Classes](#classes)
    - [Project structure](#project-structure)
    - [Design decisions](#design-decisions)
  - [Price model](#price-model)
    - [Why a mean-reverting random walk?](#why-a-mean-reverting-random-walk)
    - [Planned: LSTM price model](#planned-lstm-price-model)
  - [Market data](#market-data)
  - [Roadmap](#roadmap)
    - [v1.0: the core simulator ✅](#v10-the-core-simulator-)
    - [v1.1: Settings and simulation fixes ✅](#v11-settings-and-simulation-fixes-)
    - [v1.2: Limit order book and matching engine](#v12-limit-order-book-and-matching-engine)
    - [v1.3: LSTM price model](#v13-lstm-price-model)
    - [v1.4: Choose the price model](#v14-choose-the-price-model)
    - [v2.0: Live data and leaderboards](#v20-live-data-and-leaderboards)
  - [Contributing](#contributing)
  - [License](#license)
  - [Author](#author)

---

## About

StockMarketSim lets you practise trading without risking real money. Each profile starts with $100,000, can buy and sell stocks from a market of 5,484 real companies, and can track how its portfolio performs as prices move.

Every profile has its **own market**. Prices carry on from where you left off each time you log in, independently of any other profile.

Prices are driven by a pluggable **price model**. The current model is a mean-reverting random walk, scaled by each stock's own volatility. An LSTM model is planned for v1.3, and v1.4 will let you choose between them (see [Price model](#price-model)).

## Features

| Feature | Status |
|---|---|
| 5,484 real stocks loaded from a market data snapshot | ✅ Done |
| Create profiles, with name validation | ✅ Done |
| Simulated price movement (mean-reverting random walk, per-stock volatility) | ✅ Done |
| Searchable, sortable stock table with live prices | ✅ Done |
| Live price chart for the selected stock | ✅ Done |
| Buy and sell, with clear errors for invalid trades | ✅ Done |
| Portfolio view: value chart, holdings, transaction history | ✅ Done |
| Profiles saved between sessions (JSON, autosave) | ✅ Done |
| Each profile has its own persistent market | ✅ Done |
| Settings: light/dark theme, window size, simulation speed (1×–10×) | ✅ Done |
| Smooth performance in long sessions, even at 10× speed | ✅ Done |
| Limit order book and matching engine | 📋 Planned (v1.2) |
| LSTM price model | 📋 Planned (v1.3) |
| Choose the price model (random walk or LSTM) | 📋 Planned (v1.4) |
| Live market data | 📋 Planned (v2.0) |
| Local leaderboards (random walk and live data) | 📋 Planned (v2.0) |

✅ Done · 📋 Planned

## Getting started

### Prerequisites

- **JDK 21** (for example [Eclipse Temurin](https://adoptium.net/))
- You don't need to install Gradle: the project includes the Gradle wrapper.

### Clone and run

```bash
git clone https://github.com/KeaganKozlowski/StockMarketSim.git
cd StockMarketSim
./gradlew run
```

On Windows, use `gradlew.bat run` instead of `./gradlew run`.

### Run the tests

```bash
./gradlew test
```

This runs all 39 tests, prints each result and finishes with a summary line. Add `--rerun` to force the tests to run again when nothing has changed.

### Where your data is saved

Everything is saved as readable JSON outside the project folder:

```
~/.stockmarketsim/
├── settings.json                  Theme, window size, simulation speed
└── profiles/<profile name>.json   One file per profile
```

Each profile file holds the profile's cash, holdings, trade history, portfolio value history and its market's current prices. Delete a profile's file to delete that profile.

### Troubleshooting

**Gradle can't find JDK 21.** Point `JAVA_HOME` at your JDK 21 install, then run again.

```powershell
# Windows (PowerShell)
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
./gradlew run
```

```bash
# macOS / Linux
export JAVA_HOME=$(/usr/libexec/java_home -v 21)   # macOS
./gradlew run
```

**"Unsupported class file major version 69".** Gradle is running on Java 25, which this Gradle version doesn't support. Point `JAVA_HOME` at JDK 21 as shown above. In VS Code, also set `java.import.gradle.java.home` to your JDK 21 path in `.vscode/settings.json`, then run **Java: Clean Java Language Server Workspace**.

**The window opens at a strange size or in the wrong theme.** Delete `~/.stockmarketsim/settings.json` to go back to the defaults. Your profiles aren't affected.

**The build fails after adding a dependency.** Run a clean build with `./gradlew clean build`. In VS Code, run **Java: Reload Projects**. In IntelliJ, use *File → Invalidate Caches* and restart.

## How it works

```mermaid
flowchart TB
    App[MainApp] --> Login[LoginView]
    App --> Trading[TradingView]
    App --> Dialog[SettingsDialog]
    App --> SS[SettingsStore]

    subgraph UI["ui/ — JavaFX screens"]
        Login
        Trading
        Dialog
        Table[StockTable]
        Detail[StockDetailPanel]
        Portfolio[PortfolioPanel]
    end

    Trading --> Table & Detail & Portfolio
    Trading --> M[Market]
    Trading --> U[User]
    Login --> PS[ProfileStore]
    Trading --> PS

    CSV[("AllStocksHistory.csv")] --> M
    M --> S[Stock] --> SC[StockChange]
    S --> RH[RollingHistory]
    U --> RH
    M --> P{{PriceModel}}
    P -. implements .-> RW[RandomWalkModel]
    P -. planned .-> L[LstmModel]

    U --> T[Transaction]
    PS & SS --> JF[JsonFiles]
    JF --> Save[("~/.stockmarketsim/")]
```

### What happens when you…

- **Launch the app:** `MainApp` loads your settings and applies the theme and window size, then parses the CSV on a background thread (so the window never freezes) into a template list of 5,484 stocks. This happens once per launch.
- **Log in:** `ProfileStore` loads your profile from JSON. `MainApp` gives you your own `Market` built from fresh copies of the template stocks, then restores your saved prices, so every profile has an independent market that carries on where it left off.
- **Watch the market:** `TradingView` calls `market.tick()` once per simulated day: once a second at 1×, up to 10 times a second at 10×. Each stock asks the `PriceModel` for its next price, the tables redraw the rows on screen, and each chart adds a single new point.
- **Trade:** `StockDetailPanel` calls `user.buy()` or `user.sell()`. All trading rules live in `User`. A rejected trade throws an exception whose message is shown in the UI, and a successful one is recorded as a `Transaction` and saved immediately.
- **Change settings:** `SettingsDialog` returns the new `Settings`. `MainApp` swaps the theme instantly, resizes the window, updates the tick speed and saves the settings.
- **Quit or log out:** your profile and market prices are saved, and so are your settings and window size. Profiles also autosave every 30 ticks as a safety net.

### Classes

**Simulation**

| Class | Responsibility |
|---|---|
| `Market` | Loads stocks from the CSV, looks them up by ticker, and advances them one simulated day per `tick()` |
| `Stock` | One company: current price, fair value, opening price (for % change) and recent price history for charts |
| `StockChange` | The stock's historical returns from the CSV, and its daily volatility estimate |
| `PriceModel` | Interface that decides each stock's next price, so models can be swapped without touching anything else |
| `RandomWalkModel` | Current model: a mean-reverting random walk scaled by each stock's volatility |
| `RollingHistory` | Fixed-size ring buffer holding the last 500 prices or portfolio values |

**Trading**

| Class | Responsibility |
|---|---|
| `User` | Cash, holdings, trade history and portfolio value history. Enforces the rules: no overspending, no selling shares you don't own, quantities ≥ 1 |
| `Transaction` | An immutable record of one completed trade |

**Saving**

| Class | Responsibility |
|---|---|
| `ProfileStore` | Saves and loads profiles as versioned JSON |
| `Profile` | A loaded profile: the `User` plus the market prices saved with it |
| `Settings` | App-wide preferences: theme, window size, simulation speed. Fills in defaults for missing or invalid values |
| `SettingsStore` | Saves and loads `settings.json`. A missing or broken file falls back to the defaults |
| `JsonFiles` | Shared JSON setup and crash-safe writing (temp file, then atomic move) |

**UI (`ui/`)**

| Class | Responsibility |
|---|---|
| `LoginView` | Pick a profile or create one (with name validation), or open settings |
| `TradingView` | The main screen. Owns the ticker, the top bar and autosave, and switches between the trading and portfolio panels |
| `StockTable` | Searchable, sortable list of every stock with live prices |
| `StockDetailPanel` | The selected stock's live chart and buy/sell controls |
| `PortfolioPanel` | Portfolio value chart, holdings and trade history, with a back button (or Esc) to return to trading |
| `SettingsDialog` | Theme, window size presets, maximise and simulation speed |
| `PriceChart` | Line chart shared by the stock and portfolio views. Adds one point per tick instead of redrawing |
| `Columns`, `Format` | Small helpers for table columns and money/percent formatting |

### Project structure

```
src/
├── main/
│   ├── java/com/
│   │   ├── example/
│   │   │   ├── MainApp.java           App entry point: loading, screens, settings, save on quit
│   │   │   ├── Market.java            Stocks + simulation tick
│   │   │   ├── Stock.java             One company's price, fair value and history
│   │   │   ├── StockChange.java       Historical returns, volatility estimate
│   │   │   ├── RollingHistory.java    Ring buffer for price and value history
│   │   │   ├── User.java              Cash, holdings, trading rules
│   │   │   ├── Transaction.java       One completed trade
│   │   │   ├── Profile.java           Loaded user + their market prices
│   │   │   ├── ProfileStore.java      Profile save/load
│   │   │   ├── Settings.java          App preferences
│   │   │   ├── SettingsStore.java     Settings save/load
│   │   │   ├── JsonFiles.java         Shared JSON + crash-safe writes
│   │   │   ├── pricemodel/
│   │   │   │   ├── PriceModel.java        Interface for price generation
│   │   │   │   └── RandomWalkModel.java   Mean-reverting random walk
│   │   │   └── ui/
│   │   │       ├── LoginView.java
│   │   │       ├── TradingView.java
│   │   │       ├── StockTable.java
│   │   │       ├── StockDetailPanel.java
│   │   │       ├── PortfolioPanel.java
│   │   │       ├── SettingsDialog.java
│   │   │       ├── PriceChart.java
│   │   │       ├── Columns.java
│   │   │       └── Format.java
│   │   └── scrapper/
│   │       └── FinnhubAPI.java        Not yet used; kept for planned live market data
│   └── resources/history/
│       └── AllStocksHistory.csv       Market data snapshot (5,484 stocks)
└── test/java/com/example/
    ├── UserTest.java                  Buying, selling, portfolio value
    ├── StockTest.java                 % change, copies, fair value, restoring prices
    ├── MarketTest.java                Ticks, price save/restore, lookups
    ├── RollingHistoryTest.java        Ring buffer order, overwriting, clearing
    ├── ProfileStoreTest.java          Save/load round trips, old save formats
    ├── SettingsTest.java              Defaults and validation
    ├── SettingsStoreTest.java         Round trips, missing and corrupt files
    └── pricemodel/
        └── RandomWalkModelTest.java   Prices stay positive, no long-run drift, crashes recover
```

### Design decisions

- **`PriceModel` interface.** The random walk got a working simulator running quickly. An LSTM model can replace it later with a one-line change in `MainApp`, and tests use one-line lambdas as fake models.
- **Rules in the model, not the UI.** `User` enforces every trading rule and is unit-tested. The UI only displays the outcome.
- **Validation in one place.** `Settings` checks its own values in its constructor, so a hand-edited or outdated settings file can never produce invalid settings.
- **One parse, many markets.** The CSV is parsed once per launch, and each profile gets cheap copies of the stocks, so profiles can't affect each other's prices.
- **Safe, versioned saves.** Writing to a temp file and then moving it means a crash leaves either the old save or the new one, never half of each. The `version` field lets older save files keep loading as the format grows.
- **Built for long sessions.** Price and value history live in fixed-size ring buffers (O(1) per tick, no boxing), and charts add one point per tick instead of redrawing 500. The app stays smooth after thousands of simulated days at 10× speed.
- **Responsive UI.** Data loads off the UI thread, and the stock table only redraws the rows on screen, even with 5,484 stocks updating up to 10 times a second.

## Price model

### Why a mean-reverting random walk?

Each tick, a stock moves by a random percentage drawn from a normal distribution, sized by **that stock's own volatility** (estimated from its 1-week, 1-month and 3-month returns, clamped to 0.5%–5% per day). On top of that, there's a gentle pull back towards the stock's **fair value**, its price in the data snapshot. Technically, this is an Ornstein–Uhlenbeck process on the log price.

v1.0 used a plain geometric random walk. Over long sessions it suffered from **volatility drag**: the average price stayed flat, but the typical stock drifted steadily down, and after 2,000 simulated days about 12% of stocks had lost 90% or more and almost never recovered. Mean reversion fixes that:

- **Crashes and rallies still happen.** Over 2,000 days, about a quarter of stocks fall 50% or more at some point, and nearly half rally 50% or more.
- **They don't last forever.** A gap from fair value halves in about 139 days, so crashed stocks recover over time.
- **Prices can't go negative**, because moves are percentages rather than fixed amounts.
- **Simple to test.** With a seeded random number generator, a run gives the same result every time, and a regression test checks the typical stock doesn't drift down.

### Planned: LSTM price model

v1.3 adds an `LstmModel` that implements the same `PriceModel` interface, trained on 5 years of daily price data. The random walk stays as a baseline to compare the LSTM against.

v1.4 then lets you choose which model drives each profile's market. Because both implement `PriceModel`, the rest of the app doesn't need to change.

## Market data

The market is loaded from a snapshot of 5,484 US-listed stocks taken on **28 May 2025** (`src/main/resources/history/AllStocksHistory.csv`). For each stock, the snapshot includes:

- symbol, company name and industry
- market cap, price, daily % change, volume and P/E ratio
- % change over 1 week, 1 month, 3 months, 6 months, year to date, 1 year, 3 years and 5 years

<!-- TODO: add the data source -->

## Roadmap

Versions follow IBM's VRMF scheme (Version.Release.Modification.Fix).

### v1.0: the core simulator ✅

Released. Built in five phases:

- **Phase 0: Builds and runs.** Fixed compile errors, added the `PriceModel` interface and volatility-scaled random walk, JDK 21 everywhere.
- **Phase 1: Trading logic and tests.** Buy/sell rules, holdings by ticker, portfolio valuation, `Transaction` records, unit tests.
- **Phase 2: GUI overhaul.** AtlantaFX dark theme, background loading, login screen, searchable stock table, live charts, buy/sell panel, portfolio view.
- **Phase 3: Saving.** Crash-safe, versioned JSON saves, with each profile keeping its own persistent market.
- **Phase 4: Release.** CI passing on every push, unused code removed, final bug sweep, v1.0 tagged.

### v1.1: Settings and simulation fixes ✅

- [x] Settings screen, opened from the login screen and the top bar
- [x] Window size presets, maximise, and remember the last size
- [x] Light/dark theme, switching instantly
- [x] Simulation speed: 1×, 2×, 5× or 10×
- [x] Settings saved in `~/.stockmarketsim/settings.json`
- [x] Mean-reverting prices: no more stocks stuck at −90% in long sessions
- [x] Ring-buffer history and one-point-per-tick charts: no slowdown after 500 days
- [x] Back to trading button (and Esc) on the portfolio screen

### v1.2: Limit order book and matching engine

- [ ] Limit and market orders
- [ ] Order book per stock, showing bids and asks
- [ ] Matching engine with price-time priority
- [ ] Simulated trading agents placing orders
- [ ] Prices set by trades rather than directly by a model

### v1.3: LSTM price model

- [ ] Dataset: 5 years of daily prices
- [ ] Train an LSTM in Python and export it to ONNX
- [ ] `LstmModel implements PriceModel`, running in Java via ONNX Runtime
- [ ] Compare against the random-walk baseline

### v1.4: Choose the price model

- [ ] Choose the model (random walk or LSTM) when creating a profile
- [ ] Saved with the profile (save format version 3)
- [ ] Older profiles default to the random walk

### v2.0: Live data and leaderboards

- [ ] Live market data (Finnhub API)
- [ ] Two market modes: **Simulated** (each profile's own market) and **Live** (real prices shared by all profiles)
- [ ] **Random walk leaderboard:** ranks profiles that use the random walk model, by % return
- [ ] **Live leaderboard:** ranks profiles trading on live data, by % return
- [ ] Polish and harden v1.1–v1.4
- [ ] Demo GIF, screenshots and 2-minute video

## Contributing

This is mainly a personal project, but issues and suggestions are welcome.

If you'd like to contribute code:

1. Open an issue first to discuss the change.
2. Fork the repo and create a branch: `git checkout -b feature/your-feature`.
3. Make your change, and add tests for any new logic.
4. Check that everything passes: `./gradlew build`.
5. Open a pull request that describes what you changed and why.

## License

Distributed under the GNU General Public License v3.0. See [`LICENSE`](LICENSE) for details.

## Author

**Keagan Kozlowski**. Website: [koz.ski](https://koz.ski) · GitHub: [@KeaganKozlowski](https://github.com/KeaganKozlowski)