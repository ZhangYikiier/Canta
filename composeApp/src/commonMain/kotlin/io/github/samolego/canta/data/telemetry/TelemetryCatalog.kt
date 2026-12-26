package io.github.samolego.canta.data.telemetry

import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.telemetry_carrier_mobile
import io.github.samolego.canta.generated.resources.telemetry_carrier_telecom
import io.github.samolego.canta.generated.resources.telemetry_carrier_unicom
import io.github.samolego.canta.generated.resources.telemetry_family_color_os
import io.github.samolego.canta.generated.resources.telemetry_family_cross_vendor
import io.github.samolego.canta.generated.resources.telemetry_family_flyme
import io.github.samolego.canta.generated.resources.telemetry_family_honor
import io.github.samolego.canta.generated.resources.telemetry_family_huawei
import io.github.samolego.canta.generated.resources.telemetry_family_motorola
import io.github.samolego.canta.generated.resources.telemetry_family_nubia
import io.github.samolego.canta.generated.resources.telemetry_family_vivo
import io.github.samolego.canta.generated.resources.telemetry_family_xiaomi
import io.github.samolego.canta.generated.resources.telemetry_purpose_analytics
import io.github.samolego.canta.generated.resources.telemetry_purpose_color_dm
import io.github.samolego.canta.generated.resources.telemetry_purpose_cta
import io.github.samolego.canta.generated.resources.telemetry_purpose_flyme
import io.github.samolego.canta.generated.resources.telemetry_purpose_helper
import io.github.samolego.canta.generated.resources.telemetry_purpose_honor_dm
import io.github.samolego.canta.generated.resources.telemetry_purpose_honor_sms
import io.github.samolego.canta.generated.resources.telemetry_purpose_honor_ue
import io.github.samolego.canta.generated.resources.telemetry_purpose_hw_dm
import io.github.samolego.canta.generated.resources.telemetry_purpose_hw_sms
import io.github.samolego.canta.generated.resources.telemetry_purpose_hw_ue
import io.github.samolego.canta.generated.resources.telemetry_purpose_misight
import io.github.samolego.canta.generated.resources.telemetry_purpose_moto
import io.github.samolego.canta.generated.resources.telemetry_purpose_nubia
import io.github.samolego.canta.generated.resources.telemetry_purpose_olc
import io.github.samolego.canta.generated.resources.telemetry_purpose_onetrack
import io.github.samolego.canta.generated.resources.telemetry_purpose_vivo
import io.github.samolego.canta.generated.resources.telemetry_purpose_xm_cta
import io.github.samolego.canta.generated.resources.telemetry_purpose_xm_dm
import org.jetbrains.compose.resources.StringResource

/** Carriers served by preinstalled registration / telemetry packages. */
enum class TelemetryCarrier(val labelRes: StringResource) {
    UNICOM(Res.string.telemetry_carrier_unicom),
    TELECOM(Res.string.telemetry_carrier_telecom),
    MOBILE(Res.string.telemetry_carrier_mobile),
}

/** OEM firmware families covered by the TelemetryCleaner component directory. */
enum class TelemetryVendorFamily(val labelRes: StringResource) {
    CROSS_VENDOR(Res.string.telemetry_family_cross_vendor),
    COLOR_OS(Res.string.telemetry_family_color_os),
    XIAOMI(Res.string.telemetry_family_xiaomi),
    VIVO(Res.string.telemetry_family_vivo),
    HUAWEI(Res.string.telemetry_family_huawei),
    HONOR(Res.string.telemetry_family_honor),
    FLYME(Res.string.telemetry_family_flyme),
    MOTOROLA(Res.string.telemetry_family_motorola),
    NUBIA(Res.string.telemetry_family_nubia),
}

/** Exact package identity entry from the Eynnzerr/TelemetryCleaner checklist (MIT). */
data class TelemetryComponent(
    val packageName: String,
    val displayName: String,
    val family: TelemetryVendorFamily,
    val carriers: Set<TelemetryCarrier>,
    val purposeRes: StringResource,
    val protectedByRom: Boolean = false,
)

