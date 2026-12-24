package io.github.samolego.canta

const val APP_NAME = "CantaNeo"

/** Canta's own package; it must never uninstall itself. */
const val CANTA_PACKAGE_NAME = "io.github.yikiier.canta"

/** Shizuku & Dhizuku packages; blocking destructive actions avoids locking out permissions. */
const val SHIZUKU_PACKAGE_NAME = "moe.shizuku.privileged.api"
const val DHIZUKU_PACKAGE_NAME = "com.rosan.dhizuku"
val PRIVILEGE_APP_PACKAGES = setOf(SHIZUKU_PACKAGE_NAME, DHIZUKU_PACKAGE_NAME)
