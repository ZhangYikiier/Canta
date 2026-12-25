package io.github.samolego.canta.data.telemetry

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TelemetryCatalogTest {

    @Test
    fun catalogHasAll19UniqueComponents() {
        assertEquals(19, TelemetryCatalog.all.size)
        assertEquals(19, TelemetryCatalog.packageNames.size)
        assertTrue(TelemetryCatalog.all.all { it.displayName.isNotBlank() && it.packageName.isNotBlank() })
        assertEquals(9, TelemetryCatalog.byFamily.size)
    }

    @Test
    fun detectsVendorFamiliesAccurately() {
        assertEquals(TelemetryVendorFamily.COLOR_OS, TelemetryCatalog.detectVendorFamily("OnePlus", "OnePlus"))
        assertEquals(TelemetryVendorFamily.COLOR_OS, TelemetryCatalog.detectVendorFamily("OPPO", "OPPO"))
        assertEquals(TelemetryVendorFamily.COLOR_OS, TelemetryCatalog.detectVendorFamily("realme", "OPLUS"))
        assertEquals(TelemetryVendorFamily.XIAOMI, TelemetryCatalog.detectVendorFamily("Xiaomi", "Xiaomi"))
        assertEquals(TelemetryVendorFamily.XIAOMI, TelemetryCatalog.detectVendorFamily("Redmi", "Xiaomi"))
        assertEquals(TelemetryVendorFamily.XIAOMI, TelemetryCatalog.detectVendorFamily("POCO", "Xiaomi"))
        assertEquals(TelemetryVendorFamily.VIVO, TelemetryCatalog.detectVendorFamily("vivo", "vivo"))
        assertEquals(TelemetryVendorFamily.VIVO, TelemetryCatalog.detectVendorFamily("iQOO", "vivo"))
        // Legacy Honor devices report HUAWEI as manufacturer: must still match HONOR.
        assertEquals(TelemetryVendorFamily.HONOR, TelemetryCatalog.detectVendorFamily("HONOR", "HUAWEI"))
        assertEquals(TelemetryVendorFamily.HUAWEI, TelemetryCatalog.detectVendorFamily("HUAWEI", "HUAWEI"))
        assertEquals(TelemetryVendorFamily.FLYME, TelemetryCatalog.detectVendorFamily("Meizu", "Meizu"))
        assertEquals(TelemetryVendorFamily.MOTOROLA, TelemetryCatalog.detectVendorFamily("motorola", "motorola"))
        assertEquals(TelemetryVendorFamily.MOTOROLA, TelemetryCatalog.detectVendorFamily("Lenovo", "Lenovo"))
        assertEquals(TelemetryVendorFamily.NUBIA, TelemetryCatalog.detectVendorFamily("nubia", "nubia"))
        assertEquals(TelemetryVendorFamily.NUBIA, TelemetryCatalog.detectVendorFamily("REDMAGIC", "ZTE"))
        assertNull(TelemetryCatalog.detectVendorFamily("google", "Google"))
        assertNull(TelemetryCatalog.detectVendorFamily("", ""))
    }
}
