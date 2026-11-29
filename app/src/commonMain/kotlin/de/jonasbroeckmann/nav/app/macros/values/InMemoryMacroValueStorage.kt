package de.jonasbroeckmann.nav.app.macros.values

class InMemoryMacroValueStorage(
    initial: Map<String, MacroValue> = emptyMap()
) : MutableMacroValueStorage {
    private var value = MacroValue.Dictionary(initial)

    override fun value() = value

    override fun contains(key: String): Boolean = key in value

    override fun get(key: String): MacroValue? = value[key]

    override fun set(key: String, newValue: MacroValue?) {
        if (newValue == null) {
            value -= key
        } else {
            value += (key to newValue)
        }
    }

    fun copy() = InMemoryMacroValueStorage(value)
}
