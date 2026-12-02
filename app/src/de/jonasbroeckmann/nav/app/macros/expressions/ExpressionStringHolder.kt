package de.jonasbroeckmann.nav.app.macros.expressions

import de.jonasbroeckmann.nav.app.macros.templates.TemplateStringHolder

interface ExpressionStringHolder : TemplateStringHolder {
    val expressionString: ExpressionString
}
