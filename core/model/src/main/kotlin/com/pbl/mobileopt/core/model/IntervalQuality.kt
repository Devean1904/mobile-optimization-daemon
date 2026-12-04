package com.pbl.mobileopt.core.model

/**
 * Quality classification for screen-off battery drain intervals (docs/04 §6.1).
 */
enum class IntervalQuality {
    OK,
    CHARGING,
    INSUFFICIENT_DATA,
    LOW_DURATION,
    GAP,
    CLOCK_CHANGE,
    INVALID,
}
