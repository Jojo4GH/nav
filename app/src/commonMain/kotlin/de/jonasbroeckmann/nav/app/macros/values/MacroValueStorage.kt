package de.jonasbroeckmann.nav.app.macros.values

interface MacroValueStorage {
    fun value(): MacroValue.Dictionary

    operator fun contains(key: String): Boolean

    operator fun get(key: String): MacroValue?
}
