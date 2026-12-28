package com.vedant.marketanalysislab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF63D6B0),
                    background = Color(0xFF10151B),
                    surface = Color(0xFF1A222B)
                )
            ) { MarketApp() }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MarketApp() {
    var category by remember { mutableStateOf(AssetCategory.STOCKS) }
    val symbols = when (category) {
        AssetCategory.STOCKS -> listOf("IBM", "AAPL", "MSFT", "GOOGL", "AMZN", "NVDA")
        AssetCategory.FOREX -> listOf("EUR/USD", "GBP/USD", "USD/JPY", "USD/INR", "AUD/USD")
        AssetCategory.CRYPTO -> listOf("BTC/USD", "ETH/USD", "SOL/USD", "XRP/USD", "DOGE/USD")
    }
    var symbol by remember { mutableStateOf("IBM") }
    var categoryMenu by remember { mutableStateOf(false) }
    var symbolMenu by remember { mutableStateOf(false) }
    var apiKey by remember { mutableStateOf("") }
    var candles by remember { mutableStateOf<List<Candle>>(emptyList()) }
    var status by remember { mutableStateOf("Enter an Alpha Vantage API key to load daily market history.") }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val closes = remember(candles) { candles.map { it.close } }
    val rsi = remember(closes) { Indicators.rsi(closes).lastOrNull() }
    val macd = remember(closes) { Indicators.macd(closes).first.lastOrNull() }
    val bands = remember(closes) { Indicators.bollinger(closes) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Market Analysis Lab", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF10151B))
            )
        },
        containerColor = Color(0xFF10151B)
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1A222B)),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("MARKET DATA", color = Color(0xFF63D6B0), style = MaterialTheme.typography.labelMedium)

                        Text("Asset category", color = Color.LightGray, style = MaterialTheme.typography.labelMedium)
                        Box {
                            OutlinedButton(onClick = { categoryMenu = true }, modifier = Modifier.fillMaxWidth()) {
                                Text(category.label)
                            }
                            DropdownMenu(expanded = categoryMenu, onDismissRequest = { categoryMenu = false }) {
                                AssetCategory.values().forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option.label) },
                                        onClick = {
                                            category = option
                                            symbol = when (option) {
                                                AssetCategory.STOCKS -> "IBM"
                                                AssetCategory.FOREX -> "EUR/USD"
                                                AssetCategory.CRYPTO -> "BTC/USD"
                                            }
                                            candles = emptyList()
                                            status = "Selected ${option.label}. Choose a symbol and fetch daily history."
                                            categoryMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        Text("Ticker / pair", color = Color.LightGray, style = MaterialTheme.typography.labelMedium)
                        Box {
                            OutlinedTextField(
                                value = symbol,
                                onValueChange = { symbol = it.uppercase() },
                                label = { Text("Symbol (e.g. ${symbols.first()})") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            // The menu is opened by the button below so the text field remains editable.
                        }
                        TextButton(onClick = { symbolMenu = true }) { Text("Choose suggested symbol") }
                        DropdownMenu(expanded = symbolMenu, onDismissRequest = { symbolMenu = false }) {
                            symbols.forEach { suggested ->
                                DropdownMenuItem(
                                    text = { Text(suggested) },
                                    onClick = {
                                        symbol = suggested
                                        symbolMenu = false
                                    }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = apiKey,
                            onValueChange = { apiKey = it },
                            label = { Text("Alpha Vantage API key") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                if (symbol.isBlank() || apiKey.isBlank()) {
                                    status = "Enter both a ticker / pair and API key."
                                } else {
                                    scope.launch {
                                        loading = true
                                        status = "Fetching ${category.label.lowercase()} daily history…"
                                        try {
                                            val requestedSymbol = symbol.trim().uppercase()
                                            val fetched = withContext(Dispatchers.IO) {
                                                MarketApi.dailyCandles(requestedSymbol, apiKey, category)
                                            }
                                            candles = fetched
                                            status = "Loaded ${fetched.size} daily candles for $requestedSymbol."
                                        } catch (e: Exception) {
                                            status = "Data request failed: ${e.message ?: "Unknown error"}"
                                        } finally {
                                            loading = false
                                        }
                                    }
                                }
                            },
                            enabled = !loading,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (loading) "Loading…" else "Fetch market data") }
                        Text(status, color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                        Text(
                            "Source: Alpha Vantage • Daily historical candles • Provider access and limits may vary by endpoint and plan.",
                            color = Color.Gray,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            if (candles.isNotEmpty()) {
                item { Text("${symbol.trim().uppercase()} · Daily chart", color = Color.White, style = MaterialTheme.typography.titleMedium) }
                item { PriceChart(candles) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Metric("Candles", candles.size.toString(), Modifier.weight(1f))
                        Metric("Latest close", "%.4f".format(candles.last().close), Modifier.weight(1f))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Metric("RSI (14)", rsi?.let { "%.2f".format(it) } ?: "N/A", Modifier.weight(1f))
                        Metric("MACD", macd?.let { "%.5f".format(it) } ?: "N/A", Modifier.weight(1f))
                    }
                }
                item {
                    val upper = bands.first.lastOrNull()
                    val lower = bands.third.lastOrNull()
                    Metric(
                        "Bollinger upper / lower",
                        if (upper != null && lower != null) "%.4f / %.4f".format(upper, lower) else "Need 20+ candles",
                        Modifier.fillMaxWidth()
                    )
                }
                item {
                    Text(
                        "Historical indicators are descriptive research tools, not predictions or instructions to trade.",
                        color = Color.LightGray,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun Metric(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Color(0xFF1A222B)), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.padding(14.dp)) {
            Text(label, color = Color.LightGray, style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(5.dp))
            Text(value, color = Color.White, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun PriceChart(data: List<Candle>) {
    val points = data.takeLast(100)
    val min = points.minOf { it.low }
    val max = points.maxOf { it.high }
    val range = (max - min).takeIf { it > 0 } ?: 1.0
    Canvas(
        Modifier.fillMaxWidth().height(230.dp)
            .background(Color(0xFF1A222B), RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        val step = size.width / points.size.coerceAtLeast(1)
        points.forEachIndexed { i, candle ->
            val x = step * (i + 0.5f)
            fun y(price: Double) = size.height - (((price - min) / range).toFloat() * size.height)
            val color = if (candle.close >= candle.open) Color(0xFF63D6B0) else Color(0xFFFF7777)
            drawLine(color, Offset(x, y(candle.high)), Offset(x, y(candle.low)), strokeWidth = 1.5f)
            drawLine(
                color,
                Offset(x, y(maxOf(candle.open, candle.close))),
                Offset(x, y(minOf(candle.open, candle.close))),
                strokeWidth = (step * 0.55f).coerceAtLeast(2f)
            )
        }
    }
}
