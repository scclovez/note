package com.scclovez.note

import com.scclovez.note.domain.TrashPolicy
import org.junit.Assert.assertEquals
import org.junit.Test

class TrashPolicyTest {

    @Test
    fun calculatesRemainingDaysAndCutoffCorrectly() {
        val dayMs = 24L * 60L * 60L * 1000L
        val now = 100L * dayMs

        assertEquals(70L * dayMs, TrashPolicy.expirationCutoffMillis(now))
        assertEquals(30, TrashPolicy.remainingDays(now, now))
        assertEquals(15, TrashPolicy.remainingDays(now - 15L * dayMs, now))
        assertEquals(0, TrashPolicy.remainingDays(now - 31L * dayMs, now))
    }
}
