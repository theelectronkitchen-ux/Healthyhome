package com.example.ui.theme

/**
 * User-selectable appearance mode persisted locally via DataStore.
 */
enum class ThemeMode(val storageKey: String) {
    LIGHT("LIGHT"),
    DARK("DARK"),
    SYSTEM("SYSTEM");

    companion object {
        fun fromKey(raw: String?): ThemeMode = when (raw?.trim()?.uppercase()) {
            LIGHT.storageKey -> LIGHT
            DARK.storageKey -> DARK
            SYSTEM.storageKey -> SYSTEM
            else -> SYSTEM
        }

        fun resolveDarkTheme(mode: ThemeMode, systemInDarkTheme: Boolean): Boolean = when (mode) {
            LIGHT -> false
            DARK -> true
            SYSTEM -> systemInDarkTheme
        }
    }
}
