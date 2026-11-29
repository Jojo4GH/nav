package de.jonasbroeckmann.nav.app.macros.context

import de.jonasbroeckmann.nav.app.macros.MacroEvaluable
import de.jonasbroeckmann.nav.app.macros.MacroTraceContext
import de.jonasbroeckmann.nav.app.macros.components.MacroCallable
import de.jonasbroeckmann.nav.app.macros.expressions.MacroExpressionNew
import de.jonasbroeckmann.nav.app.macros.values.MacroValue

interface MacroCaller {
    context(_: MacroTraceContext)
    fun call(
        parameters: Iterable<Pair<MacroExpressionNew, MacroEvaluable<MacroValue?>>>? = emptyList(),
        capture: Iterable<Pair<MacroExpressionNew, MacroEvaluable<MacroValue?>>>? = emptyList(),
        returnToRoot: Boolean = true,
        callable: MacroCallable
    )
}
