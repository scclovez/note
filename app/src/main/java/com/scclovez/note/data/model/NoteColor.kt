package com.scclovez.note.data.model

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.scclovez.note.R

enum class NoteColor(
    val id: String,
    @param:StringRes val labelRes: Int,
    val lightColor: Color,
    val darkColor: Color
) {
    DEFAULT(
        id = "DEFAULT",
        labelRes = R.string.color_default,
        lightColor = Color.Unspecified,
        darkColor = Color.Unspecified
    ),
    CORAL(
        id = "CORAL",
        labelRes = R.string.color_coral,
        lightColor = Color(0xFFFEE2E2),
        darkColor = Color(0xFF532828)
    ),
    AMBER(
        id = "AMBER",
        labelRes = R.string.color_amber,
        lightColor = Color(0xFFFEF3C7),
        darkColor = Color(0xFF4B3D1E)
    ),
    SAGE(
        id = "SAGE",
        labelRes = R.string.color_sage,
        lightColor = Color(0xFFDCFCE7),
        darkColor = Color(0xFF21412B)
    ),
    SKY(
        id = "SKY",
        labelRes = R.string.color_sky,
        lightColor = Color(0xFFDBEAFE),
        darkColor = Color(0xFF223751)
    ),
    LAVENDER(
        id = "LAVENDER",
        labelRes = R.string.color_lavender,
        lightColor = Color(0xFFEDE9FE),
        darkColor = Color(0xFF362E52)
    ),
    ROSE(
        id = "ROSE",
        labelRes = R.string.color_rose,
        lightColor = Color(0xFFFCE7F3),
        darkColor = Color(0xFF4D283E)
    ),
    SAND(
        id = "SAND",
        labelRes = R.string.color_sand,
        lightColor = Color(0xFFF5EFE6),
        darkColor = Color(0xFF3E382E)
    );

    fun containerColor(isDark: Boolean, defaultSurface: Color): Color {
        return when {
            this == DEFAULT -> defaultSurface
            isDark -> darkColor
            else -> lightColor
        }
    }

    companion object {
        fun fromId(id: String?): NoteColor {
            return entries.firstOrNull { it.id == id } ?: DEFAULT
        }
    }
}
