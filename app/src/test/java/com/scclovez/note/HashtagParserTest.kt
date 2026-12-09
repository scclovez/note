package com.scclovez.note

import com.scclovez.note.domain.HashtagParser
import org.junit.Assert.assertEquals
import org.junit.Test

class HashtagParserTest {

    @Test
    fun extractsEnglishChineseAndNestedTags() {
        val text = "Capture #idea today #灵感 and #work/project_a\n#todo-1"
        val tags = HashtagParser.extractTags(text)
        assertEquals(listOf("idea", "灵感", "work/project_a", "todo-1"), tags)
    }

    @Test
    fun deduplicatesRepeatedTagsPreservingOrder() {
        val text = "#alpha first, then #beta, then #alpha again"
        assertEquals(listOf("alpha", "beta"), HashtagParser.extractTags(text))
    }

    @Test
    fun ignoresUrlsAndMidWordHashes() {
        val text = "Check https://example.com/page#anchor and C# or foo#bar but keep #valid"
        assertEquals(listOf("valid"), HashtagParser.extractTags(text))
    }

    @Test
    fun matchRangesMatchExactSubstring() {
        val text = "Hello #SparkNote world"
        val matches = HashtagParser.extractMatches(text)
        assertEquals(1, matches.size)
        assertEquals("#SparkNote", text.substring(matches[0].start, matches[0].endExclusive))
    }
}
