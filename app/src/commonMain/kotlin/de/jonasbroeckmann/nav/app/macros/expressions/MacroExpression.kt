package de.jonasbroeckmann.nav.app.macros.expressions

import de.jonasbroeckmann.nav.Logger
import de.jonasbroeckmann.nav.app.macros.MacroEvaluable
import de.jonasbroeckmann.nav.app.macros.MacroException
import de.jonasbroeckmann.nav.app.macros.MacroTraceContext
import de.jonasbroeckmann.nav.app.macros.ParserException
import de.jonasbroeckmann.nav.app.macros.components.KnownMacroProperty
import de.jonasbroeckmann.nav.app.macros.components.MacroProperty.Companion.tryModify
import de.jonasbroeckmann.nav.app.macros.context.MacroEvaluationScope
import de.jonasbroeckmann.nav.app.macros.context.MacroStorageScope
import de.jonasbroeckmann.nav.app.macros.context.traceWarningOnDebug
import de.jonasbroeckmann.nav.app.macros.expressions.MacroExpressionNew.Function.Unary
import de.jonasbroeckmann.nav.app.macros.macroTrace
import de.jonasbroeckmann.nav.app.macros.templates.MacroTemplate
import de.jonasbroeckmann.nav.app.macros.templates.TemplateString
import de.jonasbroeckmann.nav.app.macros.values.MacroValue
import de.jonasbroeckmann.nav.app.macros.values.MacroValue.Text
import de.jonasbroeckmann.nav.app.macros.values.MacroValueStorageType
import me.alllex.parsus.parser.ParseError
import me.alllex.parsus.parser.ParsedValue
import me.alllex.parsus.parser.parseOrNull

data class MacroExpression(
    val storageType: MacroValueStorageType?,
    val path: MacroPathExpression
) : MacroEvaluable<MacroValue?> {
    constructor(
        storageType: MacroValueStorageType?,
        key: MacroPathExpression.Operator.Key,
        vararg operators: MacroPathExpression.Operator
    ) : this(storageType, MacroPathExpression(key, *operators))

    constructor(key: MacroPathExpression.Operator.Key, vararg operators: MacroPathExpression.Operator) : this(null, key, *operators)

    constructor(storageType: MacroValueStorageType?, key: String) : this(storageType, MacroPathExpression.Operator.Key(key))

    constructor(key: String) : this(null, key)

    val expressionString by lazy {
        ExpressionString(listOfNotNull(storageType?.key, path.unparsed).joinToString(":"))
    }

    val templateString by lazy {
        MacroTemplate(MacroTemplate.Placeholder(this)).templateString
    }

    context(scope: MacroEvaluationScope, traceContext: MacroTraceContext)
    override fun evaluate() = scope[this]

    override fun toString() = templateString.raw

    companion object {
        fun parse(string: String) = when (val result = MacroExpressionGrammar.parse(string)) {
            is ParseError -> throw ParserException(result.describe())
            is ParsedValue<MacroExpression> -> result.value
        }

        fun parseOrNull(string: String) = MacroExpressionGrammar.parseOrNull(string)
    }
}

interface TemplateStringHolder {
    val templateString: TemplateString
}

interface ExpressionStringHolder : TemplateStringHolder {
    val expressionString: ExpressionString
}

private class LazyExpressionStringHolder(getter: () -> String) : ExpressionStringHolder {
    override val expressionString: ExpressionString by lazy { ExpressionString(getter()) }
    override val templateString: TemplateString by lazy { MacroTemplate(MacroTemplate.Placeholder(this)).templateString }
}

fun interface MacroModifiable<T> {
    context(scope: MacroStorageScope, traceContext: MacroTraceContext)
    fun modify(modifier: (T) -> T)
}

sealed interface MacroExpressionNew : MacroEvaluable<MacroValue?>, ExpressionStringHolder {



    sealed interface Reference : MacroExpressionNew, MacroModifiable<MacroValue?>

