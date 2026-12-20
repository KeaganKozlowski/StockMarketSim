# StockMarketSim

A desktop stock market trading simulator built with Java and JavaFX. Create a profile, trade more than 5,000 real US-listed stocks with virtual money, and watch prices move through a simulated market.

[![Java CI with Gradle](https://github.com/KeaganKozlowski/StockMarketSim/actions/workflows/gradle.yml/badge.svg)](https://github.com/KeaganKozlowski/StockMarketSim/actions/workflows/gradle.yml)
![Java 21](https://img.shields.io/badge/Java-21-orange)
![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)

> **Status: work in progress.** The core simulation is being rebuilt toward a v1.0 release. See the [Roadmap](#roadmap) for what works today and what's coming next.

---

## Table of contents

- [StockMarketSim](#stockmarketsim)
  - [Table of contents](#table-of-contents)
  - [About](#about)
  - [Features](#features)
  - [Demo](#demo)
  - [Getting started](#getting-started)
    - [Prerequisites](#prerequisites)
    - [Clone and run](#clone-and-run)
    - [Run the tests](#run-the-tests)
    - [Troubleshooting](#troubleshooting)
  - [How it works](#how-it-works)
    - [Project structure](#project-structure)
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

StockMarketSim lets you practise trading without risking real money. Each user has a profile with a starting balance of $100,000, can buy and sell stocks from a market of 5,484 real companies, and can track how their portfolio performs as prices move.

Prices are driven by a pluggable **price model**. The current model is a volatility-scaled random walk, and an LSTM model is planned (see [Price model](#price-model)).

## Features

| Feature | Status |
|---|---|
| Load 5,484 stocks from a market data snapshot | ✅ Done |
| Select an existing profile on launch | ✅ Done |
| Simulated price movement (random walk, per-stock volatility) | 🚧 In progress |
| Create a new profile | 🚧 In progress |
| Buy and sell stocks | 🚧 In progress |
| Portfolio valuation (cash + holdings at current prices) | 🚧 In progress |
| Profiles saved between sessions | 🚧 In progress |
| Searchable stock table | 📋 Planned |
| Price charts | 📋 Planned |
| Transaction history | 📋 Planned |
| LSTM price model | 📋 Planned |
| Live market data | 📋 Planned |

✅ Done · 🚧 In progress · 📋 Planned

## Demo

<!-- TODO: add a GIF of the main trading flow -->
<!-- ![Demo](docs/demo.gif) -->

*Demo GIF and a 2-minute video walkthrough are coming with v1.0.*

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

**The build fails after adding a dependency.** Run a clean build with `./gradlew clean build`. If you're using IntelliJ and it still fails, use *File → Invalidate Caches* and restart.

## How it works

```mermaid
flowchart LR
    UI["MainApp<br/>(JavaFX UI)"] --> M[Market]
    UI --> U["User<br/>(cash, holdings, trades)"]
    M --> S[Stock]
    S --> H["StockChange<br/>(period returns, volatility)"]
    M --> P{{PriceModel}}
    P -. implements .-> RW[RandomWalkModel]
    P -. planned .-> L[LstmModel]
    U --> F[("Profile save files")]
```

- **`Market`** loads every stock from the data snapshot and owns a `PriceModel`. Each call to `tick()` moves the market forward one simulated trading day.
- **`Stock`** holds a company's current price, its recent price history (for charts) and its `StockChange` data.
- **`StockChange`** holds the stock's historical returns (1 week to 5 years) and estimates its daily volatility from them.
- **`PriceModel`** is an interface that decides each stock's next price. `Market` and the UI don't depend on how prices are generated, so models can be swapped.
- **`User`** holds a profile's cash, holdings and transaction history, and handles buy/sell rules.
- **`MainApp`** is the JavaFX entry point. A `Timeline` calls `market.tick()` once per second to keep prices moving.

### Project structure

```
src/main/java/com/example/
├── MainApp.java            JavaFX entry point and UI
├── Market.java             Loads stocks, advances the simulation
├── Stock.java              A single stock and its price history
├── StockChange.java        Historical returns and volatility estimate
├── User.java               Profile, balance, holdings, trades
└── pricemodel/
    ├── PriceModel.java     Interface for price generation
    └── RandomWalkModel.java
src/main/resources/
├── history/                Market data snapshot (CSV)
└── users/                  Profile save files
```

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

Because of the interface, swapping it in is a one-line change in `Market`. The random walk stays as a baseline to compare the LSTM against.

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
- [ ] CI passing --> Do later

**Phase 1: Trading logic and tests**
- [x] Fix buy/sell rules (prices as `double`, single affordability check, reject quantity ≤ 0)
- [x] Track holdings by ticker symbol
- [x] Portfolio value = cash + holdings at current prices
- [x] `Transaction` record for trade history
- [x] Unit tests: buying, selling, insufficient funds, portfolio value, random walk stays positive

**Phase 1.5: Portfolio view**
- [x] Dark theme, a new app structure, background loading, a proper login screen, and a top bar that updates live

**Phase 2: Saving profiles**
- [ ] Save profiles as JSON outside the project folder
- [ ] Save after every trade and on close
- [ ] Create-profile flow with name validation
- [ ] Save/load round-trip test

**Phase 3: Trading UI**
- [x] Searchable stock table
- [x] Portfolio panel (cash, holdings, total value)
- [x] Buy/sell controls
- [x] Transaction history
- [x] Live price chart for the selected stock

**Phase 4: Release**
- [ ] Demo GIF and 2-minute video
- [ ] Tag v1.0

### Future

- **LSTM price model** behind the existing `PriceModel` interface
- **Limit order book and matching engine**, with simulated trading agents placing orders
- **Live market data** (Finnhub API)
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