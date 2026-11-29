package de.jonasbroeckmann.nav.app.macros.values

sealed class MacroValueStorageType(open val key: String) {
    override fun toString() = key

    /**
     * This macro, current macro execution
     */
    data object PrivateLocal : MacroValueStorageType("local")

    /**
     * This macro, current nav execution
     */
    data object PrivateSession : MacroValueStorageType("session")

    /**
     * This macro, persistent storage
     */
    data object PrivatePersistent : MacroValueStorageType("persistent")

    /**
     * All macros, current macro execution
     */
    data object SharedLocal : MacroValueStorageType("local_shared")

    /**
     * All macros, current nav execution
     */
    data object SharedSession : MacroValueStorageType("session_shared")

    /**
     * All macros, persistent storage
     */
    data object SharedPersistent : MacroValueStorageType("persistent_shared")

    /**
     * Known properties
     */
    data object Property : MacroValueStorageType("property")

    /**
     * Environment variables
     */
    data object Environment : MacroValueStorageType("env")

    /**
     * Custom storage key
     */
    data class Custom(override val key: String) : MacroValueStorageType(key)

    companion object {
        operator fun invoke(key: String) = when (key) {
            PrivateLocal.key -> PrivateLocal
            PrivateSession.key -> PrivateSession
            PrivatePersistent.key -> PrivatePersistent
            SharedLocal.key -> SharedLocal
            SharedSession.key -> SharedSession
            SharedPersistent.key -> SharedPersistent
            Property.key -> Property
            Environment.key -> Environment
            else -> Custom(key)
        }

        val MacroValueStorageType?.isLocal get() = this is PrivateLocal?
    }
}
