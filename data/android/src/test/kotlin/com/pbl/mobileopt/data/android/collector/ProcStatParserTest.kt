package com.pbl.mobileopt.data.android.collector

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProcStatParserTest {
    @Test
    fun `parseProcStatLine and computeCpuLoad compute expected ratio`() {
        val prev = CpuGpuCapabilityCollector.parseProcStatLine("cpu  100 0 100 800 0 0 0 0 0 0")!!
        val curr = CpuGpuCapabilityCollector.parseProcStatLine("cpu  150 0 150 900 0 0 0 0 0 0")!!
        // totalDelta = 200, idleDelta = 100 -> load = 0.5
        val load = CpuGpuCapabilityCollector.computeCpuLoad(prev, curr)
        assertEquals(0.5, load!!, 0.0001)
    }

    @Test
    fun `parseProcStatLine rejects malformed lines`() {
        assertNull(CpuGpuCapabilityCollector.parseProcStatLine("intr 123 456"))
        assertNull(CpuGpuCapabilityCollector.parseProcStatLine("cpu 1 2"))
    }

    @Test
    fun `computeCpuLoad rejects non-advancing deltas instead of returning zero`() {
        val snapshot = CpuGpuCapabilityCollector.parseProcStatLine("cpu  100 0 100 800 0 0 0 0 0 0")!!
        assertNull(CpuGpuCapabilityCollector.computeCpuLoad(snapshot, snapshot))
    }

    @Test
    fun `parseLoadAverage reads the one minute load field`() {
        assertEquals(0.52, CpuGpuCapabilityCollector.parseLoadAverage("0.52 0.58 0.59 2/1234 5678")!!, 0.0001)
        assertNull(CpuGpuCapabilityCollector.parseLoadAverage("not a loadavg line"))
        assertNull(CpuGpuCapabilityCollector.parseLoadAverage(""))
    }

    @Test
    fun `computeLoadAverageRatio normalises and clamps to a busy fraction`() {
        assertEquals(0.26, CpuGpuCapabilityCollector.computeLoadAverageRatio(0.52, 2)!!, 0.0001)
        // Clamped instead of exceeding the 0..1 validated range.
        assertEquals(1.0, CpuGpuCapabilityCollector.computeLoadAverageRatio(16.0, 2)!!, 0.0001)
        assertNull(CpuGpuCapabilityCollector.computeLoadAverageRatio(-1.0, 4))
        assertNull(CpuGpuCapabilityCollector.computeLoadAverageRatio(Double.NaN, 4))
        assertNull(CpuGpuCapabilityCollector.computeLoadAverageRatio(1.0, 0))
    }

    @Test
    fun `parseGpuBusyCounters reads the Adreno busy and total counters`() {
        val counters = CpuGpuCapabilityCollector.parseGpuBusyCounters("1000 5000")!!
        assertEquals(1000L, counters.busy)
        assertEquals(5000L, counters.total)
        assertNull(CpuGpuCapabilityCollector.parseGpuBusyCounters("garbage"))
        assertNull(CpuGpuCapabilityCollector.parseGpuBusyCounters("1000"))
        assertNull(CpuGpuCapabilityCollector.parseGpuBusyCounters("-5 5000"))
    }

    @Test
    fun `computeGpuBusyRatio computes busy percentage over the interval`() {
        val prev = CpuGpuCapabilityCollector.parseGpuBusyCounters("1000 5000")!!
        val curr = CpuGpuCapabilityCollector.parseGpuBusyCounters("1500 6000")!!
        // busyDelta = 500, totalDelta = 1000 -> 50%
        assertEquals(50.0, CpuGpuCapabilityCollector.computeGpuBusyRatio(prev, curr)!!, 0.0001)
    }

    @Test
    fun `computeGpuBusyRatio rejects invalid deltas instead of returning zero`() {
        val prev = CpuGpuCapabilityCollector.parseGpuBusyCounters("1000 5000")!!
        val unchanged = CpuGpuCapabilityCollector.parseGpuBusyCounters("1000 5000")!!
        val regressed = CpuGpuCapabilityCollector.parseGpuBusyCounters("500 4000")!!
        assertNull(CpuGpuCapabilityCollector.computeGpuBusyRatio(prev, unchanged))
        assertNull(CpuGpuCapabilityCollector.computeGpuBusyRatio(prev, regressed))
    }

    @Test
    fun `parseFrequencyKhz and computeClockRatioPercent compute the clock proxy`() {
        assertEquals(600000L, CpuGpuCapabilityCollector.parseFrequencyKhz("600000")!!)
        assertNull(CpuGpuCapabilityCollector.parseFrequencyKhz("abc"))
        assertNull(CpuGpuCapabilityCollector.parseFrequencyKhz("-1"))
        assertEquals(50.0, CpuGpuCapabilityCollector.computeClockRatioPercent(300000, 600000)!!, 0.0001)
        assertNull(CpuGpuCapabilityCollector.computeClockRatioPercent(300000, 0))
    }

    @Test
    fun `parseProcSelfStatJiffies handles process names with spaces`() {
        // Fields: pid (comm) state ppid pgrp session tty_nr tpgid flags minflt cminflt majflt cmajflt utime stime
        val line = "1234 (my app process) S 1 1234 1234 0 -1 4194304 100 0 0 0 42 18 0 0 20 0"
        assertEquals(60L, SelfMetricsReader.parseProcSelfStatJiffies(line))
    }

    @Test
    fun `parseProcSelfStatJiffies returns null on malformed input`() {
        assertNull(SelfMetricsReader.parseProcSelfStatJiffies("invalid"))
    }
}