    data class Root(
        val storageType: MacroValueStorageType? = null,
        val key: String
    ) : Reference, ExpressionStringHolder by LazyExpressionStringHolder({ listOfNotNull(storageType?.key, key).joinToString(":") }) {
        context(scope: MacroEvaluationScope, traceContext: MacroTraceContext)
        override fun evaluate(): MacroValue? = macroTrace {
            if (storageType is Property?) {
                KnownMacroProperty.from(key)?.get()?.let { return it }
            }
            return scope.storageForType(storageType)?.get(key)
        }

        context(scope: MacroStorageScope, traceContext: MacroTraceContext)
        override fun modify(modifier: (MacroValue?) -> MacroValue?): Unit = macroTrace {
            if (storageType is Property?) {
                val property = KnownMacroProperty.from(key)
                if (property != null) {
                    property.tryModify(printOnFail = true, modifier = modifier)
                    return
                }
            }
            scope.storageForType(storageType)?.modify(key, modifier)
        }
    }

    data class Key(
        val reference: Reference,
        val key: String
    ) : Reference, ExpressionStringHolder by LazyExpressionStringHolder({ "${reference.expressionString}.$key" }) {
        context(scope: MacroEvaluationScope, traceContext: MacroTraceContext)
        override fun evaluate(): MacroValue? = macroTrace {
            val value = reference.evaluate()
            if (value !is MacroValue.Dictionary) return null
            return value[key]
        }

        context(scope: MacroStorageScope, traceContext: MacroTraceContext)
        override fun modify(modifier: (MacroValue?) -> MacroValue?) = macroTrace {
            reference.modify { it.expectValueOfTypeOrDefault(MacroValue.Dictionary).updated(key, modifier) }
        }
    }

    data class Index(
        val reference: Reference,
        val index: Int
    ) : Reference, ExpressionStringHolder by LazyExpressionStringHolder({ "${reference.expressionString}[$index]" }) {
        context(scope: MacroEvaluationScope, traceContext: MacroTraceContext)
        override fun evaluate(): MacroValue? = macroTrace {
            val value = reference.evaluate()
            if (value !is MacroValue.Array) return null
            return value[index]
        }

        context(scope: MacroStorageScope, traceContext: MacroTraceContext)
        override fun modify(modifier: (MacroValue?) -> MacroValue?) = macroTrace {
            reference.modify { it.expectValueOfTypeOrDefault(MacroValue.Array).updated(index, modifier) }
        }
    }

    sealed class Function(
        open val name: String,
        open val arguments: List<MacroExpressionNew>
    ) :
        MacroExpressionNew,
        ExpressionStringHolder by LazyExpressionStringHolder({ "$name(${arguments.joinToString(", ") { it.expressionString }})" }) {

        abstract class Unary private constructor(
            name: String,
            argument1: MacroExpressionNew
        ) : Function(name, listOf(argument1)) {
            abstract class Modifiable private constructor(
                name: String,
                argument1: MacroExpressionNew
            ) : Unary(name, argument1), Reference {
                companion object {
                    fun builder(
                        name: String,
                        evaluate: context(MacroEvaluationScope, MacroTraceContext) (argument1: MacroExpressionNew) -> MacroValue?,
                        modify: context(MacroStorageScope, MacroTraceContext) (
                            argument1: MacroExpressionNew,
                            modifier: (MacroValue?) -> MacroValue?
                        ) -> Unit
                    ): Pair<String, (MacroExpressionNew) -> Modifiable> = name to { argument1 ->
                        object : Modifiable(name, argument1) {
                            context(scope: MacroEvaluationScope, traceContext: MacroTraceContext)
                            override fun evaluate() = macroTrace { evaluate(argument1) }

                            context(scope: MacroStorageScope, traceContext: MacroTraceContext)
                            override fun modify(modifier: (MacroValue?) -> MacroValue?) = macroTrace { modify(argument1, modifier) }
                        }
                    }
                }
            }

            companion object {
                fun builder(
                    name: String,
                    evaluate: context(MacroEvaluationScope, MacroTraceContext) (argument1: MacroExpressionNew) -> MacroValue?
                ): Pair<String, (MacroExpressionNew) -> Unary> = name to { argument1 ->
                    object : Unary(name, argument1) {
                        context(scope: MacroEvaluationScope, traceContext: MacroTraceContext)
                        override fun evaluate() = macroTrace { evaluate(argument1) }
                    }
                }
            }
        }

        abstract class Binary private constructor(
            name: String,
            argument1: MacroExpressionNew,
            argument2: MacroExpressionNew
        ) : Function(name, listOf(argument1, argument2)) {
            companion object {
                fun builder(
                    name: String,
                    evaluate: context(MacroEvaluationScope, MacroTraceContext) (
                        argument1: MacroExpressionNew,
                        argument2: MacroExpressionNew
                    ) -> MacroValue?
                ): Pair<String, (MacroExpressionNew, MacroExpressionNew) -> Binary> = name to { argument1, argument2 ->
                    object : Binary(name, argument1, argument2) {
                        context(scope: MacroEvaluationScope, traceContext: MacroTraceContext)
                        override fun evaluate() = macroTrace { evaluate(argument1, argument2) }
                    }
                }
            }
        }
    }
}

