package de.jonasbroeckmann.nav.app

import de.jonasbroeckmann.nav.config.Config

interface EntryMacroRunner {
    fun runEntryMacro(entryMacro: Config.EntryMacro)
}
