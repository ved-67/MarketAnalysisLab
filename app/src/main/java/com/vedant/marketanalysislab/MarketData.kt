package com.vedant.marketanalysislab

data class Candle(val timestamp: Long, val open: Double, val high: Double, val low: Double, val close: Double, val volume: Double)
data class CsvResult(val candles: List<Candle>, val errors: List<String>)

object CsvImporter {
    private val required = listOf("timestamp", "open", "high", "low", "close", "volume")
    fun parse(text: String): CsvResult {
        val lines = text.trim().lines().filter { it.isNotBlank() }
        if (lines.size < 2) return CsvResult(emptyList(), listOf("CSV needs a header and at least one data row."))
        val headers = lines.first().split(",").map { it.trim().lowercase() }
        val indices = required.associateWith { headers.indexOf(it) }
        val missing = indices.filterValues { it < 0 }.keys
        if (missing.isNotEmpty()) return CsvResult(emptyList(), listOf("Missing columns: ${missing.joinToString()}"))
        val out = mutableListOf<Candle>()
        val errors = mutableListOf<String>()
        lines.drop(1).forEachIndexed { idx, line ->
            val cells = line.split(",").map { it.trim() }
            try {
                if (cells.size < headers.size) throw IllegalArgumentException("not enough columns")
                fun v(key: String) = cells[indices.getValue(key)]
                val ts = v("timestamp").toLongOrNull() ?: java.time.Instant.parse(v("timestamp")).toEpochMilli()
                val o = v("open").toDouble(); val h = v("high").toDouble()
                val l = v("low").toDouble(); val c = v("close").toDouble(); val vol = v("volume").toDouble()
                if (listOf(o,h,l,c,vol).any { !it.isFinite() }) throw IllegalArgumentException("non-finite number")
                if (l > minOf(o,c) || h < maxOf(o,c) || h < l) throw IllegalArgumentException("invalid OHLC range")
                if (vol < 0) throw IllegalArgumentException("negative volume")
                out += Candle(ts,o,h,l,c,vol)
            } catch (e: Exception) { errors += "Row ${idx + 2}: ${e.message ?: "invalid data"}" }
        }
        val sorted = out.sortedBy { it.timestamp }
        if (sorted.map { it.timestamp }.distinct().size != sorted.size) errors += "Duplicate timestamps found."
        return CsvResult(sorted, errors)
    }
}
