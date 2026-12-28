package com.vedant.marketanalysislab

import org.junit.Assert.*
import org.junit.Test

class IndicatorsTest {
    @Test fun emaLengthAndSmaSeed() {
        val r = Indicators.ema(listOf(1.0,2.0,3.0,4.0),3)
        assertEquals(4,r.size); assertNull(r[0]); assertEquals(2.0,r[2]!!,1e-9)
    }
    @Test fun rsiLengthAndBounds() {
        val r = Indicators.rsi((1..20).map { it.toDouble() },14)
        assertEquals(20,r.size); assertEquals(100.0,r.last()!!,1e-9)
        assertTrue(r.filterNotNull().all { it in 0.0..100.0 })
    }
    @Test fun macdLengths() {
        val r = Indicators.macd((1..80).map { (it*it).toDouble() })
        assertEquals(80,r.first.size); assertEquals(80,r.second.size); assertEquals(80,r.third.size)
    }
    @Test fun bollingerWarmup() {
        val r = Indicators.bollinger((1..25).map { it.toDouble() },20)
        assertNull(r.first[18]); assertNotNull(r.first[19]); assertEquals(25,r.second.size)
    }
}
