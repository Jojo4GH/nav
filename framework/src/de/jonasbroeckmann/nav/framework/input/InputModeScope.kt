package de.jonasbroeckmann.nav.framework.input

import com.github.ajalt.mordant.input.InputEvent
import com.github.ajalt.mordant.input.KeyboardEvent

interface InputModeScope : AutoCloseable {
    val inputMode: InputMode

    suspend fun readInput(): InputEvent
}

suspend inline fun InputModeScope.captureInputEvents(block: suspend (InputEvent) -> Unit): Nothing {
    while (true) {
        block(readInput())
    }
}

suspend inline fun InputModeScope.captureKeyboardEvents(block: suspend (KeyboardEvent) -> Unit): Nothing {
    captureInputEvents {
        if (it is KeyboardEvent) {
            block(it)
        }
    }
}
