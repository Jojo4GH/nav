package de.jonasbroeckmann.nav.app.macros.expressions

import de.jonasbroeckmann.nav.Logger
import de.jonasbroeckmann.nav.app.macros.MacroEvaluable
import de.jonasbroeckmann.nav.app.macros.MacroException
import de.jonasbroeckmann.nav.app.macros.MacroModifiable
import de.jonasbroeckmann.nav.app.macros.MacroTraceContext
import de.jonasbroeckmann.nav.app.macros.ParserException
import de.jonasbroeckmann.nav.app.macros.context.MacroEvaluationScope
import de.jonasbroeckmann.nav.app.macros.context.MacroModificationScope
import de.jonasbroeckmann.nav.app.macros.context.traceWarningOnDebug
import de.jonasbroeckmann.nav.app.macros.macroTrace
import de.jonasbroeckmann.nav.app.macros.values.MacroValue
import de.jonasbroeckmann.nav.app.macros.values.MacroValue.Companion.expectValueOfTypeOrDefault
import de.jonasbroeckmann.nav.app.macros.values.MacroValueStorageType
import me.alllex.parsus.parser.ParseError
import me.alllex.parsus.parser.ParsedValue
import me.alllex.parsus.parser.parseOrNull

//TODO rename
sealed interface MacroExpression : MacroEvaluable<MacroValue?>, ExpressionStringHolder {

    override fun toString(): String

    sealed interface Reference : MacroExpression, MacroModifiable<MacroValue?>

    data class Root(
        val storageType: MacroValueStorageType? = null,
        val key: String
    ) : Reference, ExpressionStringHolder by LazyExpressionStringHolder({ listOfNotNull(storageType?.key, key).joinToString(":") }) {
        init {
            MacroExpressionGrammar.requireIdentifier(key)
        }

        context(scope: MacroEvaluationScope, traceContext: MacroTraceContext)
        override fun evaluate(): MacroValue? = macroTrace {
            scope.storageForType(Property)?.let { knownPropertyStorage ->
                if (storageType == null && key in knownPropertyStorage) {
                    return knownPropertyStorage[key]
                }
            }
            val storage = scope.storageForType(storageType)
            if (storage == null) {
                scope.warning("Storage '$storageType' does not exist")
                return null
            }
            return storage[key]
        }

        context(scope: MacroModificationScope, traceContext: MacroTraceContext)
        override fun modify(modifier: (MacroValue?) -> MacroValue?): Unit = macroTrace {
            scope.storageForType(Property)?.let { knownPropertyStorage ->
                if (storageType == null && key in knownPropertyStorage) {
                    knownPropertyStorage.modify(key, modifier)
                    return
                }
            }
            val storage = scope.storageForType(storageType)
            if (storage == null) {
                scope.warning("Storage '$storageType' does not exist")
                return
            }
            storage.modify(key, modifier)
        }
    }

    data class Key(
        val expression: MacroExpression,
        val key: String
    ) : Reference, ExpressionStringHolder by LazyExpressionStringHolder({ "${expression.expressionString}.$key" }) {
        init {
            MacroExpressionGrammar.requireIdentifier(key)
        }

        context(scope: MacroEvaluationScope, traceContext: MacroTraceContext)
        override fun evaluate(): MacroValue? = macroTrace {
            val value = expression.evaluate()
            if (value !is MacroValue.Dictionary) return null
            return value[key]
        }

        context(scope: MacroModificationScope, traceContext: MacroTraceContext)
        override fun modify(modifier: (MacroValue?) -> MacroValue?) = macroTrace {
            expression.requireModifiable().modify {
                it.expectValueOfTypeOrDefault(MacroValue.Dictionary).updated(key, modifier)
            }
        }
    }

    data class Index(
        val expression: MacroExpression,
        val index: Int
    ) : Reference, ExpressionStringHolder by LazyExpressionStringHolder({ "${expression.expressionString}[$index]" }) {
        context(scope: MacroEvaluationScope, traceContext: MacroTraceContext)
        override fun evaluate(): MacroValue? = macroTrace {
            val value = expression.evaluate()
            if (value !is MacroValue.Array) return null
            return value[index]
        }

        context(scope: MacroModificationScope, traceContext: MacroTraceContext)
        override fun modify(modifier: (MacroValue?) -> MacroValue?) = macroTrace {
            expression.requireModifiable().modify {
                it.expectValueOfTypeOrDefault(MacroValue.Array).updated(index, modifier)
            }
        }
    }

