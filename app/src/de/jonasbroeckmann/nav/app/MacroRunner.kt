package de.jonasbroeckmann.nav.app

import de.jonasbroeckmann.nav.app.macros.components.Macro

interface MacroRunner {
    suspend fun runMacro(macro: Macro): Boolean
}
