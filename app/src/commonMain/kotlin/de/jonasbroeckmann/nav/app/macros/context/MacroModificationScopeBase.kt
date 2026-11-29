package de.jonasbroeckmann.nav.app.macros.context

import de.jonasbroeckmann.nav.app.FullContext
import de.jonasbroeckmann.nav.app.macros.components.KnownMacroProperty
import de.jonasbroeckmann.nav.app.macros.components.Macro
import de.jonasbroeckmann.nav.app.macros.values.MacroValueStorageType
import de.jonasbroeckmann.nav.app.macros.values.MutableMacroValueStorage
import de.jonasbroeckmann.nav.app.state.StateProvider
import de.jonasbroeckmann.nav.app.state.StateUpdater

open class MacroModificationScopeBase(
    fullContext: FullContext,
    stateProvider: StateProvider,
    stateUpdater: StateUpdater,
    sessionContext: MacroSessionContext,
    macroId: Macro.Id?,
    override val sharedLocalStorage: MutableMacroValueStorage
) :
    MacroEvaluationScopeBase(
        fullContext = fullContext,
        stateProvider = stateProvider,
        sessionContext = sessionContext,
        macroId = macroId,
        sharedLocalStorage = sharedLocalStorage
    ),
    MacroModificationScope,
    StateUpdater by stateUpdater {
    override val knownMacroPropertyStorage: MutableMacroValueStorage = KnownMacroProperty.Storage.Mutable(this)

    override fun storageForType(type: MacroValueStorageType?): MutableMacroValueStorage? {
        return when (type) {
            null, PrivateLocal -> localStorage
            PrivateSession -> sessionContext.privateSessionStorage(idWarnIfNull() ?: return null)
            PrivatePersistent -> sessionContext.privatePersistentStorage(idWarnIfNull() ?: return null)
            SharedLocal -> sharedLocalStorage
            SharedSession -> sessionContext.sharedSessionStorage
            SharedPersistent -> sessionContext.sharedPersistentStorage
            Property -> knownMacroPropertyStorage
            Environment -> sessionContext.environmentStorage
            is MacroValueStorageType.Custom -> {
                warnCustomStorageNotSupported(type)
                null
            }
        }
    }
}
