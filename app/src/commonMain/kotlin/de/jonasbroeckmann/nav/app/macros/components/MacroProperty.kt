package de.jonasbroeckmann.nav.app.macros.components

import de.jonasbroeckmann.nav.app.macros.MacroEvaluable
import de.jonasbroeckmann.nav.app.macros.MacroTraceContext
import de.jonasbroeckmann.nav.app.macros.context.MacroEvaluationScope
import de.jonasbroeckmann.nav.app.macros.context.MacroModificationScope
import de.jonasbroeckmann.nav.app.macros.expressions.ExpressionStringHolder
import de.jonasbroeckmann.nav.app.macros.expressions.MacroExpressionNew
import de.jonasbroeckmann.nav.app.macros.templates.MacroTemplate
import de.jonasbroeckmann.nav.app.macros.values.MacroValue
import de.jonasbroeckmann.nav.app.macros.values.MacroValue.Companion.stringify

interface MacroProperty : MacroEvaluable<MacroValue?>, ExpressionStringHolder {
    val name: String

    val expression: MacroExpressionNew

    override val expressionString get() = expression.expressionString

    context(_: MacroEvaluationScope)
    fun get(): MacroValue?

    context(scope: MacroEvaluationScope, traceContext: MacroTraceContext)
    override fun evaluate(): MacroValue? = get()

    interface Mutable : MacroProperty {
        context(_: MacroModificationScope)
        fun set(value: MacroValue?)

        context(_: MacroModificationScope)
        fun modify(modifier: (MacroValue?) -> MacroValue?) = set(modifier(get()))
    }

    companion object {
        private abstract class BaseMacroProperty(override val name: String) : MacroProperty {
            override val expression by lazy {
                MacroExpressionNew.Root(
                    storageType = Property,
                    key = name
                )
            }

            override val templateString by lazy {
                MacroTemplate(MacroTemplate.Placeholder(this)).templateString
            }
        }

        fun delegated(
            name: String,
            onGet: context(MacroEvaluationScope) () -> MacroValue?
        ): MacroProperty = object : BaseMacroProperty(name) {
            context(_: MacroEvaluationScope)
            override fun get() = onGet()

            override fun toString(): String = templateString.raw
        }

        fun delegated(
            name: String,
            onGet: context(MacroEvaluationScope) () -> MacroValue?,
            onSet: context(MacroModificationScope) (MacroValue?) -> Unit
        ): Mutable = object : BaseMacroProperty(name), Mutable {
            context(_: MacroEvaluationScope)
            override fun get() = onGet()

            context(_: MacroModificationScope)
            override fun set(value: MacroValue?) = onSet(value)

            override fun toString(): String = templateString.raw
        }

        fun delegatedString(
            name: String,
            onGetString: context(MacroEvaluationScope) () -> String
        ) = delegated(
            name = name,
            onGet = { MacroValue.Text(onGetString()) }
        )

        fun delegatedString(
            name: String,
            onGetString: context(MacroEvaluationScope) () -> String,
            onSetString: context(MacroModificationScope) (String) -> Unit
        ) = delegated(
            name = name,
            onGet = { MacroValue.Text(onGetString()) },
            onSet = { newValue -> onSetString(newValue.stringify(format = Textual)) }
        )

        context(scope: MacroModificationScope)
        fun MacroProperty.trySet(value: MacroValue?, printOnFail: Boolean = true) {
            if (this is Mutable) {
                set(value)
            } else {
                if (printOnFail) {
                    scope.danger("Cannot modify $name as it is not mutable.")
                }
            }
        }

        context(scope: MacroModificationScope)
        fun MacroProperty.tryModify(printOnFail: Boolean = true, modifier: (MacroValue?) -> MacroValue?) {
            if (this is Mutable) {
                modify(modifier)
            } else {
                if (printOnFail) {
                    scope.danger("Cannot modify $name as it is not mutable.")
                }
            }
        }
    }
}
