package io.github.samolego.canta.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RootDumpsysParserTest {

    @Test
    fun validPackageNameAcceptsNormalAndRejectsShellInjection() {
        assertTrue(RootDumpsysParser.isValidPackageName("com.example.app"))
        assertTrue(RootDumpsysParser.isValidPackageName("io.github.yikiier.canta_1"))
        assertFalse(RootDumpsysParser.isValidPackageName(""))
        assertFalse(RootDumpsysParser.isValidPackageName("com.example.app; rm -rf /"))
        assertFalse(RootDumpsysParser.isValidPackageName("com.example.app && id"))
        assertFalse(RootDumpsysParser.isValidPackageName("com.example.app\nreboot"))
        assertFalse(RootDumpsysParser.isValidPackageName("$(id)"))
    }

    @Test
    fun parseRestrictedStatesExtractsTargetUserHiddenAndSuspendedOnly() {
        val sample = sequenceOf(
            "Packages:",
            "  Package [com.hidden.app] (abc123):",
            "    userId=10123",
            "    User 0: ceDataInode=12 installed=true hidden=true suspended=false distractionFlags=0 stopped=true",
            "    User 10: ceDataInode=13 installed=true hidden=false suspended=true",
            "  Package [com.suspended.app] (def456):",
            "    User 0: ceDataInode=14 installed=true hidden=false suspended=true",
            "  Package [com.both.app] (ghi789):",
            "    User 0: ceDataInode=15 installed=true hidden=true suspended=true",
            "  Package [com.normal.app] (jkl012):",
            "    User 0: ceDataInode=16 installed=true hidden=false suspended=false",
            "  Package [com.otheruser.only] (mno345):",
            "    User 10: ceDataInode=17 installed=true hidden=true suspended=true",
        )

        val (hidden, suspended) = RootDumpsysParser.parseRestrictedStates(sample, userId = 0)
        assertEquals(setOf("com.hidden.app", "com.both.app"), hidden)
        assertEquals(setOf("com.suspended.app", "com.both.app"), suspended)
    }
}
