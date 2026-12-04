package com.pbl.mobileopt.core.domain

import com.pbl.mobileopt.core.model.ActionContext
import com.pbl.mobileopt.core.model.ConfirmationType
import com.pbl.mobileopt.core.model.OptimizationAction
import com.pbl.mobileopt.core.model.ProtectedCategory
import com.pbl.mobileopt.core.model.RiskLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gate D policy tests: ADR-016, ADR-022, ADR-023, and cooldowns.
 */
class OptimizationPolicyTest {
    private fun action(
        risk: RiskLevel = RiskLevel.LOW,
        thermalOverride: Boolean = false,
    ) = OptimizationAction(
        id = "test_action",
        title = "Test Action",
        explanation = "Test",
        riskLevel = risk,
        reversible = true,
        requiredCapability = "standard",
        requiresUserApproval = true,
        isThermalOverride = thermalOverride,
    )

    @Test
    fun `ADR-022 every protected category and UNKNOWN are denied`() {
        ProtectedCategory.entries.forEach { category ->
            val validation =
                OptimizationPolicy.evaluate(
                    action(),
                    ActionContext(targetCategory = category, nowMs = 1_000_000L),
                )
            if (category == ProtectedCategory.STANDARD_NON_PROTECTED) {
                assertTrue("Expected ALLOW for $category", validation.allowed)
            } else {
                assertFalse("Expected DENY for protected $category", validation.allowed)
            }
        }
    }

    @Test
    fun `ADR-016 risk level maps to confirmation type and UNKNOWN maps to TYPED_CONFIRMATION`() {
        assertEquals(ConfirmationType.TOGGLE, OptimizationPolicy.confirmationFor(RiskLevel.LOW))
        assertEquals(ConfirmationType.ONE_TAP_DIALOG, OptimizationPolicy.confirmationFor(RiskLevel.MEDIUM))
        assertEquals(ConfirmationType.TYPED_CONFIRMATION, OptimizationPolicy.confirmationFor(RiskLevel.HIGH))
        assertEquals(ConfirmationType.TYPED_CONFIRMATION, OptimizationPolicy.confirmationFor(RiskLevel.UNKNOWN))
    }

    @Test
    fun `thermal override is always denied`() {
        val res = OptimizationPolicy.evaluate(action(thermalOverride = true), ActionContext(nowMs = 1_000_000L))
        assertFalse(res.allowed)
    }

    @Test
    fun `15 minute cooldown denies repeated identical action`() {
        val res =
            OptimizationPolicy.evaluate(
                action(),
                ActionContext(lastExecutedAtMs = 1_000_000L, nowMs = 1_000_000L + 600_000L),
            )
        assertFalse(res.allowed)
    }

    @Test
    fun `safe mode blocks actions and regression triggers safe mode`() {
        val ctx = ActionContext(safeModeActive = true, nowMs = 1_000_000L)
        val blocked = OptimizationPolicy.evaluate(action(), ctx)
        assertFalse(blocked.allowed)

        assertTrue(OptimizationPolicy.shouldEnterSafeMode(2.0, 2.5, lowerIsBetter = true))
        assertFalse(OptimizationPolicy.shouldEnterSafeMode(3.0, 2.0, lowerIsBetter = true))
    }
}
