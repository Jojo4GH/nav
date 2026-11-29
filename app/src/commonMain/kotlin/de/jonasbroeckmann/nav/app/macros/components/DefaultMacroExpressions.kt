package de.jonasbroeckmann.nav.app.macros.components

import de.jonasbroeckmann.nav.app.macros.expressions.MacroExpressionNew

object DefaultMacroExpressions {
    val ResultDefault = MacroExpressionNew(PrivateLocal, "result")
    val ExitCode = MacroExpressionNew(PrivateLocal, "exitCode")
}
