package de.jonasbroeckmann.nav.app.macros.values

import de.jonasbroeckmann.nav.Logger
import de.jonasbroeckmann.nav.app.macros.expressions.MacroPathExpression
import de.jonasbroeckmann.nav.utils.EnvironmentVariables
import de.jonasbroeckmann.nav.utils.contains
import de.jonasbroeckmann.nav.warningOnDebug

class EnvironmentMacroValueStorage(
    private val logger: Logger
) : MutableMacroValueStorage {

    override fun contains(key: String): Boolean = key in EnvironmentVariables

    override fun get(key: String): MacroValue.Text? = EnvironmentVariables[key]?.let { MacroValue.Text(it) }

    override fun set(key: String, newValue: MacroValue?) {
        if (newValue !is MacroValue.Text?) {
            logger.warningOnDebug { "Invalid non-text value for environment variable: ${newValue.stringify()}" }
            return
        }
        EnvironmentVariables[key] = newValue?.value
    }

    override fun value() = MacroValue.Dictionary(EnvironmentVariables.get().mapValues { (_, value) -> MacroValue.Text(value) })

    private fun MacroPathExpression.environmentVariable(): String? {
        val operator = operators.singleOrNull()
        if (operator !is MacroPathExpression.Operator.Key) {
            logger.warningOnDebug { "Invalid path expression for environment variable: $this" }
            return null
        }
        return operator.key
    }

    companion object {
        context(logger: Logger)
        operator fun invoke() = EnvironmentMacroValueStorage(logger)
    }
}
