package io.github.samolego.canta.data.app

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.samolego.canta.data.bloat.BloatData

/**
 * Badge info for an app, sourced from the UAD list ([BloatData.badgeInfo])
 * or local fallbacks. Enum names stay English to match UAD JSON values;
 * [displayLabel] and [description] are localized in Simplified Chinese.
 */
enum class AppBadgeInfo(
    val icon: ImageVector,
    val badgeColor: Color,
    val displayLabel: String,
    val description: String,
) {
    RECOMMENDED(
        Icons.Default.Check,
        Color(0xFF1B8A5A),
        "推荐移除",
        "无用或负面影响较大的预装应用，或可通过应用商店轻松重新安装的应用。"
    ),
    ADVANCED(
        Icons.Default.Settings,
        Color(0xFFC77700),
        "进阶移除",
        "移除后可能影响部分冷门或次要功能，或不易在设置/应用商店恢复。也包含可被更好替代品取代的默认应用（如默认输入法、相册、桌面、音乐等）。"
    ),
    EXPERT(
        Icons.Default.Warning,
        Color(0xFFD32F2F),
        "专家谨慎",
        "移除后会影响较广泛或重要功能，但一般不影响系统基本启动。通常不会导致变砖（除非描述中特别说明），但无法 100% 保证。"
    ),
    UNSAFE(
        Icons.Default.Close,
        Color(0xFFA02080),
        "危险勿删",
        "可能破坏操作系统核心组件。移除带有“危险勿删”标志的应用有极高风险导致无法开机或无限重启。"
    ),
    SYSTEM(
        Icons.Default.Android,
        Color(0xFF5F6368),
        "系统应用",
        "设备出厂时预装在系统分区中的应用。"
    );

    companion object {
        fun byNameIgnoreCaseOrNull(input: String): AppBadgeInfo? {
            return entries.firstOrNull { it.name.equals(input, true) }
        }
    }
}
