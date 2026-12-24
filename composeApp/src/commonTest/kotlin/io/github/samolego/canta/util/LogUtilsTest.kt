package io.github.samolego.canta.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LogUtilsTest {

    @Test
    fun logsAssignMonotonicIdsPreformattedTimeAndCapEntries() {
        LogUtils.clear()

        repeat(LogUtils.MAX_LOGS + 25) { index ->
            LogUtils.i("LogUtilsTest", "msg-$index")
        }

        val entries = LogUtils.getLogs()
        assertEquals(LogUtils.MAX_LOGS, entries.size)
        assertEquals("msg-25", entries.first().message)
        assertEquals("msg-${LogUtils.MAX_LOGS + 24}", entries.last().message)
        assertTrue(entries.zipWithNext().all { (a, b) -> b.id > a.id })
        assertTrue(entries.first().getFormattedTime().isNotBlank())
        assertTrue(entries.first().format().startsWith("[${entries.first().getFormattedTime()}]"))

        LogUtils.clear()
        assertTrue(LogUtils.getLogs().isEmpty())
    }
}
