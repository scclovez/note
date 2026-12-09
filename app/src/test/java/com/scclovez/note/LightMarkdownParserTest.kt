package com.scclovez.note

import androidx.compose.ui.graphics.Color
import com.scclovez.note.domain.LightMarkdownParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LightMarkdownParserTest {

    @Test
    fun editorHighlightingPreservesOriginalLengthAndContent() {
        val source = "# Title\n> quote\n**bold** *italic* ~~old~~ `code` #tag"
        val highlighted = LightMarkdownParser.toEditorHighlightedString(
            source = source,
            tagColor = Color.Blue,
            codeBgColor = Color.Gray,
            syntaxMutedColor = Color.LightGray,
            quoteColor = Color.DarkGray
        )
        assertEquals(source, highlighted.text)
        assertTrue(highlighted.spanStyles.isNotEmpty())
    }

    @Test
    fun renderedAnnotatedStringStripsDelimitersAndPreservesText() {
        val source = "## Heading\nThis is **bold** and `inline` with #spark"
        val rendered = LightMarkdownParser.toRenderedAnnotatedString(
            source = source,
            tagColor = Color.Blue,
            codeBgColor = Color.Gray,
            quoteColor = Color.DarkGray
        )
        assertEquals("Heading\nThis is bold and inline with #spark", rendered.text)
        assertTrue(rendered.spanStyles.isNotEmpty())
    }
}
