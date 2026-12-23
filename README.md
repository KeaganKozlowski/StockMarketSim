# StockMarketSim

A desktop stock market trading simulator built with Java and JavaFX. Create a profile, trade more than 5,000 real US-listed stocks with virtual money, and watch prices form in a simulated market with a real order book and matching engine.

[![Java CI with Gradle](https://github.com/KeaganKozlowski/StockMarketSim/actions/workflows/gradle.yml/badge.svg)](https://github.com/KeaganKozlowski/StockMarketSim/actions/workflows/gradle.yml)
![Java 21](https://img.shields.io/badge/Java-21-orange)
![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)

> **v1.2 released.** Every stock now has a limit order book with a price-time priority matching engine. Prices are set by trades between you, a market maker and simulated traders. Adds market and limit orders, open orders, a live Level 2 order book, time and sales, and a stats tab. See the [Roadmap](#roadmap) for what's next.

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
  - [How trading works](#how-trading-works)
    - [The order book](#the-order-book)
    - [Matching: price-time priority](#matching-price-time-priority)
    - [Who you're trading with](#who-youre-trading-with)
    - [Your orders](#your-orders)
  - [How it works](#how-it-works)
    - [What happens when you…](#what-happens-when-you)
    - [Classes](#classes)
    - [Project structure](#project-structure)
    - [Design decisions](#design-decisions)
  - [Price model](#price-model)
    - [Three prices per stock](#three-prices-per-stock)
    - [Why a mean-reverting random walk?](#why-a-mean-reverting-random-walk)
    - [Planned: LSTM price model](#planned-lstm-price-model)
  - [Market data](#market-data)
  - [Roadmap](#roadmap)
    - [v1.0: the core simulator ✅](#v10-the-core-simulator-)
    - [v1.1: Settings and simulation fixes ✅](#v11-settings-and-simulation-fixes-)
    - [v1.2: Limit order book and matching engine ✅](#v12-limit-order-book-and-matching-engine-)
    - [v1.3: LSTM price model](#v13-lstm-price-model)
    - [v1.4: Choose the price model](#v14-choose-the-price-model)
    - [v2.0: Live data and leaderboards](#v20-live-data-and-leaderboards)
  - [Contributing](#contributing)
  - [License](#license)
  - [Author](#author)

---

## About

StockMarketSim lets you practise trading without risking real money. Each profile starts with $100,000, can trade a market of 5,484 real companies, and can track how its portfolio performs as prices move.

Since v1.2, prices aren't set directly. Each stock has an **order book**, and a **matching engine** pairs buyers with sellers using price-time priority, just like a real exchange. You trade alongside a **market maker** and a crowd of **simulated traders**, and a stock's price is simply wherever the last trade happened.

Every profile has its **own market**. Prices, and your open orders, carry on from where you left off each time you log in.

## Features

| Feature | Status |
|---|---|
| 5,484 real stocks loaded from a market data snapshot | ✅ Done |
| Create profiles, with name validation | ✅ Done |
| Limit order book per stock, with a price-time priority matching engine | ✅ Done |
| Simulated market maker and traders, so prices come from real trades | ✅ Done |
| Market and limit orders; limit orders good until cancelled or for the day | ✅ Done |
| Open orders with partial fills and cancel, kept between sessions | ✅ Done |
| Reserved cash and shares for open orders, and self-trade prevention | ✅ Done |
| Live Level 2 order book, time and sales, and a stats tab (market cap, P/E, 52-week range) | ✅ Done |
| Searchable, sortable stock table and live price charts | ✅ Done |
| Portfolio view: value chart, holdings, open orders, transaction history | ✅ Done |
| Profiles saved between sessions (versioned JSON, autosave) | ✅ Done |
| Each profile has its own persistent market | ✅ Done |
| Settings: light/dark theme, window size, simulation speed (1×–10×), pause | ✅ Done |
| Smooth performance in long sessions, even at 10× speed | ✅ Done |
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

This runs all 100 tests, prints each result and finishes with a summary line. Add `--rerun` to force the tests to run again when nothing has changed.

### Where your data is saved

Everything is saved as readable JSON outside the project folder:

```
~/.stockmarketsim/
├── settings.json                  Theme, window size, simulation speed
└── profiles/<profile name>.json   One file per profile
```

Each profile file holds the profile's cash, holdings, trade history, portfolio value history, your good-till-cancelled open orders, and its market's state (each stock's last price and fundamental value). Delete a profile's file to delete that profile.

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

## How trading works

### The order book

Each stock has an order book with two sides: **bids** (people wanting to buy) sorted highest first, and **asks** (people wanting to sell) sorted lowest first. The gap between the best bid and the best ask is the **spread**. The **Order book** tab beside each chart shows the top 5 price levels on each side, live, with your own shares marked.

```
            ASKS (sellers)
  $101.50   200
  $101.00   150        ← best ask
  ─────────────────    spread $0.50
  $100.50   300        ← best bid
  $100.00   100
            BIDS (buyers)
```

### Matching: price-time priority

When an order arrives, the matching engine checks whether it **crosses** the other side, meaning a buy priced at or above the best ask, or a sell at or below the best bid. If it does, they trade:

1. **Better price first.** A seller at $101.00 trades before one at $101.50.
2. **At the same price, earlier first.** Each price level is a first-in, first-out queue.
3. **Trades happen at the resting order's price.** If you'll pay up to $101.50 and the best seller asks $101.00, you pay $101.00.

A large order can **walk the book**, filling at several price levels. Whatever's left of a **limit order** rests in the book; whatever's left of a **market order** is cancelled. After every order, the best bid is strictly below the best ask. A property-based test checks this, and that no shares are ever created or lost, across 10,000 random orders.

### Who you're trading with

Each stock has a hidden **fundamental value** that the price model moves every simulated day. Two kinds of simulated trader trade around it:

- **A market maker** posts a ladder of bids and asks on both sides of its estimate of the fundamental, with wider spreads for riskier stocks. This means there's always something to trade against.
- **Noise traders**, a crowd of ordinary traders, each guess what the stock is worth (right on average, often wrong) and send a few market and limit orders a day.

Their trades, and yours, set the price. To stay fast, the full order-book simulation runs only for **active stocks**: the one you're looking at, the ones you own, and the ones you have orders on. Every other stock's price follows its fundamental directly, which looks the same statistically and costs a fraction of the CPU.

### Your orders

- **Market orders** fill straight away at the best prices available. The broker works out the exact cost first and refuses an order you can't afford.
- **Limit orders** fill at your price or better. Whatever doesn't fill straight away waits in the book, either **until cancelled** or **for today only**, and shows under **Portfolio → Open orders**, where you can cancel it.
- **Reserved cash and shares.** An open buy order sets aside its cash, and an open sell order sets aside its shares, so the same money or shares can't be promised twice. The top bar shows how much cash is free.
- **Self-trade prevention.** You can never trade with your own order. The rest of an order that would has been cancelled, as real exchanges do.
- **Fills while you're away.** If one of your resting orders fills during the simulation, you get a notice, and your profile is saved straight away.
- **Pause** freezes the market so you can study the book. You can still place and cancel orders while it's paused.

## How it works

```mermaid
flowchart TB
    subgraph UI["ui/ — JavaFX screens"]
        Login[LoginView]
        Trading[TradingView]
        Dialog[SettingsDialog]
        Table[StockTable]
        Detail[StockDetailPanel]
        Info[StockInfoPanel]
        Portfolio[PortfolioPanel]
    end

    subgraph EX["exchange/"]
        X[Exchange] --> OB[OrderBook]
        X --> ME[MatchingEngine]
    end

    subgraph AG["agents/"]
        MM[MarketMaker]
        NT[NoiseTrader]
    end

    App[MainApp] --> Login & Trading & Dialog
    App --> SS[SettingsStore]
    Trading --> Table & Detail & Portfolio
    Detail --> Info
    Trading --> B[Broker]
    B --> U[User]
    B --> X
    Trading --> M[Market]
    Login --> PS[ProfileStore]
    Trading --> PS

    CSV[("AllStocksHistory.csv")] --> M
    M --> S[Stock]
    M --> X
    M --> P{{PriceModel}}
    P -. implements .-> RW[RandomWalkModel]
    P -. planned .-> L[LstmModel]
    M --> MM & NT
    MM & NT --> X

    PS & SS --> JF[JsonFiles]
    JF --> Save[("~/.stockmarketsim/")]
```

### What happens when you…

- **Launch the app:** `MainApp` loads your settings, applies the theme and window size, and parses the CSV on a background thread (so the window never freezes) into a template list of 5,484 stocks.
- **Log in:** `ProfileStore` loads your profile. `MainApp` builds your own `Market` from fresh copies of the template stocks, restores your saved prices and fundamentals, and the `Broker` puts your saved open orders back in the book.
- **Watch the market:** each simulated day, `Market.tick()` expires yesterday's agent orders, moves every stock's fundamental, and lets the market maker and traders trade active stocks. Each trade updates the last price and the tape. The screen then redraws: the table's visible rows, one new chart point, and the visible info tab.
- **Trade:** `StockDetailPanel` sends your order through the `Broker`, which checks buying power and shares, submits it to the `Exchange`, and applies each fill to your `User` account as the exchange reports it. You see exactly what filled, at what average price, and what's waiting or cancelled.
- **Quit or log out:** your profile, market state, open orders and settings are saved. Profiles also save every 30 days, and straight away whenever a resting order fills.

### Classes

**Exchange (`exchange/`)**

| Class | Responsibility |
|---|---|
| `Exchange` | Every stock's order book, order ids, day-order expiry, and telling listeners about trades |
| `OrderBook` | One stock's resting orders: sorted price levels of FIFO queues, cancels, depth snapshots, and exact market-order estimates |
| `MatchingEngine` | Price-time priority matching, trades at the resting price, self-trade prevention. Stateless |
| `Order`, `Trade`, `OrderResult` | An order (only the engine can fill it), one fill, and what happened to a submitted order |
| `Prices` | Exact prices in whole units of $0.0001, and tick sizes: 1 cent from $1, $0.0001 below |
| `Side`, `OrderType`, `TimeInForce` | Buy/sell, market/limit, day/good-till-cancelled |

**Simulation**

| Class | Responsibility |
|---|---|
| `Market` | Loads stocks, runs each simulated day, chooses which stocks are active, and keeps each stock's recent trades |
| `Stock` | One company: last price, hidden fundamental, anchor price, volume, chart history, live market cap and P/E |
| `StockChange` | The stock's historical returns from the CSV, and its daily volatility estimate |
| `PriceModel` | Interface that moves each stock's fundamental value, so models can be swapped without touching anything else |
| `RandomWalkModel` | Current model: a mean-reverting random walk scaled by each stock's volatility |
| `MarketMaker`, `NoiseTrader` | The simulated traders (`agents/`), behind an `Agent` interface |
| `RollingHistory` | Fixed-size ring buffer holding the last 500 prices or portfolio values |
| `TradePrint` | One line of time and sales: day, price, shares, and which side crossed the spread |

**Trading**

| Class | Responsibility |
|---|---|
| `Broker` | Checks buying power and shares, sends your orders to the exchange, tracks your open orders and reservations, and applies your fills |
| `User` | Your account: cash, holdings, trade history and portfolio value history |
| `Transaction` | An immutable record of one of your fills |

**Saving**

| Class | Responsibility |
|---|---|
| `ProfileStore` | Saves and loads profiles as versioned JSON (now version 3). Older versions still load |
| `Profile`, `SavedOrder` | A loaded profile with its market state and open orders, and one open order as saved |
| `Settings`, `SettingsStore` | App-wide preferences, and saving them. A missing or broken file falls back to the defaults |
| `JsonFiles` | Shared JSON setup and crash-safe writing (temp file, then atomic move) |

**UI (`ui/`)**

| Class | Responsibility |
|---|---|
| `LoginView` | Pick a profile or create one (with name validation), or open settings |
| `TradingView` | The main screen: ticker, pause, top bar, autosave, fill notices, and choosing active stocks |
| `StockTable` | Searchable, sortable list of every stock with live prices |
| `StockDetailPanel` | The selected stock's chart and order ticket (market or limit, until cancelled or today only) |
| `StockInfoPanel` | Order book (Level 2), trades (time and sales) and stats tabs beside the chart |
| `PortfolioPanel` | Portfolio value chart, holdings, open orders with cancel, and trade history |
| `SettingsDialog` | Theme, window size presets, maximise and simulation speed |
| `PriceChart` | Line chart shared by the stock and portfolio views. Adds one point per tick instead of redrawing |
| `Columns`, `Format` | Helpers for table columns, and money, price, percent and compact number formatting |

### Project structure

```
src/
├── main/
│   ├── java/com/
│   │   ├── example/
│   │   │   ├── MainApp.java           App entry point: loading, screens, settings, save on quit
│   │   │   ├── Market.java            Stocks, the daily tick, active stocks, time and sales
│   │   │   ├── Stock.java             One company's prices, volume, history and stats
│   │   │   ├── StockChange.java       Historical returns, volatility estimate
│   │   │   ├── TradePrint.java        One line of time and sales
│   │   │   ├── RollingHistory.java    Ring buffer for price and value history
│   │   │   ├── Broker.java            Your orders, reservations and fills
│   │   │   ├── User.java              Cash, holdings, trade history
│   │   │   ├── Transaction.java       One of your fills
│   │   │   ├── Profile.java           Loaded user + market state + open orders
│   │   │   ├── SavedOrder.java        An open order as saved
│   │   │   ├── ProfileStore.java      Profile save/load
│   │   │   ├── Settings.java          App preferences
│   │   │   ├── SettingsStore.java     Settings save/load
│   │   │   ├── JsonFiles.java         Shared JSON + crash-safe writes
│   │   │   ├── exchange/
│   │   │   │   ├── Exchange.java          All order books, ids, expiry, trade listeners
│   │   │   │   ├── OrderBook.java         Price levels, FIFO queues, depth, estimates
│   │   │   │   ├── MatchingEngine.java    Price-time priority matching
│   │   │   │   ├── Order.java, Trade.java, OrderResult.java
│   │   │   │   ├── Prices.java            Exact prices and tick sizes
│   │   │   │   └── Side.java, OrderType.java, TimeInForce.java
│   │   │   ├── agents/
│   │   │   │   ├── Agent.java             Interface for simulated traders
│   │   │   │   ├── MarketMaker.java       Two-sided quotes around the fundamental
│   │   │   │   └── NoiseTrader.java       Random orders around noisy guesses
│   │   │   ├── pricemodel/
│   │   │   │   ├── PriceModel.java        Interface: moves the fundamental value
│   │   │   │   └── RandomWalkModel.java   Mean-reverting random walk
│   │   │   └── ui/
│   │   │       ├── LoginView.java
│   │   │       ├── TradingView.java
│   │   │       ├── StockTable.java
│   │   │       ├── StockDetailPanel.java
│   │   │       ├── StockInfoPanel.java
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
    ├── BrokerTest.java                Buying power, reservations, limit orders, fills, saving orders
    ├── UserTest.java                  Applying fills, portfolio value
    ├── StockTest.java                 % change, copies, trades vs chart, market cap, P/E, range
    ├── MarketTest.java                Active stocks, price from trades, no crossed books, the tape
    ├── RollingHistoryTest.java        Ring buffer order, overwriting, clearing
    ├── ProfileStoreTest.java          Save/load round trips, versions 1–3
    ├── SettingsTest.java              Defaults and validation
    ├── SettingsStoreTest.java         Round trips, missing and corrupt files
    ├── exchange/
    │   ├── MatchingEngineTest.java    Priority, walking the book, market leftovers, self-trades
    │   ├── RandomOrdersTest.java      10,000 random orders: never crossed, no shares lost
    │   ├── ExchangeTest.java          Day expiry, listeners, separate books
    │   └── PricesTest.java            Tick sizes and floating-point rounding
    ├── agents/
    │   └── MarketMakerTest.java       Quotes around the fundamental, never trades with itself
    ├── pricemodel/
    │   └── RandomWalkModelTest.java   Stays positive, no long-run drift, crashes recover
    └── ui/
        └── FormatTest.java            Compact numbers and sub-penny prices
```

### Design decisions

- **Exact prices.** Prices are whole numbers of $0.0001 in a `long`, never `double`, so the same price is always the same order-book key. A `double` can turn one price into two levels.
- **A stateless matching engine.** All state lives in the `OrderBook`, and the engine is just the algorithm, which makes it easy to test and reason about. The exchange announces trades to listeners (the observer pattern), so it never depends on users, the UI or saving.
- **Property-based testing.** Besides worked examples, a seeded test fires 10,000 random orders and cancels, and checks after every one that the book is never crossed and no shares appear or vanish.
- **Rules in the model, not the UI.** The `Broker` enforces every trading rule and is unit-tested. The UI only shows its messages.
- **Exact cost checks.** Your click and the matching both run on the JavaFX thread, so nothing can change the book in between. The broker therefore knows a market order's exact cost before sending it.
- **Simulate only what's watched.** Order-book simulation for 50 active stocks takes about 1.4 ms per day, compared with about 36 ms for all 5,484. Everything else takes a statistically equivalent fast path.
- **`PriceModel` interface.** The model moves a hidden fundamental, and agents trade around it. An LSTM model can replace the random walk later without touching the exchange, agents or UI.
- **Safe, versioned saves.** Writing to a temp file and then moving it means a crash leaves either the old save or the new one, never half of each. The `version` field lets older save files keep loading as the format grows.
- **Built for long sessions.** Ring-buffer histories, one-point-per-tick charts, and redrawing only the visible rows and tab keep it smooth after thousands of simulated days at 10× speed.

## Price model

### Three prices per stock

| Price | What it is |
|---|---|
| **Anchor price** | The stock's price in the data snapshot. It never changes, and the fundamental is pulled back towards it over time |
| **Fundamental** | What the stock is "really" worth today. The price model moves it every day, and it's hidden from you |
| **Last price** | Where the last trade happened. This is what you see, and it comes from the order book |

Since v1.2, the price model moves the **fundamental**, and the market maker and traders trade around it. On days with trades, the last price stays within a few percent of the fundamental (typically about 0.5%). On quiet days with no trades, the last price stays put while the fundamental moves on, as with thinly traded real stocks.

### Why a mean-reverting random walk?

Each day, a stock's fundamental moves by a random percentage drawn from a normal distribution, sized by **that stock's own volatility** (estimated from its 1-week, 1-month and 3-month returns, clamped to 0.5%–5% per day). On top of that, there's a gentle pull back towards its **anchor price**. Technically, this is an Ornstein–Uhlenbeck process on the log of the fundamental.

v1.0 used a plain geometric random walk. Over long sessions it suffered from **volatility drag**: the average price stayed flat, but the typical stock drifted steadily down, and after 2,000 simulated days about 12% of stocks had lost 90% or more and almost never recovered. Mean reversion fixes that:

- **Crashes and rallies still happen.** Over 2,000 days, about a quarter of stocks fall 50% or more at some point, and nearly half rally 50% or more.
- **They don't last forever.** A gap from the anchor halves in about 139 days, so crashed stocks recover over time.
- **Values can't go negative**, because moves are percentages rather than fixed amounts.
- **Simple to test.** With a seeded random number generator, a run gives the same result every time, and a regression test checks the typical stock doesn't drift down.

### Planned: LSTM price model

v1.3 adds an `LstmModel` that implements the same `PriceModel` interface, trained on 5 years of daily price data. It will drive the fundamental, and so what the traders believe a stock is worth. The random walk stays as a baseline to compare against.

v1.4 then lets you choose which model drives each profile's market. Because both implement `PriceModel`, the rest of the app doesn't need to change.

## Market data

The market is loaded from a snapshot of 5,484 US-listed stocks taken on **28 May 2025** (`src/main/resources/history/AllStocksHistory.csv`). For each stock, the snapshot includes:

- symbol, company name and industry
- market cap, price, daily % change, volume and P/E ratio
- % change over 1 week, 1 month, 3 months, 6 months, year to date, 1 year, 3 years and 5 years

The snapshot's market cap and P/E give each company's share count and earnings per share, so the stats tab shows them **live** at today's price. P/E is blank for the 2,516 companies without earnings.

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

### v1.2: Limit order book and matching engine ✅

- [x] Limit order book per stock, with exact sub-penny prices
- [x] Matching engine with price-time priority, tested with 10,000 random orders
- [x] Simulated market maker and noise traders; prices set by trades
- [x] Full simulation for active stocks only, so it stays fast
- [x] Market and limit orders, good until cancelled or for the day
- [x] Broker with reserved cash and shares, and self-trade prevention
- [x] Open orders with partial fills and cancel, saved between sessions (save format version 3)
- [x] Live Level 2 order book, time and sales, and stats (market cap, P/E, 52-week range)
- [x] Pause, and a notice when a resting order fills

### v1.3: LSTM price model

- [ ] Dataset: 5 years of daily prices
- [ ] Train an LSTM in Python and export it to ONNX
- [ ] `LstmModel implements PriceModel`, running in Java via ONNX Runtime
- [ ] Compare against the random-walk baseline

### v1.4: Choose the price model

- [ ] Choose the model (random walk or LSTM) when creating a profile
- [ ] Saved with the profile (save format version 4)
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