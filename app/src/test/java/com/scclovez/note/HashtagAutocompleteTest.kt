package com.scclovez.note

import com.scclovez.note.domain.HashtagParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class HashtagAutocompleteTest {

    @Test
    fun detectsActiveHashtagAtCursor() {
        val text = "Idea #sp"
        val active = HashtagParser.findActiveHashtag(text, text.length)
        assertNotNull(active)
        assertEquals("sp", active!!.query)
        assertEquals(5, active.hashStart)
        assertEquals(8, active.cursorEnd)
    }

    @Test
    fun detectsEmptyQueryRightAfterHash() {
        val text = "#"
        val active = HashtagParser.findActiveHashtag(text, 1)
        assertNotNull(active)
        assertEquals("", active!!.query)
        assertEquals(0, active.hashStart)
    }

    @Test
    fun ignoresMidWordHashWithoutBoundary() {
        val text = "https://example.com#sec"
        assertNull(HashtagParser.findActiveHashtag(text, text.length))
    }

    @Test
    fun appliesSuggestionAndPlacesCursorAfterSpace() {
        val text = "Working on #sp today"
        val active = HashtagParser.findActiveHashtag(text, 14)!!
        val (updated, cursor) = HashtagParser.applyHashtagSuggestion(text, active, "spark")
        assertEquals("Working on #spark today", updated)
        assertEquals(17, cursor)
    }
}
