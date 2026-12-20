package de.jonasbroeckmann.nav.app

import kotlinx.io.files.Path

interface EditorRequestScope {
    fun openInEditor(file: Path): Int?
}
