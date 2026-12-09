package com.scclovez.note.domain

object HashtagParser {

    // Matches #tag at start of text or preceded by whitespace.
    // Supports Unicode letters (including CJK), digits, underscore, hyphen, and nested slash.
    private val HASHTAG_REGEX = Regex("""(^|\s)#([\p{L}\p{N}_\-/]+)""")

    data class TagMatch(
        val name: String,
        val start: Int,
        val endExclusive: Int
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
}