/**
 * Bundled OEM carrier registration & telemetry checklist sourced from
 * https://github.com/Eynnzerr/TelemetryCleaner (MIT License).
 */
object TelemetryCatalog {

    val all: List<TelemetryComponent> = listOf(
        // Cross-vendor
        TelemetryComponent(
            packageName = "com.mobiletools.systemhelper",
            displayName = "SystemHelper",
            family = TelemetryVendorFamily.CROSS_VENDOR,
            carriers = setOf(TelemetryCarrier.UNICOM),
            purposeRes = Res.string.telemetry_purpose_helper,
        ),
        // OPPO / OnePlus / realme
        TelemetryComponent(
            packageName = "com.oppo.ctautoregist",
            displayName = "CTAutoRegist",
            family = TelemetryVendorFamily.COLOR_OS,
            carriers = setOf(TelemetryCarrier.TELECOM),
            purposeRes = Res.string.telemetry_purpose_cta,
        ),
        TelemetryComponent(
            packageName = "com.coloros.regservice",
            displayName = "RegService",
            family = TelemetryVendorFamily.COLOR_OS,
            carriers = setOf(TelemetryCarrier.MOBILE),
            purposeRes = Res.string.telemetry_purpose_color_dm,
        ),
        TelemetryComponent(
            packageName = "com.oplus.olc",
            displayName = "OLC",
            family = TelemetryVendorFamily.COLOR_OS,
            carriers = emptySet(),
            purposeRes = Res.string.telemetry_purpose_olc,
            protectedByRom = true,
        ),
        // Xiaomi / Redmi / POCO
        TelemetryComponent(
            packageName = "com.xiaomi.registration",
            displayName = "AutoRegistration",
            family = TelemetryVendorFamily.XIAOMI,
            carriers = setOf(TelemetryCarrier.TELECOM),
            purposeRes = Res.string.telemetry_purpose_xm_cta,
        ),
        TelemetryComponent(
            packageName = "com.miui.dmregservice",
            displayName = "RegService",
            family = TelemetryVendorFamily.XIAOMI,
            carriers = setOf(TelemetryCarrier.MOBILE),
            purposeRes = Res.string.telemetry_purpose_xm_dm,
        ),
        TelemetryComponent(
            packageName = "com.xiaomi.security.onetrack",
            displayName = "SecurityOnetrackService",
            family = TelemetryVendorFamily.XIAOMI,
            carriers = emptySet(),
            purposeRes = Res.string.telemetry_purpose_onetrack,
        ),
        TelemetryComponent(
            packageName = "com.miui.misightservice",
            displayName = "MiSightService",
            family = TelemetryVendorFamily.XIAOMI,
            carriers = emptySet(),
            purposeRes = Res.string.telemetry_purpose_misight,
        ),
        TelemetryComponent(
            packageName = "com.miui.analytics",
            displayName = "Analytics",
            family = TelemetryVendorFamily.XIAOMI,
            carriers = emptySet(),
            purposeRes = Res.string.telemetry_purpose_analytics,
        ),
        // vivo / iQOO
        TelemetryComponent(
            packageName = "com.vivo.devicereg",
            displayName = "Device Management",
            family = TelemetryVendorFamily.VIVO,
            carriers = setOf(TelemetryCarrier.MOBILE, TelemetryCarrier.TELECOM),
            purposeRes = Res.string.telemetry_purpose_vivo,
            protectedByRom = true,
        ),
        // Huawei
        TelemetryComponent(
            packageName = "com.huawei.android.UEInfoCheck",
            displayName = "UEInfoCheck",
            family = TelemetryVendorFamily.HUAWEI,
            carriers = setOf(TelemetryCarrier.TELECOM, TelemetryCarrier.UNICOM),
            purposeRes = Res.string.telemetry_purpose_hw_ue,
        ),
        TelemetryComponent(
            packageName = "com.huawei.android.AutoRegSms",
            displayName = "AutoRegSms",
            family = TelemetryVendorFamily.HUAWEI,
            carriers = setOf(TelemetryCarrier.TELECOM),
            purposeRes = Res.string.telemetry_purpose_hw_sms,
        ),
        TelemetryComponent(
            packageName = "com.huawei.regservice",
            displayName = "RegService",
            family = TelemetryVendorFamily.HUAWEI,
            carriers = setOf(TelemetryCarrier.MOBILE),
            purposeRes = Res.string.telemetry_purpose_hw_dm,
        ),
        // Honor
        TelemetryComponent(
            packageName = "com.hihonor.android.UEInfoCheck",
            displayName = "UEInfoCheck",
            family = TelemetryVendorFamily.HONOR,
            carriers = setOf(TelemetryCarrier.TELECOM, TelemetryCarrier.UNICOM),
            purposeRes = Res.string.telemetry_purpose_honor_ue,
        ),
        TelemetryComponent(
            packageName = "com.hihonor.android.AutoRegSms",
            displayName = "AutoRegSms",
            family = TelemetryVendorFamily.HONOR,
            carriers = setOf(TelemetryCarrier.TELECOM),
            purposeRes = Res.string.telemetry_purpose_honor_sms,
        ),
        TelemetryComponent(
            packageName = "com.hihonor.regservice",
            displayName = "RegService",
            family = TelemetryVendorFamily.HONOR,
            carriers = setOf(TelemetryCarrier.MOBILE),
            purposeRes = Res.string.telemetry_purpose_honor_dm,
        ),
        // Meizu / Flyme
        TelemetryComponent(
            packageName = "com.meizu.regservice",
            displayName = "RegService",
            family = TelemetryVendorFamily.FLYME,
            carriers = setOf(TelemetryCarrier.MOBILE),
            purposeRes = Res.string.telemetry_purpose_flyme,
        ),
        // Motorola / Lenovo
        TelemetryComponent(
            packageName = "com.motorola.regservice",
            displayName = "RegService",
            family = TelemetryVendorFamily.MOTOROLA,
            carriers = setOf(TelemetryCarrier.MOBILE, TelemetryCarrier.TELECOM),
            purposeRes = Res.string.telemetry_purpose_moto,
        ),
        // Nubia / REDMAGIC
        TelemetryComponent(
            packageName = "cn.nubia.register",
            displayName = "RegisterApplication",
            family = TelemetryVendorFamily.NUBIA,
            carriers = setOf(TelemetryCarrier.TELECOM),
            purposeRes = Res.string.telemetry_purpose_nubia,
        ),
    )

