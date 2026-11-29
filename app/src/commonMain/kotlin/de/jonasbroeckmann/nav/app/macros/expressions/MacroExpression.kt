package de.jonasbroeckmann.nav.app.macros.expressions

import de.jonasbroeckmann.nav.Logger
import de.jonasbroeckmann.nav.app.macros.MacroEvaluable
import de.jonasbroeckmann.nav.app.macros.MacroException
import de.jonasbroeckmann.nav.app.macros.MacroTraceContext
import de.jonasbroeckmann.nav.app.macros.ParserException
import de.jonasbroeckmann.nav.app.macros.context.MacroEvaluationScope
import de.jonasbroeckmann.nav.app.macros.context.MacroModificationScope
import de.jonasbroeckmann.nav.app.macros.context.traceWarningOnDebug
import de.jonasbroeckmann.nav.app.macros.macroTrace
import de.jonasbroeckmann.nav.app.macros.templates.MacroTemplate
import de.jonasbroeckmann.nav.app.macros.templates.TemplateString
import de.jonasbroeckmann.nav.app.macros.values.MacroValue
import de.jonasbroeckmann.nav.app.macros.values.MacroValueStorageType
import me.alllex.parsus.parser.ParseError
import me.alllex.parsus.parser.ParsedValue
import me.alllex.parsus.parser.parseOrNull

interface TemplateStringHolder {
    val templateString: TemplateString

    // Required for correct delegation
    override fun toString(): String // = templateString.raw
}

interface ExpressionStringHolder : TemplateStringHolder {
    val expressionString: ExpressionString
}

private class LazyExpressionStringHolder(getter: () -> String) : ExpressionStringHolder {
    override val expressionString: ExpressionString by lazy { ExpressionString(getter()) }
    override val templateString: TemplateString by lazy { MacroTemplate(MacroTemplate.Placeholder(this)).templateString }

    override fun toString(): String = templateString.raw
}

fun interface MacroModifiable<T> {
    context(scope: MacroModificationScope, traceContext: MacroTraceContext)
    fun modify(modifier: (T) -> T)
}

//TODO rename
sealed interface MacroExpressionNew : MacroEvaluable<MacroValue?>, ExpressionStringHolder {

    override fun toString(): String

    sealed interface Reference : MacroExpressionNew, MacroModifiable<MacroValue?>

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
        val expression: MacroExpressionNew,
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
        val expression: MacroExpressionNew,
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
        val arguments: List<MacroExpressionNew>
    ) :
        MacroExpressionNew,
        ExpressionStringHolder by LazyExpressionStringHolder({ "$name(${arguments.joinToString(", ") { it.expressionString }})" }) {

//                by LazyExpressionStringHolder({ "$name(${arguments.joinToString(", ") { it.expressionString }})" })

        init {
            MacroExpressionGrammar.requireIdentifier(name)
        }

        protected val identity = Identity(name, arguments)

        protected data class Identity(
            val name: String,
            val arguments: List<MacroExpressionNew>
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
                        modify: context(MacroModificationScope, MacroTraceContext) (
                            argument1: MacroExpressionNew,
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
                    evaluate: context(MacroEvaluationScope, MacroTraceContext) (argument1: MacroExpressionNew) -> MacroValue?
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
            typealias Unary = Builder<(MacroExpressionNew) -> Function.Unary>
            typealias UnaryModifiable = Builder<(MacroExpressionNew) -> Function.Unary.Modifiable>
            typealias Binary = Builder<(MacroExpressionNew, MacroExpressionNew) -> Function.Binary>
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
            is ParsedValue<MacroExpressionNew> -> result.value
        }

        fun parseOrNull(string: String) = MacroExpressionGrammar.parseOrNull(string)
    }
}

object Functions {
    val Size = MacroExpressionNew.Function.Unary.builder(
        name = "size",
        evaluate = { argument1 ->
            val value = argument1.evaluate()
            if (value !is MacroValue.Array) return@builder null
            return@builder MacroValue(value.size.toString())
        }
    )

    val Last = MacroExpressionNew.Function.Unary.Modifiable.builder(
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

    val Next = MacroExpressionNew.Function.Unary.Modifiable.builder(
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

    val Keys = MacroExpressionNew.Function.Unary.builder(
        name = "keys",
        evaluate = { argument1 ->
            val value = argument1.evaluate()
            if (value !is Dictionary) return@builder null
            return@builder MacroValue.Array(value.keys.map { MacroValue(it) })
        }
    )

    val Values = MacroExpressionNew.Function.Unary.builder(
        name = "values",
        evaluate = { argument1 ->
            val value = argument1.evaluate()
            if (value !is Dictionary) return@builder null
            return@builder MacroValue.Array(value.values.toList())
        }
    )

    val Type = MacroExpressionNew.Function.Unary.builder(
        name = "type",
        evaluate = { argument1 ->
            argument1.evaluate()?.type?.name?.let { MacroValue(it) }
        }
    )

    private val unaryByName = listOf(
        Size,
        Last,
        Next,
        Keys,
        Values,
        Type
    ).associate { it.name to it.builder }

    operator fun get(name: String, argument1: MacroExpressionNew) = unaryByName[name]?.invoke(argument1)

    operator fun get(name: String, arguments: List<MacroExpressionNew>): MacroExpressionNew.Function? = when (arguments.size) {
        1 -> unaryByName[name]?.invoke(arguments[0])
        else -> null
    }
}

context(_: MacroTraceContext)
private fun MacroExpressionNew.requireModifiable(): MacroExpressionNew.Reference {
    if (this is MacroExpressionNew.Reference) return this
    throw MacroException("Expression is not writable: $this")
}

context(logger: Logger, traceContext: MacroTraceContext)
private fun <T : MacroValue> MacroValue?.expectValueOfTypeOrDefault(type: MacroValue.Type<T>): T {
    if (this == null) return type.default
    return type.safeCast(this) ?: run {
        logger.traceWarningOnDebug { "Expected ${type.name}, but is ${this.type.name}. Replacing with default value" }
        type.default
    }
}

context(scope: MacroModificationScope, traceContext: MacroTraceContext)
fun MacroExpressionNew.set(newValue: MacroValue?) = requireModifiable().modify { newValue }

context(scope: MacroModificationScope, traceContext: MacroTraceContext)
fun MacroExpressionNew.set(newValue: String?) = set(MacroValue(newValue))

infix fun MacroExpressionNew.key(key: String) = MacroExpressionNew.Key(this, key)

infix fun MacroExpressionNew.index(index: Int) = MacroExpressionNew.Index(this, index)

infix fun MacroExpressionNew.function(builder: MacroExpressionNew.Function.Builder.Unary) = builder(this)

operator fun MacroExpressionNew.Function.Builder.Unary.invoke(argument1: MacroExpressionNew) = builder(argument1)

operator fun MacroExpressionNew.Function.Builder.Binary.invoke(
    argument1: MacroExpressionNew,
    argument2: MacroExpressionNew
) = builder(argument1, argument2)

fun MacroExpressionNew.storageTypes(): Set<MacroValueStorageType?> = when (this) {
    is MacroExpressionNew.Root -> setOf(storageType)
    is MacroExpressionNew.Key -> expression.storageTypes()
    is MacroExpressionNew.Index -> expression.storageTypes()
    is MacroExpressionNew.Function -> arguments.flatMapTo(mutableSetOf()) { it.storageTypes() }
}
