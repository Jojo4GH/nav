package de.jonasbroeckmann.nav.app.macros.context

import de.jonasbroeckmann.nav.app.FullContext
import de.jonasbroeckmann.nav.app.macros.components.Macro
import de.jonasbroeckmann.nav.app.macros.values.InMemoryMacroValueStorage
import de.jonasbroeckmann.nav.app.macros.values.MacroValueStorage
import de.jonasbroeckmann.nav.app.macros.values.MacroValueStorageType
import de.jonasbroeckmann.nav.app.state.StateProvider

interface MacroEvaluationScope : FullContext, StateProvider {
    fun storageForType(type: MacroValueStorageType?): MacroValueStorage?

    companion {
        context(fullContext: FullContext, stateProvider: StateProvider)
        fun emptyFor(macro: Macro): MacroEvaluationScope = MacroEvaluationScopeBase(
            fullContext = fullContext,
            stateProvider = stateProvider,
            sessionContext = MacroSessionContext(
                logger = fullContext,
                configProvider = fullContext
            ),
            macroId = macro.id,
            sharedLocalStorage = InMemoryMacroValueStorage()
        )
    }
}