private sealed interface FunctionImplementation

private fun interface EvaluableFunction {
    context(scope: MacroEvaluationScope, traceContext: MacroTraceContext)
    fun evaluate(arguments: List<MacroValue?>): MacroValue?
}

private fun interface ModifiableFunction {
    context(scope: MacroStorageScope, traceContext: MacroTraceContext)
    fun modify(arguments: List<MacroExpressionNew>): MacroValue?
}

object Functions {
    val Size = Unary.builder(
        name = "size",
        evaluate = { argument1 ->
            val value = argument1.evaluate()
            if (value !is MacroValue.Array) return@builder null
            return@builder MacroValue(value.size.toString())
        }
    )

    val Last = Unary.Modifiable.builder(
        name = "last",
        evaluate = { argument1 ->
            val value = argument1.evaluate()
            if (value !is MacroValue.Array) return@builder null
            return@builder value.lastOrNull()
        },
        modify = { argument1, modifier ->
            argument1.requireModifiable().modify { value ->
                val current = value.expectValueOfTypeOrDefault(MacroValue.Array)
                if (current.isEmpty()) throw MacroException("Cannot set last element of empty array")
                current.updated(current.lastIndex, modifier)
            }
        }
    )

    val Next = Unary.Modifiable.builder(
        name = "next",
        evaluate = { argument1 ->
            val value = argument1.evaluate()
            if (value !is MacroValue.Array) return@builder null
            return@builder value.lastOrNull()
        },
        modify = { argument1, modifier ->
            argument1.requireModifiable().modify { value ->
                val current = value.expectValueOfTypeOrDefault(MacroValue.Array)
                current.updated(current.size, modifier)
            }
        }
    )

    val Keys = Unary.builder(
        name = "keys",
        evaluate = { argument1 ->
            val value = argument1.evaluate()
            if (value !is Dictionary) return@builder null
            return@builder MacroValue.Array(value.keys.map { Text(it) })
        }
    )

    val Values = Unary.builder(
        name = "values",
        evaluate = { argument1 ->
            val value = argument1.evaluate()
            if (value !is Dictionary) return@builder null
            return@builder MacroValue.Array(value.values.toList())
        }
    )

    val Type = Unary.builder(
        name = "type",
        evaluate = { argument1 ->
            argument1.evaluate()?.type?.name?.let { Text(it) }
        }
    )

    private val unaryByName = listOf(
        Size,
        Last,
        Next,
        Keys,
        Values,
        Type
    ).toMap()

    operator fun get(name: String, argument1: MacroExpressionNew) = unaryByName[name]?.invoke(argument1)
}

context(_: MacroTraceContext)
private fun MacroExpressionNew.requireModifiable(): MacroExpressionNew.Reference {
    if (this is MacroExpressionNew.Reference) return this
    throw MacroException("Expression is not modifiable: $this")
}

context(logger: Logger, traceContext: MacroTraceContext)
private fun <T : MacroValue> MacroValue?.expectValueOfTypeOrDefault(type: MacroValue.Type<T>): T {
    if (this == null) return type.default
    return type.safeCast(this) ?: run {
        logger.traceWarningOnDebug { "Expected ${type.name}, but is ${this.type.name}. Replacing with default value" }
        type.default
    }
}
