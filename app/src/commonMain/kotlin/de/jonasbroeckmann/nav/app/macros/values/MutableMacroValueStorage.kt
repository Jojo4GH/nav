package de.jonasbroeckmann.nav.app.macros.values

import de.jonasbroeckmann.nav.app.macros.expressions.MacroPathExpression

interface MutableMacroValueStorage : MacroValueStorage {
    fun modify(key: String, modifier: (MacroValue?) -> MacroValue?)

    operator fun set(path: MacroPathExpression, newValue: MacroValue?)
}
