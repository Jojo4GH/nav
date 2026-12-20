package de.jonasbroeckmann.nav.app

import de.jonasbroeckmann.nav.app.macros.components.Macro

interface MacroRunner {
    fun runMacro(macro: Macro): Boolean
}
