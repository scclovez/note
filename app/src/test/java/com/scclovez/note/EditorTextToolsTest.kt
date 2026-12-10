package com.scclovez.note

import com.scclovez.note.domain.MarkdownFormatAction
import com.scclovez.note.domain.MarkdownFormatHelper
import com.scclovez.note.domain.TextHistoryStack
import com.scclovez.note.domain.TextStatsHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorTextToolsTest {

    @Test
    fun wrapsAndUnwrapsBoldSelectionCleanly() {
        val wrapped = MarkdownFormatHelper.apply("Hello world", 6, 11, MarkdownFormatAction.BOLD)
        assertEquals("Hello **world**", wrapped.text)
        assertEquals(8, wrapped.selectionStart)
        assertEquals(13, wrapped.selectionEnd)

        val unwrapped = MarkdownFormatHelper.apply(
            wrapped.text,
            wrapped.selectionStart,
            wrapped.selectionEnd,
            MarkdownFormatAction.BOLD
        )
        assertEquals("Hello world", unwrapped.text)
        assertEquals(6, unwrapped.selectionStart)
        assertEquals(11, unwrapped.selectionEnd)
    }

    @Test
    fun collapsedSelectionCentersCursorInsideDelimiters() {
        val res = MarkdownFormatHelper.apply("abc", 3, 3, MarkdownFormatAction.INLINE_CODE)
        assertEquals("abc``", res.text)
        assertEquals(4, res.selectionStart)
        assertEquals(4, res.selectionEnd)
    }

    @Test
    fun togglesLinePrefixesForHeadingQuoteAndBullet() {
        val h = MarkdownFormatHelper.apply("first\nsecond", 8, 8, MarkdownFormatAction.HEADING)
        assertEquals("first\n## second", h.text)
        assertEquals(11, h.selectionStart)

        val untoggled = MarkdownFormatHelper.apply(h.text, h.selectionStart, h.selectionEnd, MarkdownFormatAction.HEADING)
        assertEquals("first\nsecond", untoggled.text)
        assertEquals(8, untoggled.selectionStart)

        val bullet = MarkdownFormatHelper.apply("item", 0, 0, MarkdownFormatAction.BULLET)
        assertEquals("- item", bullet.text)
    }

    @Test
    fun historyStackUndoAndRedoBehavior() {
        val stack = TextHistoryStack<String>(maxSize = 3)
        assertFalse(stack.canUndo)
        assertFalse(stack.canRedo)

        stack.push("v1")
        stack.push("v2")
        assertTrue(stack.canUndo)

        val u1 = stack.undo("v3")
        assertEquals("v2", u1)
        assertTrue(stack.canRedo)

        val r1 = stack.redo("v2")
        assertEquals("v3", r1)

        stack.push("v4")
        assertFalse(stack.canRedo)
        assertNull(stack.redo("v4"))
    }

    @Test
    fun textStatsCountsCjkAndEnglishWords() {
        val stats = TextStatsHelper.compute(
            title = "Hello 世界",
            content = "SparkNote 笔记",
            checklistTexts = listOf("Buy milk")
        )
        // Non-whitespace chars: Hello(5)+世界(2)+SparkNote(9)+笔记(2)+Buymilk(7) = 25
        assertEquals(25, stats.charCount)
        // Words: Hello(1) + 世(1) + 界(1) + SparkNote(1) + 笔(1) + 记(1) + Buy(1) + milk(1) = 8
        assertEquals(8, stats.wordCount)
    }
}
