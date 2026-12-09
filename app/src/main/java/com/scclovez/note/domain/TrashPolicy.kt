package com.scclovez.note.domain

import kotlin.math.ceil

object TrashPolicy {
    const val RETENTION_DAYS: Int = 30
    const val RETENTION_MILLIS: Long = RETENTION_DAYS * 24L * 60L * 60L * 1000L

    fun expirationCutoffMillis(nowMillis: Long): Long = nowMillis - RETENTION_MILLIS

    fun remainingDays(trashedAtMillis: Long?, nowMillis: Long = System.currentTimeMillis()): Int {
        if (trashedAtMillis == null) return RETENTION_DAYS
        val elapsed = (nowMillis - trashedAtMillis).coerceAtLeast(0L)
        val remainingMillis = (RETENTION_MILLIS - elapsed).coerceAtLeast(0L)
        val dayMillis = 24L * 60L * 60L * 1000L
        return ceil(remainingMillis.toDouble() / dayMillis.toDouble()).toInt().coerceIn(0, RETENTION_DAYS)
    }
}
