package com.fluttercanvas.telemetry

import com.fluttercanvas.core.Logging
import java.util.concurrent.ConcurrentHashMap

data class TimingRecord(
    val operation: String,
    val durationMs: Long,
    val success: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
)

data class PerformanceReport(
    val timings: Map<String, List<TimingRecord>>,
    val summary: Map<String, Double>,
) {
    fun toSummaryString(): String {
        return summary.entries.joinToString("\n") { (op, avg) ->
            "$op: avg ${String.format("%.1f", avg)}ms"
        }
    }
}

class PerformanceMetrics {

    private val timings = ConcurrentHashMap<String, MutableList<TimingRecord>>()

    fun <T> measure(operation: String, block: () -> T): T {
        val start = System.currentTimeMillis()
        var success = true
        try {
            return block()
        } catch (e: Exception) {
            success = false
            throw e
        } finally {
            val duration = System.currentTimeMillis() - start
            record(operation, duration, success)
        }
    }

    fun record(operation: String, durationMs: Long, success: Boolean = true) {
        timings.getOrPut(operation) { mutableListOf() }
            .add(TimingRecord(operation, durationMs, success))
        Logging.debug("Perf: $operation took ${durationMs}ms (${if (success) "ok" else "FAILED"})")
    }

    fun getTimings(operation: String): List<TimingRecord> {
        return timings[operation]?.toList() ?: emptyList()
    }

    fun getAverage(operation: String): Double {
        val records = timings[operation] ?: return 0.0
        if (records.isEmpty()) return 0.0
        return records.map { it.durationMs }.average()
    }

    fun getSuccessRate(operation: String): Double {
        val records = timings[operation] ?: return 0.0
        if (records.isEmpty()) return 0.0
        return records.count { it.success }.toDouble() / records.size
    }

    fun getReport(): PerformanceReport {
        val summary = mutableMapOf<String, Double>()
        for ((op, records) in timings) {
            if (records.isNotEmpty()) {
                summary[op] = records.map { it.durationMs }.average()
            }
        }
        return PerformanceReport(
            timings = timings.mapValues { it.value.toList() },
            summary = summary,
        )
    }

    fun clear() {
        timings.clear()
    }
}
