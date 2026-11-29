package de.jonasbroeckmann.nav.app.macros.expressions

import de.jonasbroeckmann.nav.app.macros.ParserException
import de.jonasbroeckmann.nav.app.macros.values.MacroValueStorageType
import me.alllex.parsus.parser.*
import me.alllex.parsus.token.RegexToken
import me.alllex.parsus.token.regexToken
import kotlin.jvm.JvmInline

object MacroExpressionGrammar : Grammar<MacroExpression>() {
    init {
        regexToken("""\s+""", ignored = true)
    }

    val identifier by regexToken("""[A-Za-z_][A-Za-z0-9_]*""")
    val number by regexToken("""\d+""") map {
        it.text.toIntOrNull() ?: throw ParserException("Invalid number: ${it.text}")
    }
    private fun quotedStringParser(char: Char) = regexToken("""$char([^$char\\]|\\.)*$char""") map {
        val raw = it.text.removeSurrounding("$char")
        buildString {
            val iterator = raw.iterator()
            while (iterator.hasNext()) {
                var c = iterator.next()
                if (c != '\\') {
                    append(c)
                    continue
                }
                if (!iterator.hasNext()) throw ParserException("Unterminated string: $char$raw$char")
                c = iterator.next()
                when (c) {
                    'n' -> append('\n')
                    'r' -> append('\r')
                    't' -> append('\t')
                    char -> append(char)
                    else -> append(c)
                }
            }
        }
    }

    private val stringSingleQuote by quotedStringParser('\'')
    private val stringDoubleQuote by quotedStringParser('"')
    private val dot by regexToken("""\.""")
    private val comma by regexToken(""",""")
    private val leftBracket by regexToken("""\[""")
    private val rightBracket by regexToken("""]""")
    private val leftParentheses by regexToken("""\(""")
    private val rightParentheses by regexToken("""\)""")
    private val colon by regexToken(""":""")

    private val identifierOrString by (identifier map { it.text}) or stringSingleQuote or stringDoubleQuote

    private val macroExpression: Parser<MacroExpression> by parser(firstTokens = identifierOrString.firstTokens) {
        val base = choose(
            functionApplication,
            expressionRoot
        )
        repeatZeroOrMore(postfix).fold(base) { expression, postfix ->
            when (postfix) {
                is Postfix.KeyAccess -> MacroExpression.Key(
                    expression = expression,
                    key = postfix.key
                )
                is Postfix.IndexAccess -> MacroExpression.Index(
                    expression = expression,
                    index = postfix.index
                )
            }
        }
    }

    private val storageTypePrefix by identifierOrString and -colon map { MacroValueStorageType(it) }

    private val expressionRoot by maybe(storageTypePrefix) and identifierOrString map { (storageType, key) ->
        MacroExpression.Root(
            storageType = storageType,
            key = key
        )
    }

    private val keyAccessPostfix by -dot and identifierOrString map { Postfix.KeyAccess(it) }

    private val indexAccessPostfix by -leftBracket and number and -rightBracket map { Postfix.IndexAccess(it) }

    private val postfix by keyAccessPostfix or indexAccessPostfix

    private val functionArguments by separated(
        term = macroExpression,
        separator = comma,
        allowEmpty = true
    )

    private val functionApplication by identifierOrString and
            -leftParentheses and
            functionArguments and
            -rightParentheses map { (name, arguments) ->
                MacroExpressionFunctions[name, arguments] ?: throw ParserException(
                    "Function '$name' with ${arguments.size} argument(s) does not exist"
                )
            }

    override val root: Parser<MacroExpression> get() = macroExpression

    private sealed interface Postfix {
        @JvmInline value class KeyAccess(val key: String) : Postfix
        @JvmInline value class IndexAccess(val index: Int) : Postfix
    }

    infix fun RegexToken.matchesEntire(input: String) = match(input, 0) == input.length
}
