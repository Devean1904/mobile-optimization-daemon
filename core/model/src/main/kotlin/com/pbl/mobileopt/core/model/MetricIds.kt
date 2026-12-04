package com.pbl.mobileopt.core.model

/**
 * Stable metric identifiers used across collectors, domain analysis, Room storage, and UI.
 */
object MetricIds {
    const val BATTERY_LEVEL = "battery_level"
    const val BATTERY_CHARGING = "battery_charging"
    const val BATTERY_TEMPERATURE_C = "battery_temperature_c"
    const val BATTERY_VOLTAGE_MV = "battery_voltage_mv"
    const val MEMORY_AVAILABLE_BYTES = "memory_available_bytes"
    const val MEMORY_TOTAL_BYTES = "memory_total_bytes"
    const val MEMORY_LOW_MEMORY = "memory_low_memory"
    const val THERMAL_STATUS = "thermal_status"
    const val CPU_SYSTEM_LOAD = "cpu_system_load"
    const val GPU_UTILIZATION = "gpu_utilization"
    const val SELF_CPU_JIFFIES = "self_cpu_jiffies"
    const val SELF_PSS_KB = "self_pss_kb"
    const val SELF_NETWORK_BYTES = "self_network_bytes"
}
