package com.vedant.marketanalysislab

import kotlin.math.sqrt

object Indicators {
    fun ema(values: List<Double>, period: Int): List<Double?> {
        require(period > 0)
        val out = MutableList<Double?>(values.size) { null }
        if (values.size < period) return out
        var prev = values.take(period).average()
        out[period - 1] = prev
        val alpha = 2.0 / (period + 1.0)
        for (i in period until values.size) { prev += alpha * (values[i] - prev); out[i] = prev }
        return out
    }
    fun rsi(closes: List<Double>, period: Int = 14): List<Double?> {
        require(period > 0)
        val out = MutableList<Double?>(closes.size) { null }
        if (closes.size <= period) return out
        var gain = 0.0; var loss = 0.0
        for (i in 1..period) { val d = closes[i] - closes[i-1]; if (d > 0) gain += d else loss -= d }
        gain /= period; loss /= period
        fun value() = when { loss == 0.0 && gain == 0.0 -> 50.0; loss == 0.0 -> 100.0; gain == 0.0 -> 0.0; else -> 100.0 - 100.0 / (1.0 + gain/loss) }
        out[period] = value()
        for (i in period + 1 until closes.size) {
            val d = closes[i] - closes[i-1]
            gain = (gain * (period-1) + maxOf(d,0.0)) / period
            loss = (loss * (period-1) + maxOf(-d,0.0)) / period
            out[i] = value()
        }
        return out
    }
    fun macd(closes: List<Double>): Triple<List<Double?>, List<Double?>, List<Double?>> {
        val fast = ema(closes,12); val slow = ema(closes,26)
        val line = closes.indices.map { i -> if (fast[i] != null && slow[i] != null) fast[i]!! - slow[i]!! else null }
        val first = line.indexOfFirst { it != null }
        val compact = if (first < 0) emptyList() else line.drop(first).filterNotNull()
        val signalCompact = ema(compact,9)
        val signal = MutableList<Double?>(closes.size) { null }
        if (first >= 0) signalCompact.forEachIndexed { i,v -> signal[first+i] = v }
        val hist = line.indices.map { i -> if (line[i] != null && signal[i] != null) line[i]!! - signal[i]!! else null }
        return Triple(line,signal,hist)
    }
    fun bollinger(closes: List<Double>, period: Int = 20, deviations: Double = 2.0): Triple<List<Double?>, List<Double?>, List<Double?>> {
        require(period > 0 && deviations >= 0.0)
        val mid = MutableList<Double?>(closes.size) { null }; val upper = mid.toMutableList(); val lower = mid.toMutableList()
        for (i in period-1 until closes.size) {
            val w = closes.subList(i-period+1,i+1); val mean = w.average()
            val sd = sqrt(w.sumOf { (it-mean)*(it-mean) } / period)
            mid[i] = mean; upper[i] = mean + deviations*sd; lower[i] = mean - deviations*sd
        }
        return Triple(upper,mid,lower)
    }
}
