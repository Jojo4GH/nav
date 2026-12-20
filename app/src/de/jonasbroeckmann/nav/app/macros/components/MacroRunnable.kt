package de.jonasbroeckmann.nav.app.macros.components

import de.jonasbroeckmann.nav.app.macros.MacroTraceContext
import de.jonasbroeckmann.nav.app.macros.context.MacroCallScope

sealed interface MacroRunnable {
    context(scope: MacroCallScope, traceContext: MacroTraceContext)
    suspend fun run()

    typealias Action = suspend context(MacroCallScope, MacroTraceContext) () -> Unit
}
