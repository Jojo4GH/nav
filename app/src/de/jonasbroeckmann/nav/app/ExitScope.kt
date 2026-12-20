package de.jonasbroeckmann.nav.app

import kotlinx.io.files.Path

interface ExitScope {
    fun exit(exitCode: ExitCode = 0, atDirectory: Path? = null): Nothing
}

typealias ExitCode = Int
