# Market Analysis Lab

Android market-history research app built with Kotlin and Jetpack Compose.

## Current features
- Fetches daily historical OHLCV candles automatically using Alpha Vantage.
- Search by ticker symbol (for example, IBM).
- Displays a candlestick chart for the latest 100 daily candles.
- Calculates RSI(14), MACD(12,26,9), and Bollinger Bands(20,2).
- Keeps CSV parsing code in the project as an optional data utility; CSV is no longer the primary app workflow.

## Setup
1. Create a free API key with Alpha Vantage at https://www.alphavantage.co/support/#api-key.
2. Open the app, enter a ticker symbol and API key, then tap **Fetch market data**.
3. Provider rate limits and symbol coverage may apply. The current integration fetches daily historical data, not tick-by-tick streaming.

## Build without a PC
Open Actions and download the `MarketAnalysisLab-debug-apk` artifact after the latest workflow run succeeds.

## Scope
Historical market research and paper analysis only. No broker connection or real-money execution. Indicators are descriptive and do not predict outcomes.
