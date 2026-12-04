package com.pbl.mobileopt.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Phase 0 smoke test: proves the unit-test toolchain is wired into CI
 * (assemble + testDebugUnitTest + lintDebug). Real calculation tests
 * arrive with Phase 3 (docs/07).
 */
class TestInfrastructureSmokeTest {
    @Test
    fun `unit test infrastructure runs`() {
        assertEquals(5, 2 + 3)
    }
}
