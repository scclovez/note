package com.scclovez.note.domain

object HashtagParser {

    // Matches #tag at start of text or preceded by whitespace.
    // Supports Unicode letters (including CJK), digits, underscore, hyphen, and nested slash.
    private val HASHTAG_REGEX = Regex("""(^|\s)#([\p{L}\p{N}_\-/]+)""")
    private val TAG_CHAR_REGEX = Regex("""[\p{L}\p{N}_\-/]""")

    data class TagMatch(
        val name: String,
        val start: Int,
        val endExclusive: Int
    )

    data class ActiveHashtagQuery(
        val query: String,
        val hashStart: Int,
        val cursorEnd: Int
    )

    fun extractMatches(text: String): List<TagMatch> {
        if (text.isEmpty()) return emptyList()
        val matches = mutableListOf<TagMatch>()
        for (result in HASHTAG_REGEX.findAll(text)) {
            val prefixGroup = result.groups[1]
            val tagGroup = result.groups[2] ?: continue
            val rawName = tagGroup.value.trim('/')
            if (rawName.isEmpty()) continue
            val hashStart = (prefixGroup?.range?.last ?: -1) + 1
            val end = hashStart + 1 + rawName.length
            matches += TagMatch(name = rawName, start = hashStart, endExclusive = end)
        }
        return matches
    }

    fun extractTags(text: String): List<String> {
        if (text.isEmpty()) return emptyList()
        return extractMatches(text).map { it.name }.distinct()
    }

    fun findActiveHashtag(text: String, cursorPosition: Int): ActiveHashtagQuery? {
        if (text.isEmpty() || cursorPosition <= 0) return null
        val safeCursor = cursorPosition.coerceAtMost(text.length)
        var index = safeCursor - 1
        while (index >= 0) {
            val ch = text[index]
            if (ch == '#') {
                val validBoundary = index == 0 || text[index - 1].isWhitespace()
                if (!validBoundary) return null
                val query = text.substring(index + 1, safeCursor)
                return ActiveHashtagQuery(query = query, hashStart = index, cursorEnd = safeCursor)
            }
            if (!TAG_CHAR_REGEX.matches(ch.toString())) {
                return null
            }
            index--
        }
        return null
    }

    fun applyHashtagSuggestion(
        text: String,
        active: ActiveHashtagQuery,
        tagName: String
    ): Pair<String, Int> {
        val safeStart = active.hashStart.coerceIn(0, text.length)
        val safeEnd = active.cursorEnd.coerceIn(safeStart, text.length)
        val cleanTag = tagName.trim().removePrefix("#").trim()
        val tail = text.substring(safeEnd)
        val needsSpace = tail.isEmpty() || !tail[0].isWhitespace()
        val inserted = if (needsSpace) "#$cleanTag " else "#$cleanTag"
        val updated = text.substring(0, safeStart) + inserted + tail
        val newCursor = safeStart + inserted.length
        return updated to newCursor
    }
}
