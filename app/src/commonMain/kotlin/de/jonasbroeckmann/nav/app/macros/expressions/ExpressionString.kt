package de.jonasbroeckmann.nav.app.macros.expressions

import de.jonasbroeckmann.nav.app.macros.MacroEvaluable
import de.jonasbroeckmann.nav.app.macros.MacroTraceContext
import de.jonasbroeckmann.nav.app.macros.ParserException
import de.jonasbroeckmann.nav.app.macros.context.MacroEvaluationScope
import de.jonasbroeckmann.nav.app.macros.context.MacroModificationScope
import de.jonasbroeckmann.nav.app.macros.templates.TemplateString
import de.jonasbroeckmann.nav.app.macros.values.MacroValue
import kotlinx.serialization.Serializable
import kotlin.jvm.JvmInline

@Serializable
@JvmInline
value class ExpressionString(val raw: String) : MacroEvaluable<MacroExpression>, CharSequence by raw {
    fun parsed(): TemplatedExpressionString {
        if (raw.isBlank()) throw ParserException("Expression strings must not be empty")
        return TemplatedExpressionString(TemplateString(raw).parsed())
    }

    fun knownUsedProperties() = parsed().knownUsedProperties

    context(scope: MacroEvaluationScope, traceContext: MacroTraceContext)
    override fun evaluate() = parsed().evaluate()

    fun tryEvaluateScopeless() = parsed().tryEvaluateScopeless()

    override fun toString() = raw

    companion object {
        val Empty = ExpressionString("")
    }
}

context(scope: MacroEvaluationScope, traceContext: MacroTraceContext)
fun ExpressionString.evaluateToValue() = evaluate().evaluate()

context(scope: MacroModificationScope, traceContext: MacroTraceContext)
fun ExpressionString.set(newValue: MacroValue?) = evaluate().set(newValue)

context(scope: MacroModificationScope, traceContext: MacroTraceContext)
fun ExpressionString.set(newValue: String?) = evaluate().set(newValue)
