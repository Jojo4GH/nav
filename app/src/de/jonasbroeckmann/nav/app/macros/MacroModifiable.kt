package de.jonasbroeckmann.nav.app.macros

import de.jonasbroeckmann.nav.app.macros.context.MacroModificationScope

fun interface MacroModifiable<T> {
    context(scope: MacroModificationScope, traceContext: MacroTraceContext)
    fun modify(modifier: (T) -> T)
}
