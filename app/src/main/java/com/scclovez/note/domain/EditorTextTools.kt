package com.scclovez.note.domain

enum class MarkdownFormatAction {
    BOLD,
    ITALIC,
    STRIKE,
    INLINE_CODE,
    HEADING,
    QUOTE,
    BULLET,
    HASHTAG
}

data class FormatResult(
    val text: String,
    val selectionStart: Int,
    val selectionEnd: Int
)

object MarkdownFormatHelper {

    fun apply(
        text: String,
        selectionStart: Int,
        selectionEnd: Int,
        action: MarkdownFormatAction
    ): FormatResult {
        val minSel = minOf(selectionStart, selectionEnd).coerceIn(0, text.length)
        val maxSel = maxOf(selectionStart, selectionEnd).coerceIn(minSel, text.length)

        return when (action) {
            MarkdownFormatAction.BOLD -> wrapSelection(text, minSel, maxSel, "**", "**")
            MarkdownFormatAction.ITALIC -> wrapSelection(text, minSel, maxSel, "*", "*")
            MarkdownFormatAction.STRIKE -> wrapSelection(text, minSel, maxSel, "~~", "~~")
            MarkdownFormatAction.INLINE_CODE -> wrapSelection(text, minSel, maxSel, "`", "`")
            MarkdownFormatAction.HEADING -> toggleLinePrefix(text, minSel, maxSel, "## ")
            MarkdownFormatAction.QUOTE -> toggleLinePrefix(text, minSel, maxSel, "> ")
            MarkdownFormatAction.BULLET -> toggleLinePrefix(text, minSel, maxSel, "- ")
            MarkdownFormatAction.HASHTAG -> insertHashtagTrigger(text, minSel, maxSel)
        }
    }

    private fun wrapSelection(
        text: String,
        start: Int,
        end: Int,
        prefix: String,
        suffix: String
    ): FormatResult {
        val selected = text.substring(start, end)
        if (selected.isEmpty()) {
            val updated = text.substring(0, start) + prefix + suffix + text.substring(end)
            val cursor = start + prefix.length
            return FormatResult(updated, cursor, cursor)
        }
        val alreadyWrapped = start >= prefix.length &&
            end + suffix.length <= text.length &&
            text.substring(start - prefix.length, start) == prefix &&
            text.substring(end, end + suffix.length) == suffix

        return if (alreadyWrapped) {
            val updated = text.substring(0, start - prefix.length) +
                selected +
                text.substring(end + suffix.length)
            FormatResult(updated, start - prefix.length, end - prefix.length)
        } else {
            val updated = text.substring(0, start) + prefix + selected + suffix + text.substring(end)
            FormatResult(updated, start + prefix.length, end + prefix.length)
        }
    }

    private fun toggleLinePrefix(
        text: String,
        start: Int,
        end: Int,
        prefix: String
    ): FormatResult {
        val lineStart = text.lastIndexOf('\n', (start - 1).coerceAtLeast(0)).let { idx ->
            if (start == 0 || idx < 0) 0 else idx + 1
        }
        val lineEnd = text.indexOf('\n', lineStart).let { if (it < 0) text.length else it }
        val line = text.substring(lineStart, lineEnd)

        return if (line.startsWith(prefix)) {
            val updated = text.substring(0, lineStart) +
                line.removePrefix(prefix) +
                text.substring(lineEnd)
            val newStart = (start - prefix.length).coerceAtLeast(lineStart)
            val newEnd = (end - prefix.length).coerceAtLeast(newStart)
            FormatResult(updated, newStart, newEnd)
        } else {
            val updated = text.substring(0, lineStart) + prefix + line + text.substring(lineEnd)
            val newStart = start + prefix.length
            val newEnd = end + prefix.length
            FormatResult(updated, newStart, newEnd)
        }
    }

    private fun insertHashtagTrigger(text: String, start: Int, end: Int): FormatResult {
        val needsLeadingSpace = start > 0 && !text[start - 1].isWhitespace()
        val insertion = if (needsLeadingSpace) " #" else "#"
        val updated = text.substring(0, start) + insertion + text.substring(end)
        val cursor = start + insertion.length
        return FormatResult(updated, cursor, cursor)
    }
}

class TextHistoryStack<T>(private val maxSize: Int = 60) {
    private val undoStack = ArrayDeque<T>()
    private val redoStack = ArrayDeque<T>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun reset() {
        undoStack.clear()
        redoStack.clear()
    }

    fun push(snapshot: T) {
        if (undoStack.lastOrNull() == snapshot) return
        if (undoStack.size >= maxSize) {
            undoStack.removeFirst()
        }
        undoStack.addLast(snapshot)
        redoStack.clear()
    }

    fun undo(current: T): T? {
        if (undoStack.isEmpty()) return null
        redoStack.addLast(current)
        return undoStack.removeLast()
    }

    fun redo(current: T): T? {
        if (redoStack.isEmpty()) return null
        undoStack.addLast(current)
        return redoStack.removeLast()
    }
}

data class TextStats(
    val charCount: Int,
    val wordCount: Int
)

object TextStatsHelper {
    private val WORD_TOKEN_REGEX = Regex("""[\p{IsHan}\p{IsHiragana}\p{IsKatakana}\p{IsHangul}]|[A-Za-z0-9_]+""")

    fun compute(
        title: String,
        content: String,
        checklistTexts: List<String> = emptyList()
    ): TextStats {
        val parts = buildList {
            if (title.isNotEmpty()) add(title)
            if (content.isNotEmpty()) add(content)
            checklistTexts.filter { it.isNotEmpty() }.forEach { add(it) }
        }
        if (parts.isEmpty()) return TextStats(charCount = 0, wordCount = 0)
        val joined = parts.joinToString("\n")
        val nonWhitespaceChars = joined.count { !it.isWhitespace() }
        val words = WORD_TOKEN_REGEX.findAll(joined).count()
        return TextStats(charCount = nonWhitespaceChars, wordCount = words)
    }
}
