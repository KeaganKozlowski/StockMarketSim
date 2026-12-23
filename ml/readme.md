# ML: LSTM price model

Trains the LSTM that drives stock fundamentals in v1.3. It runs in Google Colab, then the model is exported to ONNX for the Java app.

## Notebooks

| Notebook | What it does |
|---|---|
| `01_prepare_data.ipynb` | Loads 5 years of Stooq daily prices for 548 large US stocks, computes log returns, splits by year and normalises by each stock's volatility |
| `02_baselines.ipynb` | Measures the stylized facts of real returns, and scores two simple volatility forecasts |
| `03_train_lstm.ipynb` | Trains the LSTM, then simulates with it and checks the stylized facts again |
| `04_export_onnx.ipynb` | Exports the model to ONNX, checks it matches PyTorch, and saves a golden file for the Java test |

## Running them

1. Download the **U.S. daily** ASCII bulk file from [stooq.com/db/h](https://stooq.com/db/h/).
2. Put it and `AllStocksHistory.csv` in a Google Drive folder named `StockMarketSim/`.
3. Run the notebooks in order in Colab.

The price data isn't included in this repo. Download it yourself from Stooq.

## Data

| Split | Period | Rows |
|---|---|---|
| Train | 2021–2024 | 550,157 |
| Validation | 2025 | 137,000 |
| Test | 2026 (to 21 December) | 133,709 |

Each return is normalised by its stock's volatility over the training years only: one constant per stock, so volatility clustering is kept and no future data leaks in.

## Results so far

**Forecasting tomorrow's volatility** (Gaussian negative log-likelihood on 2025, lower is better):

| Model | NLL |
|---|---|
| Constant σ (the v1.2 random walk) | 1.4803 |
| EWMA, λ = 0.94 (RiskMetrics default) | 1.4763 |
| EWMA, λ = 0.97 (best of 0.90, 0.94, 0.97, 0.99) | 1.4645 |
| **LSTM** (60-day window, 32 hidden units) | **1.4347** |

λ was tuned on the same 2025 data it's scored on, which slightly favours EWMA, so the LSTM's lead is a conservative estimate.

**Simulated vs real returns** (548 stocks, 1,004 days each):

| Stylized fact | Real | Random walk | LSTM |
|---|---|---|---|
| Volatility clustering, lag 1 | 0.106 | 0.00 | 0.073 |
| Volatility clustering, lag 5 | 0.066 | 0.00 | 0.063 |
| Volatility clustering, lag 20 | 0.045 | 0.00 | 0.035 |
| Volatility clustering, lag 60 | 0.035 | 0.00 | 0.012 |
| Moves beyond 4σ | 0.40% | 0.01% | 0.26% |
| Excess kurtosis | 5.5 | 0.0 | 0.43 |
| Autocorrelation of returns | ≈ 0 | ≈ 0 | ≈ 0 |

Volatility clustering is the autocorrelation of |z|.

**Known limits:** the model can't remember volatility beyond its 60-day window, and its Gaussian output underproduces extreme days. Possible fixes are a longer window and a Student-t output.