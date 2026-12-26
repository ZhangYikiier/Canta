package io.github.samolego.canta.util

import java.text.Collator
import java.text.Normalizer
import java.util.Locale

private val COMBINING_MARKS_REGEX = Regex("\\p{M}+")

/**
 * Thread-safe JVM/Android API 28 fallback that maps Han characters to Pinyin
 * initials using [Collator] with [Locale.CHINA] and GB2312 boundary characters.
 */
private object JvmChinaCollatorPinyin {
    private val lock = Any()
    private val collator: Collator = Collator.getInstance(Locale.CHINA).apply {
        strength = Collator.PRIMARY
    }

    private val initialBoundaries: List<Pair<Char, String>> = listOf(
        'a' to "阿",
        'b' to "芭",
        'c' to "擦",
        'd' to "搭",
        'e' to "蛾",
        'f' to "发",
        'g' to "噶",
        'h' to "哈",
        'j' to "击",
        'k' to "喀",
        'l' to "拉",
        'm' to "妈",
        'n' to "拿",
        'o' to "哦",
        'p' to "啪",
        'q' to "期",
        'r' to "然",
        's' to "撒",
        't' to "塌",
        'w' to "挖",
        'x' to "昔",
        'y' to "压",
        'z' to "匝",
    )

    fun mapHanInitial(ch: String): Char {
        synchronized(lock) {
            var low = 0
            var high = initialBoundaries.lastIndex
            var matchIndex = 0
            while (low <= high) {
                val mid = (low + high) ushr 1
                val cmp = collator.compare(ch, initialBoundaries[mid].second)
                if (cmp >= 0) {
                    matchIndex = mid
                    low = mid + 1
                } else {
                    high = mid - 1
                }
            }
            return initialBoundaries[matchIndex].first
        }
    }
}

internal fun buildJvmCollatorPinyinSortKey(text: String): AppSortKey {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return sortKeyFromTransliterated(text, "")

    val normalized = Normalizer.normalize(trimmed, Normalizer.Form.NFKD)
        .replace(COMBINING_MARKS_REGEX, "")
    val sb = StringBuilder(normalized.length)
    var index = 0
    while (index < normalized.length) {
        val cp = normalized.codePointAt(index)
        val charCount = Character.charCount(cp)
        if (Character.UnicodeScript.of(cp) == Character.UnicodeScript.HAN) {
            val ch = String(Character.toChars(cp))
            sb.append(JvmChinaCollatorPinyin.mapHanInitial(ch))
        } else {
            sb.appendCodePoint(cp)
        }
        index += charCount
    }
    return sortKeyFromTransliterated(text, sb.toString())
}
