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

    @Test
    fun parsePackageRecordsParsesColorOsCloakedPackageAndStopsAtHiddenSystemSection() {
        val sample = sequenceOf(
            "Packages:",
            "  Package [com.coloros.regservice] (c8b2e76):",
            "    codePath=/product/app/RegService",
            "    versionCode=170000015 minSdk=37 targetSdk=37",
            "    versionName=17.0.15",
            "    pkgFlags=[ SYSTEM HAS_CODE ALLOW_CLEAR_USER_DATA ]",
            "    User 0: ceDataInode=2422616 installed=true hidden=false suspended=false enabled=0",
            "    User 0:",
            "  Package [com.oppo.ctautoregist] (24fd778):",
            "    codePath=/product/priv-app/CTAutoRegist",
            "    versionCode=17000005 minSdk=37 targetSdk=37",
            "    versionName=17.0.5",
            "    flags=[ SYSTEM HAS_CODE ]",
            "    User 0: installed=false hidden=false suspended=false enabled=0",
            "  Package [com.disabled.pkg] (1111111):",
            "    codePath=/system/app/Disabled",
            "    versionCode=1 minSdk=28 targetSdk=37",
            "    versionName=1.0",
            "    flags=[ SYSTEM ]",
            "    User 0: installed=true hidden=false suspended=false enabled=3",
            "Hidden system packages:",
            "  Package [com.coloros.regservice] (9999999):",
            "    versionCode=1 minSdk=28 targetSdk=30",
            "    versionName=1.0.old",
            "    User 0: installed=false hidden=true suspended=true enabled=3",
        )

        val records = RootDumpsysParser.parsePackageRecords(
            sample,
            userId = 0,
            filterPackages = setOf("com.coloros.regservice", "com.oppo.ctautoregist", "com.disabled.pkg"),
        )
        assertEquals(3, records.size)

        val reg = records.getValue("com.coloros.regservice")
        assertEquals("17.0.15", reg.versionName)
        assertEquals(170000015L, reg.versionCode)
        assertTrue(reg.isSystem)
        assertTrue(reg.installed)
        assertFalse(reg.hidden)
        assertFalse(reg.suspended)
        assertFalse(reg.disabled)
        assertEquals("/product/app/RegService", reg.codePath)

        val cta = records.getValue("com.oppo.ctautoregist")
        assertFalse(cta.installed)
        assertTrue(cta.isSystem)

        val dis = records.getValue("com.disabled.pkg")
        assertTrue(dis.installed)
        assertTrue(dis.disabled)
    }

    @Test
    fun parseAllStatesAndExtraRecordsFiltersPhantomAndFindsAllCloakedApps() {
        val sample = sequenceOf(
            "Packages:",
            "  Package [com.known.hidden] (111):",
            "    flags=[ SYSTEM ]",
            "    User 0: installed=true hidden=true suspended=false enabled=0",
            "  Package [com.cloaked.extra] (222):",
            "    codePath=/product/app/Extra",
            "    versionCode=42 minSdk=28 targetSdk=37",
            "    versionName=2.0",
            "    flags=[ UPDATED_SYSTEM_APP ]",
            "    User 0: installed=true hidden=false suspended=true enabled=0",
            "  Package [com.deleted.phantom] (333):",
            "    pkg=null",
            "    codePath=/data/app/gone",
            "    User 0: installed=false hidden=false suspended=false enabled=0",
            "Hidden system packages:",
            "  Package [com.known.hidden] (444):",
            "    User 0: installed=true hidden=false suspended=true enabled=0",
        )

        val scan = RootDumpsysParser.parseAllStatesAndExtraRecords(
            lines = sample,
            userId = 0,
            knownPackages = setOf("com.known.hidden"),
        )
        assertEquals(setOf("com.known.hidden"), scan.hiddenPackages)
        assertEquals(setOf("com.cloaked.extra"), scan.suspendedPackages)
        assertEquals(setOf("com.cloaked.extra"), scan.extraRecords.keys)
        val extra = scan.extraRecords.getValue("com.cloaked.extra")
        assertTrue(extra.isSystem)
        assertTrue(extra.installed)
        assertTrue(extra.suspended)
        assertEquals("2.0", extra.versionName)
    }
}
