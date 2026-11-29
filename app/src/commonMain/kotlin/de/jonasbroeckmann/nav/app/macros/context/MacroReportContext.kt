package de.jonasbroeckmann.nav.app.macros.context

import de.jonasbroeckmann.nav.Logger
import de.jonasbroeckmann.nav.app.macros.MacroTraceContext
import de.jonasbroeckmann.nav.infoOnDebug
import de.jonasbroeckmann.nav.warningOnDebug

context(traceContext: MacroTraceContext)
private fun buildTraceMessage(message: String, includeTrace: Boolean = true): String {
    if (!includeTrace) return message
    return traceContext.buildMessageAtTrace { append(message) }
}

context(traceContext: MacroTraceContext)
fun Logger.traceInfoOnDebug(includeTrace: Boolean = true, message: () -> String) {
    infoOnDebug { buildTraceMessage(message(), includeTrace) }
}

context(traceContext: MacroTraceContext)
fun Logger.traceWarningOnDebug(includeTrace: Boolean = true, message: () -> String) {
    warningOnDebug { buildTraceMessage(message(), includeTrace) }
}

context(traceContext: MacroTraceContext)
fun Logger.traceWarning(includeTrace: Boolean = true, message: () -> String) {
    warning(buildTraceMessage(message(), includeTrace))
}
