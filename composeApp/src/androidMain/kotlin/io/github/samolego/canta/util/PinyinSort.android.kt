package io.github.samolego.canta.util

import android.icu.text.Transliterator
import android.os.Build
import androidx.annotation.RequiresApi

@RequiresApi(Build.VERSION_CODES.Q)
private object AndroidIcuPinyin {
    private val lock = Any()
    private val transliterator: Transliterator by lazy {
        Transliterator.getInstance("Han-Latin; NFKD; [:Nonspacing Mark:] Remove; NFC")
    }

    fun transliterate(text: String): String = synchronized(lock) {
        transliterator.transliterate(text)
    }
}

actual fun buildPinyinSortKey(text: String): AppSortKey {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val transliterated = runCatching { AndroidIcuPinyin.transliterate(text) }.getOrNull()
        if (transliterated != null) {
            return sortKeyFromTransliterated(text, transliterated)
        }
    }
    return buildJvmCollatorPinyinSortKey(text)
}
