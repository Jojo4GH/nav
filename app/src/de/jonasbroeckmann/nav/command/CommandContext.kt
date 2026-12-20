package de.jonasbroeckmann.nav.command

import kotlinx.io.files.Path

data class CommandContext(
    val startingDirectory: Path,
    val options: NavCommandOptions
)
