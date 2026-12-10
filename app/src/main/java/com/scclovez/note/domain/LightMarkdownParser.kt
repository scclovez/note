package com.scclovez.note.domain

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp

object LightMarkdownParser {

    private val BOLD_REGEX = Regex("""\*\*(.+?)\*\*""")
    private val ITALIC_REGEX = Regex("""(?<!\*)\*(?!\*)(.+?)(?<!\*)\*(?!\*)""")
    private val STRIKE_REGEX = Regex("""~~(.+?)~~""")
    private val CODE_REGEX = Regex("""`([^`\n]+)`""")
    private val HEADING_REGEX = Regex("""(?m)^(#{1,3})\s+(.+)$""")
    private val QUOTE_REGEX = Regex("""(?m)^>\s?(.*)$""")

    fun highlightPlainText(
        source: String,
        query: String,
        highlightBgColor: Color,
        highlightTextColor: Color = Color.Unspecified
    ): AnnotatedString {
        if (source.isEmpty() || query.isBlank()) return AnnotatedString(source)
        return buildAnnotatedString {
            append(source)
            applyQueryHighlights(source, query.trim(), highlightBgColor, highlightTextColor)
        }
    }

    /**
     * Builds a clean rendered AnnotatedString (for preview mode and note cards) where
     * Markdown delimiters are stripped while #tags, inline styling, and search matches are highlighted.
     */
    fun toRenderedAnnotatedString(
        source: String,
        tagColor: Color,
        codeBgColor: Color,
        quoteColor: Color,
        highlightQuery: String = "",
        highlightBgColor: Color = Color.Unspecified,
        highlightTextColor: Color = Color.Unspecified
    ): AnnotatedString {
        if (source.isEmpty()) return AnnotatedString("")

        val lines = source.split('\n')
        val built = buildAnnotatedString {
            lines.forEachIndexed { lineIndex, rawLine ->
                when {
                    rawLine.startsWith("### ") -> {
                        val start = length
                        appendInlineFormatted(rawLine.removePrefix("### "), tagColor, codeBgColor)
                        addStyle(SpanStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp), start, length)
                    }
                    rawLine.startsWith("## ") -> {
                        val start = length
                        appendInlineFormatted(rawLine.removePrefix("## "), tagColor, codeBgColor)
                        addStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 18.sp), start, length)
                    }
                    rawLine.startsWith("# ") -> {
                        val start = length
                        appendInlineFormatted(rawLine.removePrefix("# "), tagColor, codeBgColor)
                        addStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp), start, length)
                    }
                    rawLine.startsWith("> ") || rawLine == ">" -> {
                        val start = length
                        val content = rawLine.removePrefix("> ").removePrefix(">")
                        append("┃ ")
                        appendInlineFormatted(content, tagColor, codeBgColor)
                        addStyle(SpanStyle(color = quoteColor, fontStyle = FontStyle.Italic), start, length)
                    }
                    else -> {
                        appendInlineFormatted(rawLine, tagColor, codeBgColor)
                    }
                }
                if (lineIndex < lines.lastIndex) append('\n')
            }
        }

        val trimmedQuery = highlightQuery.trim()
        if (trimmedQuery.isEmpty() || highlightBgColor == Color.Unspecified) return built

        return buildAnnotatedString {
            append(built)
            applyQueryHighlights(built.text, trimmedQuery, highlightBgColor, highlightTextColor)
        }
    }

    private fun AnnotatedString.Builder.applyQueryHighlights(
        text: String,
        query: String,
        bgColor: Color,
        fgColor: Color
    ) {
        if (query.isEmpty()) return
        var startIndex = 0
        while (startIndex < text.length) {
            val found = text.indexOf(query, startIndex = startIndex, ignoreCase = true)
            if (found < 0) break
            addStyle(
                SpanStyle(
                    background = bgColor,
                    color = fgColor,
                    fontWeight = FontWeight.SemiBold
                ),
                found,
                found + query.length
            )
            startIndex = found + query.length
        }
    }

    private fun AnnotatedString.Builder.appendInlineFormatted(
        line: String,
        tagColor: Color,
        codeBgColor: Color
    ) {
        val tokenRegex = Regex("""(\*\*(.+?)\*\*|(?<!\*)\*(?!\*)(.+?)(?<!\*)\*(?!\*)|~~(.+?)~~|`([^`\n]+)`)""")
        var cursor = 0
        for (match in tokenRegex.findAll(line)) {
            if (match.range.first > cursor) {
                appendPlainWithTags(line.substring(cursor, match.range.first), tagColor)
            }
            val start = length
            when {
                match.groups[2] != null -> {
                    appendPlainWithTags(match.groups[2]!!.value, tagColor)
                    addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, length)
                }
                match.groups[3] != null -> {
                    appendPlainWithTags(match.groups[3]!!.value, tagColor)
                    addStyle(SpanStyle(fontStyle = FontStyle.Italic), start, length)
                }
                match.groups[4] != null -> {
                    appendPlainWithTags(match.groups[4]!!.value, tagColor)
                    addStyle(SpanStyle(textDecoration = TextDecoration.LineThrough), start, length)
                }
                match.groups[5] != null -> {
                    append(match.groups[5]!!.value)
                    addStyle(
                        SpanStyle(fontFamily = FontFamily.Monospace, background = codeBgColor),
                        start,
                        length
                    )
                }
            }
            cursor = match.range.last + 1
        }
        if (cursor < line.length) {
            appendPlainWithTags(line.substring(cursor), tagColor)
        }
    }

    private fun AnnotatedString.Builder.appendPlainWithTags(segment: String, tagColor: Color) {
        val baseOffset = length
        append(segment)
        for (tag in HashtagParser.extractMatches(segment)) {
            addStyle(
                SpanStyle(color = tagColor, fontWeight = FontWeight.Medium),
                baseOffset + tag.start,
                baseOffset + tag.endExclusive
            )
        }
    }

    /**
     * Non-mutating syntax highlight AnnotatedString for live editing in TextField.
     * Preserves exact character length so OffsetMapping.Identity is always safe.
     */
    fun toEditorHighlightedString(
        source: String,
        tagColor: Color,
        codeBgColor: Color,
        syntaxMutedColor: Color,
        quoteColor: Color
    ): AnnotatedString {
        if (source.isEmpty()) return AnnotatedString("")
        return buildAnnotatedString {
            append(source)

            for (match in HEADING_REGEX.findAll(source)) {
                val hashes = match.groups[1]!!
                val body = match.groups[2]!!
                addStyle(SpanStyle(color = syntaxMutedColor), hashes.range.first, hashes.range.last + 1)
                addStyle(SpanStyle(fontWeight = FontWeight.Bold), body.range.first, body.range.last + 1)
            }

            for (match in QUOTE_REGEX.findAll(source)) {
                addStyle(
                    SpanStyle(color = quoteColor, fontStyle = FontStyle.Italic),
                    match.range.first,
                    match.range.last + 1
                )
            }

            for (match in BOLD_REGEX.findAll(source)) {
                addStyle(SpanStyle(fontWeight = FontWeight.Bold), match.range.first, match.range.last + 1)
            }

            for (match in ITALIC_REGEX.findAll(source)) {
                addStyle(SpanStyle(fontStyle = FontStyle.Italic), match.range.first, match.range.last + 1)
            }

            for (match in STRIKE_REGEX.findAll(source)) {
                addStyle(SpanStyle(textDecoration = TextDecoration.LineThrough), match.range.first, match.range.last + 1)
            }

            for (match in CODE_REGEX.findAll(source)) {
                addStyle(
                    SpanStyle(fontFamily = FontFamily.Monospace, background = codeBgColor),
                    match.range.first,
                    match.range.last + 1
                )
            }

            for (tag in HashtagParser.extractMatches(source)) {
                addStyle(
                    SpanStyle(color = tagColor, fontWeight = FontWeight.SemiBold),
                    tag.start,
                    tag.endExclusive
                )
            }
        }
    }
}

class NoteEditorVisualTransformation(
    private val tagColor: Color,
    private val codeBgColor: Color,
    private val syntaxMutedColor: Color,
    private val quoteColor: Color
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val highlighted = LightMarkdownParser.toEditorHighlightedString(
            source = text.text,
            tagColor = tagColor,
            codeBgColor = codeBgColor,
            syntaxMutedColor = syntaxMutedColor,
            quoteColor = quoteColor
        )
        return TransformedText(highlighted, OffsetMapping.Identity)
    }
}
