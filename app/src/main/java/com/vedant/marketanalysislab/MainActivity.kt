package com.vedant.marketanalysislab

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.DateFormat
import java.util.Date

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF63D6B0), background = Color(0xFF10151B), surface = Color(0xFF1A222B))) { MarketApp() } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MarketApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var candles by remember { mutableStateOf<List<Candle>>(emptyList()) }
    var errors by remember { mutableStateOf<List<String>>(emptyList()) }
    var status by remember { mutableStateOf("Import a CSV file to begin.") }
    var history by remember { mutableStateOf(listOf<String>()) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) try {
            val content = context.contentResolver.openInputStream(uri)!!.use { BufferedReader(InputStreamReader(it)).readText() }
            val parsed = CsvImporter.parse(content)
            candles = parsed.candles
            errors = parsed.errors
            status = "Loaded ${candles.size} candles"
            if (candles.isNotEmpty()) history = (listOf("${DateFormat.getDateTimeInstance().format(Date())} • ${candles.size} candles • Last close ${candles.last().close}") + history).take(30)
        } catch (e: Exception) { status = "Could not read file: ${e.message}" }
    }
    val closes = candles.map { it.close }
    val rsi = remember(closes) { if (closes.isNotEmpty()) Indicators.rsi(closes).lastOrNull() else null }
    val macd = remember(closes) { if (closes.isNotEmpty()) Indicators.macd(closes).first.lastOrNull() else null }
    val bands = remember(closes) { if (closes.isNotEmpty()) Indicators.bollinger(closes) else null }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Market Analysis Lab", fontWeight = FontWeight.Bold) }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF10151B))) },
        containerColor = Color(0xFF10151B)
    ) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A222B)), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text("OFFLINE RESEARCH WORKSPACE", color = Color(0xFF63D6B0), style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.height(8.dp)); Text(status, color = Color.White)
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = { picker.launch(arrayOf("text/*", "application/csv", "application/vnd.ms-excel")) }) { Text("Import CSV") }
                        Text("Required columns: timestamp, open, high, low, close, volume", color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (errors.isNotEmpty()) item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF382326))) {
                    Column(Modifier.padding(12.dp)) {
                        Text("Validation notes", color = Color(0xFFFF9B9B), fontWeight = FontWeight.Bold)
                        errors.take(8).forEach { Text("• $it", color = Color.White, style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
            if (candles.isNotEmpty()) {
                item { Text("Price history", color = Color.White, style = MaterialTheme.typography.titleMedium) }
                item { PriceChart(candles) }
                item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Metric("Candles", candles.size.toString(), Modifier.weight(1f))
                    Metric("Latest close", "%.5f".format(candles.last().close), Modifier.weight(1f))
                } }
                item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Metric("RSI (14)", rsi?.let { "%.2f".format(it) } ?: "N/A", Modifier.weight(1f))
                    Metric("MACD", macd?.let { "%.5f".format(it) } ?: "N/A", Modifier.weight(1f))
                } }
                item {
                    val upper = bands?.first?.lastOrNull(); val lower = bands?.third?.lastOrNull()
                    Metric("Bollinger range", if (upper != null && lower != null) "%.5f / %.5f".format(upper,lower) else "Need 20+ candles", Modifier.fillMaxWidth())
                }
                item { Text("Research note: indicators describe historical prices; they do not predict outcomes or establish a profitable strategy.", color = Color.LightGray, style = MaterialTheme.typography.bodySmall) }
            }
            item { Text("Recent analysis (this session)", color = Color.White, style = MaterialTheme.typography.titleMedium) }
            if (history.isEmpty()) item { Text("No analysis history in this session yet.", color = Color.Gray) }
            items(history) { entry -> Text(entry, color = Color.LightGray, modifier = Modifier.fillMaxWidth().background(Color(0xFF1A222B), RoundedCornerShape(10.dp)).padding(12.dp)) }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun Metric(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Color(0xFF1A222B)), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.padding(14.dp)) {
            Text(label, color = Color.LightGray, style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(5.dp)); Text(value, color = Color.White, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun PriceChart(data: List<Candle>) {
    val points = data.takeLast(100)
    val min = points.minOf { it.low }; val max = points.maxOf { it.high }
    val range = (max-min).takeIf { it > 0 } ?: 1.0
    Canvas(Modifier.fillMaxWidth().height(220.dp).background(Color(0xFF1A222B), RoundedCornerShape(16.dp)).padding(12.dp)) {
        val step = size.width / points.size.coerceAtLeast(1)
        points.forEachIndexed { i, c ->
            val x = step * (i + 0.5f)
            fun y(p: Double) = size.height - (((p-min)/range).toFloat()*size.height)
            val color = if (c.close >= c.open) Color(0xFF63D6B0) else Color(0xFFFF7777)
            drawLine(color, Offset(x,y(c.high)), Offset(x,y(c.low)), strokeWidth = 1.5f)
            drawLine(color, Offset(x,y(maxOf(c.open,c.close))), Offset(x,y(minOf(c.open,c.close))), strokeWidth = (step*0.55f).coerceAtLeast(2f))
        }
    }
}
