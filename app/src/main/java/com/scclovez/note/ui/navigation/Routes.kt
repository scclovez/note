package com.scclovez.note.ui.navigation

object Routes {
    const val HOME = "home"
    const val TAGS = "tags"
    const val VAULT = "vault"
    const val SETTINGS = "settings"
    const val EDITOR = "editor"

    fun editorRoute(noteId: Long? = null, startWithChecklist: Boolean = false): String {
        val idArg = noteId ?: -1L
        return "$EDITOR?noteId=$idArg&startWithChecklist=$startWithChecklist"
    }
}
