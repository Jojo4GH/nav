package de.jonasbroeckmann.nav.app.macros.values

interface MutableMacroValueStorage : MacroValueStorage {
    fun modify(key: String, modifier: (MacroValue?) -> MacroValue?) = set(key, modifier(get(key)))

    operator fun set(key: String, newValue: MacroValue?)
}
