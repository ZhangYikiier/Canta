package io.github.samolego.canta.util

actual fun buildPinyinSortKey(text: String): AppSortKey = sortKeyFromTransliterated(text, text)
