package de.jonasbroeckmann.nav.app.macros.expressions

import de.jonasbroeckmann.nav.app.macros.ParserException
import de.jonasbroeckmann.nav.app.macros.values.MacroValueStorageType
import me.alllex.parsus.parser.*
import me.alllex.parsus.token.RegexToken
import me.alllex.parsus.token.regexToken
import kotlin.jvm.JvmInline

object MacroExpressionGrammar : Grammar<MacroExpressionNew>() {
    init {
        regexToken("""\s+""", ignored = true)
    }

    val identifier by regexToken("""[A-Za-z_][A-Za-z0-9_]*""")
    val number by regexToken("""\d+""") map {
        it.text.toIntOrNull() ?: throw ParserException("Invalid number: ${it.text}")
    }
    private val string by regexToken(""""([^"\\]|\\.)*"""") map {
        val raw = it.text.removeSurrounding("\"")
        buildString {
            val iterator = raw.iterator()
            while (iterator.hasNext()) {
                var c = iterator.next()
                if (c != '\\') {
                    append(c)
                    continue
                }
                if (!iterator.hasNext()) throw ParserException("Unterminated string: \"$raw\"")
                c = iterator.next()
                when (c) {
                    'n' -> append('\n')
                    'r' -> append('\r')
                    't' -> append('\t')
                    '"' -> append('"')
                    else -> append(c)
                }
            }
        }
    }
    private val dot by regexToken("""\.""")
    private val comma by regexToken(""",""")
    private val leftBracket by regexToken("""\[""")
    private val rightBracket by regexToken("""]""")
    private val leftParentheses by regexToken("""\(""")
    private val rightParentheses by regexToken("""\)""")
    private val colon by regexToken(""":""")

    private val macroExpression: Parser<MacroExpressionNew> by parser(firstTokens = setOf(identifier)) {
        val base = choose(
            functionApplication,
            expressionRoot
        )
        repeatZeroOrMore(postfix).fold(base) { expression, postfix ->
            when (postfix) {
                is Postfix.KeyAccess -> MacroExpressionNew.Key(
                    expression = expression,
                    key = postfix.key
                )
                is Postfix.IndexAccess -> MacroExpressionNew.Index(
                    expression = expression,
                    index = postfix.index
                )
            }
        }
    }

    private val storageTypePrefix by identifier and -colon map { MacroValueStorageType(it.text) }

    private val expressionRoot by maybe(storageTypePrefix) and identifier map { (storageType, key) ->
        MacroExpressionNew.Root(
            storageType = storageType,
            key = key.text
        )
    }

    private val keyAccessPostfix by -dot and identifier map { Postfix.KeyAccess(it.text) }

    private val indexAccessPostfix by -leftBracket and number and -rightBracket map { Postfix.IndexAccess(it) }

    private val postfix by keyAccessPostfix or indexAccessPostfix

    private val functionArguments by separated(
        term = macroExpression,
        separator = comma,
        allowEmpty = true
    )

    private val functionApplication by identifier and
            -leftParentheses and
            functionArguments and
            -rightParentheses map { (name, arguments) ->
                Functions[name.text, arguments] ?: throw ParserException(
                    "Function '${name.text}' with ${arguments.size} argument(s) does not exist"
                )
            }

    override val root: Parser<MacroExpressionNew> get() = macroExpression

    private sealed interface Postfix {
        @JvmInline value class KeyAccess(val key: String) : Postfix
        @JvmInline value class IndexAccess(val index: Int) : Postfix
    }

    infix fun RegexToken.matchesEntire(input: String) = match(input, 0) == input.length

    fun requireIdentifier(input: String) {
        require(identifier matchesEntire input) {
            "'$input' is not a valid identifier"
        }
    }
}
