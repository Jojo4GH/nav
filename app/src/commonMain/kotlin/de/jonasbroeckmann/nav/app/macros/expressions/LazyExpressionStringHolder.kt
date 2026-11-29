package de.jonasbroeckmann.nav.app.macros.expressions

import de.jonasbroeckmann.nav.app.macros.templates.MacroTemplate
import de.jonasbroeckmann.nav.app.macros.templates.TemplateString

internal class LazyExpressionStringHolder(getter: () -> String) : ExpressionStringHolder {
    override val expressionString: ExpressionString by lazy { ExpressionString(getter()) }
    override val templateString: TemplateString by lazy { MacroTemplate.Companion(MacroTemplate.Placeholder(this)).templateString }

    override fun toString(): String = templateString.raw
}
