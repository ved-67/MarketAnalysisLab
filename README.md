# Market Analysis Lab

Offline Android market-data research app built with Kotlin and Jetpack Compose.

## Features
- Import OHLCV CSV files from Android's file picker.
- Validate required columns and OHLC relationships.
- View a candlestick chart for the latest 100 candles.
- Calculate RSI(14), MACD(12,26,9), and Bollinger Bands(20,2).
- No broker connection and no network permission.

## CSV format
Required headers (order may vary): timestamp,open,high,low,close,volume.
Timestamp may be Unix milliseconds or ISO-8601, e.g. 2026-12-28T10:00:00Z.

## Build without a PC
Open Actions, run **Build Android APK**, then download the
MarketAnalysisLab-debug-apk artifact after the workflow succeeds. Extract
app-debug.apk and install it on Android.

## Scope
Historical-data research and paper analysis only. No broker connection,
real-money execution, predictions, or profitability guarantees.
