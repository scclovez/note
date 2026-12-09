package com.scclovez.note.data.model

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    companion object {
        fun fromName(name: String?): ThemeMode {
            return entries.firstOrNull { it.name == name } ?: SYSTEM
        }
    }
}

enum class LayoutMode {
    STAGGERED_GRID,
    LIST;

    companion object {
        fun fromName(name: String?): LayoutMode {
            return entries.firstOrNull { it.name == name } ?: STAGGERED_GRID
        }
    }
}
