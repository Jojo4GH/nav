package de.jonasbroeckmann.nav.app.macros.context

import de.jonasbroeckmann.nav.app.macros.MacroTraceContext
import de.jonasbroeckmann.nav.app.macros.components.Macro
import de.jonasbroeckmann.nav.framework.ui.dialog.DialogOptions
import de.jonasbroeckmann.nav.framework.ui.dialog.DialogShowScope

interface MacroCallScope : MacroRunContext, MacroModificationScope, MacroCaller {
    val rootContext: MacroRunContext
    val parentCall: MacroCallScope?
    val currentMacro: Macro

    fun doReturn(): Nothing

    context(_: MacroTraceContext)
    suspend fun <R> showMacroDialog(options: DialogOptions = DialogOptions(), block: suspend DialogShowScope.() -> R): R
}