    val byFamily: Map<TelemetryVendorFamily, List<TelemetryComponent>> =
        all.groupBy { it.family }

    val byPackage: Map<String, TelemetryComponent> =
        all.associateBy { it.packageName }

    val packageNames: Set<String> =
        all.mapTo(HashSet(all.size)) { it.packageName }

    /**
     * Maps Android `Build.BRAND` / `Build.MANUFACTURER` to the matching OEM family.
     * Checks Honor before Huawei so legacy Honor devices map accurately.
     */
    fun detectVendorFamily(brand: String, manufacturer: String): TelemetryVendorFamily? {
        val tokens = "$brand $manufacturer".lowercase()
        return when {
            tokens.isBlank() -> null
            "honor" in tokens || "hihonor" in tokens -> TelemetryVendorFamily.HONOR
            "huawei" in tokens -> TelemetryVendorFamily.HUAWEI
            "oppo" in tokens || "oneplus" in tokens || "realme" in tokens || "oplus" in tokens ->
                TelemetryVendorFamily.COLOR_OS
            "xiaomi" in tokens || "redmi" in tokens || "poco" in tokens || "blackshark" in tokens ->
                TelemetryVendorFamily.XIAOMI
            "vivo" in tokens || "iqoo" in tokens -> TelemetryVendorFamily.VIVO
            "meizu" in tokens || "flyme" in tokens -> TelemetryVendorFamily.FLYME
            "motorola" in tokens || "moto" in tokens || "lenovo" in tokens -> TelemetryVendorFamily.MOTOROLA
            "nubia" in tokens || "redmagic" in tokens || "zte" in tokens -> TelemetryVendorFamily.NUBIA
            else -> null
        }
    }
}
