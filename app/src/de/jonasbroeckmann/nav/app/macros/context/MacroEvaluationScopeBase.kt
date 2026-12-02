package de.jonasbroeckmann.nav.app.macros.context

import de.jonasbroeckmann.nav.app.FullContext
import de.jonasbroeckmann.nav.app.macros.components.KnownMacroProperty
import de.jonasbroeckmann.nav.app.macros.components.Macro
import de.jonasbroeckmann.nav.app.macros.values.*
import de.jonasbroeckmann.nav.app.state.StateProvider

open class MacroEvaluationScopeBase(
    fullContext: FullContext,
    stateProvider: StateProvider,
    protected val sessionContext: MacroSessionContext,
    protected val macroId: Macro.Id?,
    protected open val sharedLocalStorage: MacroValueStorage
) : MacroEvaluationScope, FullContext by fullContext, StateProvider by stateProvider {
    protected open val localStorage: MutableMacroValueStorage = InMemoryMacroValueStorage()
    protected open val knownMacroPropertyStorage: MacroValueStorage = KnownMacroProperty.Storage(this)

    protected fun idWarnIfNull(): Macro.Id? {
        if (macroId == null) {
            warning("Macros without an id cannot use private (non-shared) storage")
            return null
        }
        return macroId
    }

    protected fun warnCustomStorageNotSupported(type: MacroValueStorageType.Custom) {
        warning("Custom macro storage type '${type.key}' is currently not supported")
    }

    override fun storageForType(type: MacroValueStorageType?): MacroValueStorage? {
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
