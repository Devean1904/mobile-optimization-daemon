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
