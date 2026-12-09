package com.scclovez.note.ui.navigation

object Routes {
    const val HOME = "home"
    const val ARCHIVE = "archive"
    const val TRASH = "trash"
    const val TAGS = "tags"
    const val SETTINGS = "settings"
    const val EDITOR = "editor"

    fun editorRoute(noteId: Long? = null, startWithChecklist: Boolean = false): String {
        val idArg = noteId ?: -1L
        return "$EDITOR?noteId=$idArg&startWithChecklist=$startWithChecklist"
    }
}
