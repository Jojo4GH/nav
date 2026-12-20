package de.jonasbroeckmann.nav.framework.action

import com.github.ajalt.mordant.input.InputEvent
import com.github.ajalt.mordant.rendering.TextStyle
import de.jonasbroeckmann.nav.framework.input.InputMode
import de.jonasbroeckmann.nav.framework.input.InputModeProvider

sealed interface Action<Context, Input : InputEvent?, Controller> {
    context(context: Context)
    fun description(): String

    context(context: Context)
    fun style(): TextStyle?

    context(context: Context)
    fun isHidden(): Boolean

    context(context: Context)
    fun matches(input: Input, mode: InputMode?): Boolean

    context(context: Context)
    fun isAvailable(mode: InputMode?): Boolean

    context(context: Context)
    fun isShown(mode: InputMode?) = !isHidden() && isAvailable(mode)

    context(context: Context, controller: Controller)
    suspend fun run(input: Input)
}

context(context: T)
infix fun <T : InputModeProvider, I : InputEvent?, C> Action<T, I, C>.matches(input: I) = context(context) {
    matches(input, context.inputMode)
}

inline fun <Context, Input : InputEvent?, Controller> Iterable<Action<Context, Input, Controller>>.forEachMatch(
    context: Context,
    input: Input,
    mode: InputMode?,
    onMatch: context(Context) Action<Context, Input, Controller>.() -> Unit
) = context(context) {
    forEach { action ->
        if (action.matches(input, mode)) {
            action.onMatch()
        }
    }
}

context(controller: Controller)
suspend fun <Context, Input : InputEvent?, Controller> Iterable<Action<Context, Input, Controller>>.handle(
    context: Context,
    input: Input,
    mode: InputMode?
): Boolean {
    forEachMatch(context, input, mode) {
        run(input)
        return true
    }
    return false
}
