package com.pbl.mobileopt.core.model

/**
 * Epistemic classification for diagnostic findings (docs/04 §5).
 * Correlation must never be labeled OBSERVED.
 */
enum class EvidenceKind {
    OBSERVED,
    CORRELATED,
    HYPOTHESIS,
    UNKNOWN,
}

data class DiagnosticFinding(
    val id: String,
    val title: String,
    val summary: String,
    val evidenceKind: EvidenceKind,
    val confidence: Float?,
    val evidenceSampleIds: List<String>,
    val alternativeExplanations: List<String>,
    val suggestedActionIds: List<String>,
)

/**
 * Minimal usage summary derived from optional user-granted Usage Access.
 */
data class UsageSummaryEntry(
    val packageName: String,
    val foregroundMillis: Long,
    val wakeupCount: Int,
    val isForegroundActive: Boolean,
)
