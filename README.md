# StockMarketSim

A desktop stock market trading simulator built with Java and JavaFX. Create a profile, trade more than 5,000 real US-listed stocks with virtual money, and watch prices move through a simulated market.

[![Java CI with Gradle](https://github.com/KeaganKozlowski/StockMarketSim/actions/workflows/gradle.yml/badge.svg)](https://github.com/KeaganKozlowski/StockMarketSim/actions/workflows/gradle.yml)
![Java 21](https://img.shields.io/badge/Java-21-orange)
![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)

> **Status: nearly v1.0.** The simulator is fully playable: trading, charts, portfolio tracking and saved profiles all work. See the [Roadmap](#roadmap) for the final release steps and what's planned next.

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
    - [Why a random walk?](#why-a-random-walk)
    - [Planned: LSTM price model](#planned-lstm-price-model)
  - [Market data](#market-data)
  - [Roadmap](#roadmap)
    - [v1.0: the core simulator](#v10-the-core-simulator)
    - [Future](#future)
  - [Contributing](#contributing)
  - [License](#license)
  - [Author](#author)

---

## About

StockMarketSim lets you practise trading without risking real money. Each profile starts with $100,000, can buy and sell stocks from a market of 5,484 real companies, and can track how its portfolio performs as prices move.

Every profile has its **own market**. Prices carry on from where you left off each time you log in, independently of any other profile.

Prices are driven by a pluggable **price model**. The current model is a volatility-scaled random walk, and an LSTM model is planned (see [Price model](#price-model)).

## Features

| Feature | Status |
|---|---|
| 5,484 real stocks loaded from a market data snapshot | ✅ Done |
| Create profiles, with name validation | ✅ Done |
| Simulated price movement (random walk, per-stock volatility) | ✅ Done |
| Searchable, sortable stock table with live prices | ✅ Done |
| Live price chart for the selected stock | ✅ Done |
| Buy and sell, with clear errors for invalid trades | ✅ Done |
| Portfolio view: value chart, holdings, transaction history | ✅ Done |
| Profiles saved between sessions (JSON, autosave) | ✅ Done |
| Each profile has its own persistent market | ✅ Done |
| Dark theme (AtlantaFX) | ✅ Done |
| LSTM price model | 📋 Planned |
| Live market data | 📋 Planned |
| Limit order book and matching engine | 📋 Planned |

✅ Done · 🚧 In progress · 📋 Planned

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

This prints each test's result followed by a summary line. Add `--rerun` to force the tests to run again when nothing has changed.

### Where your data is saved

Profiles are saved as readable JSON files outside the project folder:

```
~/.stockmarketsim/profiles/<profile name>.json
```

Each file holds the profile's cash, holdings, trade history, portfolio value history and its market's current prices. Delete a file to delete that profile.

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

**The build fails after adding a dependency.** Run a clean build with `./gradlew clean build`. In VS Code, run **Java: Reload Projects**. In IntelliJ, use *File → Invalidate Caches* and restart.

## How it works

```mermaid
flowchart TB
    App[MainApp] --> Login[LoginView]
    App --> Trading[TradingView]

    subgraph UI["ui/ — JavaFX screens"]
        Login
        Trading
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
    M --> P{{PriceModel}}
    P -. implements .-> RW[RandomWalkModel]
    P -. planned .-> L[LstmModel]

    U --> T[Transaction]
    PS --> Save[("~/.stockmarketsim/profiles/*.json")]
```

### What happens when you…

- **Launch the app:** `MainApp` parses the CSV on a background thread (so the window never freezes) into a template list of 5,484 stocks. This happens once per launch.
- **Log in:** `ProfileStore` loads your profile from JSON. `MainApp` gives you your own `Market` built from fresh copies of the template stocks, then restores your saved prices, so every profile has an independent market that carries on where it left off.
- **Watch the market:** once a second, `TradingView` calls `market.tick()`. Each stock asks the `PriceModel` for its next price, then the tables, chart and portfolio value redraw.
- **Trade:** `StockDetailPanel` calls `user.buy()` or `user.sell()`. All trading rules live in `User`. A rejected trade throws an exception whose message is shown in the UI, and a successful one is recorded as a `Transaction` and saved immediately.
- **Quit or log out:** your profile and market prices are saved. Saves also happen every 30 ticks as a safety net.

### Classes

**Simulation**

| Class | Responsibility |
|---|---|
| `Market` | Loads stocks from the CSV, looks them up by ticker, and advances them one simulated day per `tick()` |
| `Stock` | One company: current price, opening price (for % change) and recent price history for charts |
| `StockChange` | The stock's historical returns from the CSV, and its daily volatility estimate |
| `PriceModel` | Interface that decides each stock's next price, so models can be swapped without touching anything else |
| `RandomWalkModel` | Current model: a geometric random walk scaled by each stock's volatility |

**Trading**

| Class | Responsibility |
|---|---|
| `User` | Cash, holdings and trade history. Enforces the rules: no overspending, no selling shares you don't own, quantities ≥ 1 |
| `Transaction` | An immutable record of one completed trade |

**Saving**

| Class | Responsibility |
|---|---|
| `ProfileStore` | Saves and loads profiles as versioned JSON. Writes to a temp file first, then swaps it in, so a crash can't corrupt a save |
| `Profile` | A loaded profile: the `User` plus the market prices saved with it |

**UI (`ui/`)**

| Class | Responsibility |
|---|---|
| `LoginView` | Pick a profile or create one (with name validation) |
| `TradingView` | The main screen. Owns the once-a-second ticker, the top bar and autosave, and switches between the trading and portfolio panels |
| `StockTable` | Searchable, sortable list of every stock with live prices |
| `StockDetailPanel` | The selected stock's live chart and buy/sell controls |
| `PortfolioPanel` | Portfolio value chart, holdings and trade history |
| `PriceChart` | Line chart shared by the stock and portfolio views |
| `Columns`, `Format` | Small helpers for table columns and money/percent formatting |

### Project structure

```
src/
├── main/
│   ├── java/com/
│   │   ├── example/
│   │   │   ├── MainApp.java           App entry point: loading, screens, save on quit
│   │   │   ├── Market.java            Stocks + simulation tick
│   │   │   ├── Stock.java             One company's price and history
│   │   │   ├── StockChange.java       Historical returns, volatility estimate
│   │   │   ├── User.java              Cash, holdings, trading rules
│   │   │   ├── Transaction.java       One completed trade
│   │   │   ├── Profile.java           Loaded user + their market prices
│   │   │   ├── ProfileStore.java      JSON save/load
│   │   │   ├── pricemodel/
│   │   │   │   ├── PriceModel.java        Interface for price generation
│   │   │   │   └── RandomWalkModel.java   Volatility-scaled random walk
│   │   │   └── ui/
│   │   │       ├── LoginView.java
│   │   │       ├── TradingView.java
│   │   │       ├── StockTable.java
│   │   │       ├── StockDetailPanel.java
│   │   │       ├── PortfolioPanel.java
│   │   │       ├── PriceChart.java
│   │   │       ├── Columns.java
│   │   │       └── Format.java
│   │   └── scrapper/
│   │       └── FinnhubAPI.java        Not yet used; kept for planned live market data
│   └── resources/history/
│       └── AllStocksHistory.csv       Market data snapshot (5,484 stocks)
└── test/java/com/example/
    ├── UserTest.java                  Buying, selling, portfolio value
    ├── StockTest.java                 % change, copies, restoring prices
    ├── MarketTest.java                Ticks, price save/restore, lookups
    ├── ProfileStoreTest.java          Save/load round trips, old save formats
    └── pricemodel/
        └── RandomWalkModelTest.java   Prices stay positive, seeded runs repeat
```

### Design decisions

- **`PriceModel` interface.** The random walk got a working simulator running quickly. An LSTM model can replace it later with a one-line change in `MainApp`, and tests use one-line lambdas as fake models.
- **Rules in the model, not the UI.** `User` enforces every trading rule and is unit-tested. The UI only displays the outcome.
- **One parse, many markets.** The CSV is parsed once per launch, and each profile gets cheap copies of the stocks, so profiles can't affect each other's prices.
- **Safe, versioned saves.** Writing to a temp file and then moving it means a crash leaves either the old save or the new one, never half of each. The `version` field lets older save files keep loading as the format grows.
- **Responsive UI.** Data loads off the UI thread, and the stock table only redraws the rows on screen, even with 5,484 stocks updating every second.

## Price model

### Why a random walk?

Prices update with a **geometric random walk**: on each tick, a stock moves by a random percentage drawn from a normal distribution.

The size of the moves is scaled by **that stock's own volatility**, estimated from its 1-week, 1-month and 3-month returns. Volatile stocks like NVDA swing more than steady ones. Because the data has period returns rather than daily prices, this estimate is a rough approximation, clamped to between 0.5% and 5% per day.

It's the standard baseline model for stock prices:

- **Prices can't go negative**, because moves are percentages rather than fixed amounts.
- **No built-in trend.** A small correction term (−σ²/2) keeps the expected price flat over time.
- **Simple to test.** With a seeded random number generator, a run gives the same result every time.
- **Quick to build**, so a working simulator could be demoed early.

### Planned: LSTM price model

The next step is an `LstmModel` that implements the same `PriceModel` interface, trained on 5 years of historical price data.

Because of the interface, swapping it in is a one-line change in `MainApp`. The random walk stays as a baseline to compare the LSTM against.

## Market data

The market is loaded from a snapshot of 5,484 US-listed stocks taken on **28 May 2025** (`src/main/resources/history/AllStocksHistory.csv`). For each stock, the snapshot includes:

- symbol, company name and industry
- market cap, price, daily % change, volume and P/E ratio
- % change over 1 week, 1 month, 3 months, 6 months, year to date, 1 year, 3 years and 5 years

<!-- TODO: add the data source -->

## Roadmap

### v1.0: the core simulator

**Phase 0: Builds and runs**
- [x] Fix compile errors
- [x] Add the `PriceModel` interface and `RandomWalkModel`
- [x] Size price moves by per-stock volatility
- [x] Remove unused code
- [x] Use JDK 21 everywhere (Gradle toolchain + CI)

**Phase 1: Trading logic and tests**
- [x] Fix buy/sell rules (prices as `double`, single affordability check, reject quantity ≤ 0)
- [x] Track holdings by ticker symbol
- [x] Portfolio value = cash + holdings at current prices
- [x] `Transaction` record for trade history
- [x] Unit tests: buying, selling, insufficient funds, portfolio value, random walk stays positive

**Phase 2: GUI overhaul**
- [x] AtlantaFX dark theme
- [x] Market data loaded on a background thread
- [x] Login screen with create-profile flow and name validation
- [x] Live top bar: cash and portfolio value
- [x] Searchable, sortable stock table
- [x] Selected-stock panel: live price chart, buy/sell controls
- [x] Portfolio view: value chart, holdings, transaction history

**Phase 3: Saving**
- [x] Save profiles as JSON outside the project folder
- [x] Save after every trade, every 30 ticks, on log out and on quit
- [x] Crash-safe saves (temp file, then atomic move)
- [x] Each profile has its own market, with prices saved and restored
- [x] Versioned save format; older saves still load
- [x] Save/load round-trip tests

**Phase 4: Release**
- [x] Turn CI back on and get it passing
- [x] Remove leftover unused methods
- [ ] Final bug sweep
- [ ] Tag v1.0

### Future

- **LSTM price model** behind the existing `PriceModel` interface
- **Limit order book and matching engine**, with simulated trading agents placing orders
- **Live market data** (Finnhub API)
- **Demo GIF, screenshots and a 2-minute video walkthrough**
- **Settings**: window size, light/dark mode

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