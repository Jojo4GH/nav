package de.jonasbroeckmann.nav.app.macros.expressions

import de.jonasbroeckmann.nav.app.macros.MacroException
import de.jonasbroeckmann.nav.app.macros.values.MacroValue
import de.jonasbroeckmann.nav.app.macros.values.MacroValue.Companion.expectValueOfTypeOrDefault

object MacroExpressionFunctions {
    val Size = MacroExpression.Function.Unary.builder(
        name = "size",
        evaluate = { argument1 ->
            when (val value = argument1.evaluate()) {
                is MacroValue.Array -> MacroValue(value.size.toString())
                is Dictionary -> MacroValue(value.size.toString())
                is Text -> MacroValue(value.length.toString())
                null -> null
            }
        }
    )

    val Last = MacroExpression.Function.Unary.Modifiable.builder(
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

    val Next = MacroExpression.Function.Unary.Modifiable.builder(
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

    val Keys = MacroExpression.Function.Unary.builder(
        name = "keys",
        evaluate = { argument1 ->
            val value = argument1.evaluate()
            if (value !is Dictionary) return@builder null
            return@builder MacroValue.Array(value.keys.map { MacroValue(it) })
        }
    )

    val Values = MacroExpression.Function.Unary.builder(
        name = "values",
        evaluate = { argument1 ->
            val value = argument1.evaluate()
            if (value !is Dictionary) return@builder null
            return@builder MacroValue.Array(value.values.toList())
        }
    )

    val Type = MacroExpression.Function.Unary.builder(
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
    ).associate { (name, builder) -> name to builder }

    operator fun get(name: String, argument1: MacroExpression) = unaryByName[name]?.invoke(argument1)

    operator fun get(name: String, arguments: List<MacroExpression>): MacroExpression.Function? = when (arguments.size) {
        1 -> unaryByName[name]?.invoke(arguments[0])
        else -> null
    }
}