    sealed class Function(
        val name: String,
        val arguments: List<MacroExpression>
    ) :
        MacroExpression,
        ExpressionStringHolder by LazyExpressionStringHolder({ "$name(${arguments.joinToString(", ") { it.expressionString }})" }) {

//                by LazyExpressionStringHolder({ "$name(${arguments.joinToString(", ") { it.expressionString }})" })

        init {
            MacroExpressionGrammar.requireIdentifier(name)
        }

        protected val identity = Identity(name, arguments)

        protected data class Identity(
            val name: String,
            val arguments: List<MacroExpression>
        )


//        sealed interface Unary : Function {
//            val argument1: MacroExpressionNew
//
//            sealed interface Modifiable : Unary, Reference {
//
//            }
//
//            private data class Impl(
//                override val name: String,
//                override val argument1: MacroExpressionNew
//            ) : Unary, ExpressionStringHolder by LazyExpressionStringHolder({ "$name(${argument1.expressionString})" }) {
//
//
//            }
//
//            companion object {
//                fun builder(
//                    name: String,
//                    evaluate: context(MacroEvaluationScope, MacroTraceContext) (argument1: MacroExpressionNew) -> MacroValue?
//                ): Builder.Unary = Builder(name) { argument1 ->
//                    Unary.Impl(name, argument1) {
//                        context(scope: MacroEvaluationScope, traceContext: MacroTraceContext)
//                        override fun evaluate() = macroTrace { evaluate(argument1) }
//                    }
//                }
//            }
//        }

        abstract class Unary private constructor(
            name: String,
            argument1: MacroExpression
        ) : Function(name, listOf(argument1)) {
            abstract class Modifiable private constructor(
                name: String,
                argument1: MacroExpression
            ) : Unary(name, argument1), Reference {
                companion object {
                    fun builder(
                        name: String,
                        evaluate: context(MacroEvaluationScope, MacroTraceContext) (argument1: MacroExpression) -> MacroValue?,
                        modify: context(MacroModificationScope, MacroTraceContext) (
                            argument1: MacroExpression,
                            modifier: (MacroValue?) -> MacroValue?
                        ) -> Unit
                    ): Builder.UnaryModifiable = Builder(name) { argument1 ->
                        object : Modifiable(name, argument1) {
                            context(scope: MacroEvaluationScope, traceContext: MacroTraceContext)
                            override fun evaluate() = macroTrace { evaluate(argument1) }

                            context(scope: MacroModificationScope, traceContext: MacroTraceContext)
                            override fun modify(modifier: (MacroValue?) -> MacroValue?) = macroTrace { modify(argument1, modifier) }

                            override fun equals(other: Any?) = other is Modifiable && identity == other.identity

                            override fun hashCode() = identity.hashCode()
                        }
                    }
                }
            }

            companion object {
                fun builder(
                    name: String,
                    evaluate: context(MacroEvaluationScope, MacroTraceContext) (argument1: MacroExpression) -> MacroValue?
                ): Builder.Unary = Builder(name) { argument1 ->
                    object : Unary(name, argument1) {
                        context(scope: MacroEvaluationScope, traceContext: MacroTraceContext)
                        override fun evaluate() = macroTrace { evaluate(argument1) }

                        override fun equals(other: Any?) = other is Unary && identity == other.identity

                        override fun hashCode() = identity.hashCode()
                    }
                }
            }
        }

        abstract class Binary private constructor(
            name: String,
            argument1: MacroExpression,
            argument2: MacroExpression
        ) : Function(name, listOf(argument1, argument2)) {
            companion object {
                fun builder(
                    name: String,
                    evaluate: context(MacroEvaluationScope, MacroTraceContext) (
                        argument1: MacroExpression,
                        argument2: MacroExpression
                    ) -> MacroValue?
                ): Builder.Binary = Builder(name) { argument1, argument2 ->
                    object : Binary(name, argument1, argument2) {
                        context(scope: MacroEvaluationScope, traceContext: MacroTraceContext)
                        override fun evaluate() = macroTrace { evaluate(argument1, argument2) }

                        override fun equals(other: Any?) = other is Binary && identity == other.identity

                        override fun hashCode() = identity.hashCode()
                    }
                }
            }
        }

        data class Builder<out T>(
            val name: String,
            val builder: T
        ) {
            typealias Unary = Builder<(MacroExpression) -> Function.Unary>
            typealias UnaryModifiable = Builder<(MacroExpression) -> Function.Unary.Modifiable>
            typealias Binary = Builder<(MacroExpression, MacroExpression) -> Function.Binary>
        }
    }

    companion object {
        private fun <F : Function> F.init() {
            MacroExpressionGrammar.requireIdentifier(name)
        }

        operator fun invoke(key: String) = Root(key = key)
        operator fun invoke(storageType: MacroValueStorageType?, key: String) = Root(
            storageType = storageType,
            key = key
        )

        fun parse(string: String) = when (val result = MacroExpressionGrammar.parse(string)) {
            is ParseError -> throw ParserException(result.describe())
            is ParsedValue<MacroExpression> -> result.value
        }

        fun parseOrNull(string: String) = MacroExpressionGrammar.parseOrNull(string)
    }
}

context(_: MacroTraceContext)
fun MacroExpression.requireModifiable(): MacroExpression.Reference {
    if (this is MacroExpression.Reference) return this
    throw MacroException("Expression is not writable: $this")
}

context(scope: MacroModificationScope, traceContext: MacroTraceContext)
fun MacroExpression.set(newValue: MacroValue?) = requireModifiable().modify { newValue }

context(scope: MacroModificationScope, traceContext: MacroTraceContext)
fun MacroExpression.set(newValue: String?) = set(MacroValue(newValue))

infix fun MacroExpression.key(key: String) = MacroExpression.Key(this, key)

infix fun MacroExpression.index(index: Int) = MacroExpression.Index(this, index)

infix fun MacroExpression.function(builder: MacroExpression.Function.Builder.Unary) = builder(this)

operator fun MacroExpression.Function.Builder.Unary.invoke(argument1: MacroExpression) = builder(argument1)

operator fun MacroExpression.Function.Builder.Binary.invoke(
    argument1: MacroExpression,
    argument2: MacroExpression
) = builder(argument1, argument2)

fun MacroExpression.storageTypes(): Set<MacroValueStorageType?> = when (this) {
    is MacroExpression.Root -> setOf(storageType)
    is MacroExpression.Key -> expression.storageTypes()
    is MacroExpression.Index -> expression.storageTypes()
    is MacroExpression.Function -> arguments.flatMapTo(mutableSetOf()) { it.storageTypes() }
}
