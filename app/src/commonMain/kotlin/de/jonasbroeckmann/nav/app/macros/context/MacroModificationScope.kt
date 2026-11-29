package de.jonasbroeckmann.nav.app.macros.context

import de.jonasbroeckmann.nav.app.macros.values.MacroValueStorageType
import de.jonasbroeckmann.nav.app.macros.values.MutableMacroValueStorage
import de.jonasbroeckmann.nav.app.state.StateUpdater

interface MacroModificationScope : MacroEvaluationScope, StateUpdater {
    override fun storageForType(type: MacroValueStorageType?): MutableMacroValueStorage?
}
