package io.github.samolego.canta.util

/** Ordered section labels shown on the right-edge alphabet fast-scroll rail. */
val ALPHABET_INDEX_SECTIONS: List<Char> = listOf('0') + ('A'..'Z').toList() + listOf('#')

/**
 * Comparable sort key grouping digits under `'0'`, Latin letters and Chinese
 * Pinyin interleaved under `'A'..'Z'`, and all other scripts/symbols under `'#'`.
 */
data class AppSortKey(
    val section: Char,
    val sectionRank: Int,
    val sortKey: String,
) : Comparable<AppSortKey> {
    override fun compareTo(other: AppSortKey): Int {
        val rankCmp = sectionRank.compareTo(other.sectionRank)
        if (rankCmp != 0) return rankCmp
        return sortKey.compareTo(other.sortKey)
    }
}

private val WHITESPACE_REGEX = Regex("\\s+")

/** Builds a normalized [AppSortKey] from a raw label and its Latin/Pinyin transliteration. */
internal fun sortKeyFromTransliterated(raw: String, transliterated: String): AppSortKey {
    val base = transliterated.trim().ifEmpty { raw.trim() }
    val cleaned = base.replace(WHITESPACE_REGEX, " ").lowercase()
    val first = cleaned.firstOrNull()
    return when {
        first == null -> AppSortKey(section = '#', sectionRank = 27, sortKey = "")
        first in '0'..'9' -> AppSortKey(section = '0', sectionRank = 0, sortKey = cleaned)
        first in 'a'..'z' -> AppSortKey(
            section = first.uppercaseChar(),
            sectionRank = 1 + (first - 'a'),
            sortKey = cleaned,
        )
        else -> AppSortKey(section = '#', sectionRank = 27, sortKey = cleaned)
    }
}

/** Converts [text] into a Pinyin + English alphabetical [AppSortKey]. */
expect fun buildPinyinSortKey(text: String): AppSortKey
