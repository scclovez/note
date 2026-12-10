package com.scclovez.note.data.model

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.scclovez.note.R

enum class NoteColor(
    val id: String,
    @param:StringRes val labelRes: Int,
    val lightColor: Color,
    val darkColor: Color,
    val accentLight: Color,
    val accentDark: Color
) {
    DEFAULT(
        id = "DEFAULT",
        labelRes = R.string.color_default,
        lightColor = Color.Unspecified,
        darkColor = Color.Unspecified,
        accentLight = Color.Unspecified,
        accentDark = Color.Unspecified
    ),
    CORAL(
        id = "CORAL",
        labelRes = R.string.color_coral,
        lightColor = Color(0xFFFFF1F2),
        darkColor = Color(0xFF3A2026),
        accentLight = Color(0xFFF43F5E),
        accentDark = Color(0xFFFB7185)
    ),
    AMBER(
        id = "AMBER",
        labelRes = R.string.color_amber,
        lightColor = Color(0xFFFFFBEB),
        darkColor = Color(0xFF382D19),
        accentLight = Color(0xFFD97706),
        accentDark = Color(0xFFFBBF24)
    ),
    SAGE(
        id = "SAGE",
        labelRes = R.string.color_sage,
        lightColor = Color(0xFFECFDF5),
        darkColor = Color(0xFF19342B),
        accentLight = Color(0xFF059669),
        accentDark = Color(0xFF34D399)
    ),
    SKY(
        id = "SKY",
        labelRes = R.string.color_sky,
        lightColor = Color(0xFFEFF6FF),
        darkColor = Color(0xFF1B2C45),
        accentLight = Color(0xFF2563EB),
        accentDark = Color(0xFF60A5FA)
    ),
    LAVENDER(
        id = "LAVENDER",
        labelRes = R.string.color_lavender,
        lightColor = Color(0xFFF5F3FF),
        darkColor = Color(0xFF2B2344),
        accentLight = Color(0xFF7C3AED),
        accentDark = Color(0xFFA78BFA)
    ),
    ROSE(
        id = "ROSE",
        labelRes = R.string.color_rose,
        lightColor = Color(0xFFFDF2F8),
        darkColor = Color(0xFF3B2032),
        accentLight = Color(0xFFDB2777),
        accentDark = Color(0xFFF472B6)
    ),
    SAND(
        id = "SAND",
        labelRes = R.string.color_sand,
        lightColor = Color(0xFFFAF6F0),
        darkColor = Color(0xFF312B22),
        accentLight = Color(0xFFA16207),
        accentDark = Color(0xFFD6B88D)
    );

    fun containerColor(isDark: Boolean, defaultSurface: Color): Color {
        return when {
            this == DEFAULT -> defaultSurface
            isDark -> darkColor
            else -> lightColor
        }
    }

    fun accentColor(isDark: Boolean, fallback: Color): Color {
        return when {
            this == DEFAULT -> fallback
            isDark -> accentDark
            else -> accentLight
        }
    }

    companion object {
        fun fromId(id: String?): NoteColor {
            return entries.firstOrNull { it.id == id } ?: DEFAULT
        }
    }
}
