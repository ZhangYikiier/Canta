package io.github.samolego.canta.util

import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** Forwards a log line to the platform log (logcat, stderr, browser console). */
internal expect fun platformLog(level: LogUtils.LogLevel, tag: String, message: String, throwable: Throwable?)

/**
 * In-app log shown on the logs page, mirrored to the platform log.
 * Uses a lock-free [StateFlow] snapshot so background threads can log safely
 * across Android, Desktop JVM, and WasmJS targets.
 */
object LogUtils {
    internal const val MAX_LOGS = 500

    data class LogSnapshot(
        val nextId: Long = 1L,
        val entries: List<LogEntry> = emptyList(),
    )

    private val _snapshot = MutableStateFlow(LogSnapshot())
    val snapshotFlow: StateFlow<LogSnapshot> = _snapshot.asStateFlow()

    private val TIME_FORMAT = LocalTime.Format {
        hour(); char(':'); minute(); char(':'); second(); char('.'); secondFraction(3)
    }

    internal fun formatTimestamp(timestamp: Long): String =
        TIME_FORMAT.format(
            Instant.fromEpochMilliseconds(timestamp).toLocalDateTime(TimeZone.currentSystemDefault()).time
        )

    fun i(tag: String, message: String) = log(LogLevel.INFO, tag, message)

    fun w(tag: String, message: String) = log(LogLevel.WARNING, tag, message)

    fun e(tag: String, message: String, throwable: Throwable? = null) =
        log(LogLevel.ERROR, tag, message, throwable)

    private fun log(level: LogLevel, tag: String, message: String, throwable: Throwable? = null) {
        platformLog(level, tag, message, throwable)
        val text = throwable?.let { "$message\n${it.stackTraceToString()}" } ?: message
        val now = currentTimeMillis()
        val formattedTime = formatTimestamp(now)
        _snapshot.update { current ->
            val id = current.nextId
            val entry = LogEntry(
                level = level,
                tag = tag,
                message = text,
                timestamp = now,
                id = id,
                cachedFormattedTime = formattedTime,
            )
            val updated = if (current.entries.size >= MAX_LOGS) {
                current.entries.subList(current.entries.size - MAX_LOGS + 1, current.entries.size) + entry
            } else {
                current.entries + entry
            }
            LogSnapshot(nextId = id + 1L, entries = updated)
        }
    }

    fun getLogs(): List<LogEntry> = _snapshot.value.entries

    fun clear() {
        _snapshot.update { it.copy(entries = emptyList()) }
    }

    data class LogEntry(
        val level: LogLevel,
        val tag: String,
        val message: String,
        val timestamp: Long,
        val id: Long = 0L,
        private val cachedFormattedTime: String = formatTimestamp(timestamp),
    ) {
        /** Local wall-clock time, e.g. `13:07:57.528`. */
        fun getFormattedTime(): String = cachedFormattedTime

        /** The line shown on the logs page and copied to the clipboard. */
        fun format(): String = "[$cachedFormattedTime] ${level.label} $tag: $message"
    }

    enum class LogLevel(val color: Color, val label: String) {
        INFO(Color(0xFF4CAF50), "信息"),
        WARNING(Color(0xFFD97706), "警告"),
        ERROR(Color(0xFFDC2626), "错误")
    }
}
