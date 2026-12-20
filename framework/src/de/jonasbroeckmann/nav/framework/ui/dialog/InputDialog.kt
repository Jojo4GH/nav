package de.jonasbroeckmann.nav.framework.ui.dialog

import com.github.ajalt.mordant.input.KeyboardEvent
import com.github.ajalt.mordant.rendering.Widget
import de.jonasbroeckmann.nav.framework.input.captureKeyboardEvents
import de.jonasbroeckmann.nav.framework.utils.StateManager

suspend fun <T, R> DialogShowScope.inputDialog(
    initialState: T,
    onInput: suspend DialogController<T, R>.(KeyboardEvent) -> Unit,
    build: T.() -> Widget
): R = DialogControllerImpl<T, R>(initialState).run {
    consumeState { render(build(it)) }
    captureKeyboardEvents { input ->
        onInput(input)
        consumeState { render(build(it)) }
    }
}

private class DialogControllerImpl<T, R>(
    initialState: T
) : DialogController<T, R> {
    private val stateManager = StateManager(initialState)

    override var state by stateManager
        private set

    fun consumeState(onNewState: (T) -> Unit) = stateManager.consume(onNewState)

    override fun updateState(update: T.() -> T) {
        state = state.update()
    }

    override fun dismissDialog(value: R): Nothing = throw DismissEvent(value)

    suspend fun run(block: suspend DialogControllerImpl<T, R>.() -> Nothing): R {
        try {
            block()
        } catch (e: DismissEvent) {
            @Suppress("UNCHECKED_CAST")
            return e.toReturn as R
        }
    }

    private class DismissEvent(val toReturn: Any?) : Throwable()
}
