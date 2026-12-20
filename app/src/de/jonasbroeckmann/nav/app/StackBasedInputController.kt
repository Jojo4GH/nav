package de.jonasbroeckmann.nav.app

import com.github.ajalt.mordant.input.InputEvent
import com.github.ajalt.mordant.input.KeyboardEvent
import com.github.ajalt.mordant.input.enterRawMode
import com.github.ajalt.mordant.input.isCtrlC
import com.github.ajalt.mordant.terminal.Terminal
import de.jonasbroeckmann.nav.Constants.BinaryName
import de.jonasbroeckmann.nav.Logger
import de.jonasbroeckmann.nav.framework.input.InputController
import de.jonasbroeckmann.nav.framework.input.InputMode
import de.jonasbroeckmann.nav.framework.input.InputModeScope
import de.jonasbroeckmann.nav.printlnOnDebug
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.time.Duration

internal class StackBasedInputController(
    private val logger: Logger,
    terminal: Terminal,
    private val inputTimeout: Duration,
    private val onInputModeChanged: (InputMode) -> Unit,
    private val onKeyboardEvent: (KeyboardEvent) -> Unit,
    private val onCtrlC: StackBasedInputController.() -> Unit,
    private val onInvalidTerminal: StackBasedInputController.() -> Nothing
) : InputController {
    private data class InputModeStackEntry(val mode: InputMode, val id: Int = nextId++) {
        companion {
            private var nextId = 0
        }
    }

    private data object NoInputMode : InputMode(null)

    private val inputModeStack = mutableListOf(
        InputModeStackEntry(NoInputMode)
    )

    val currentInputMode get() = inputModeStack.last().mode

    operator fun contains(mode: InputMode) = inputModeStack.any { it.mode == mode }

    override fun enterInputMode(mode: InputMode): InputModeScope {
        val previousInputMode = currentInputMode
        val stackEntry = InputModeStackEntry(mode)
        inputModeStack.add(stackEntry)
        if (previousInputMode != mode) {
            logger.printlnOnDebug { "Switching input mode $previousInputMode to $mode ..." }
            onInputModeChanged(mode)
        }
        return object : InputModeScope {
            override val inputMode get() = mode

            override suspend fun readInput() = this@StackBasedInputController.readInput()

            override fun close() {
                val topEntry = inputModeStack.lastOrNull()
                require(topEntry == stackEntry) {
                    "Cannot pop input mode stack. Expected $stackEntry but was $topEntry. Current stack: $inputModeStack"
                }
                inputModeStack.removeLast()
                if (currentInputMode != stackEntry.mode) {
                    onInputModeChanged(currentInputMode)
                    logger.printlnOnDebug { "Restored input mode from ${stackEntry.mode} to $currentInputMode" }
                }
            }
        }
    }

    private val validatedTerminal by lazy {
        if (!terminal.terminalInfo.interactive) {
            logger.danger("Cannot use $BinaryName in a non-interactive terminal")
            onInvalidTerminal()
        }
        terminal
    }

    private suspend fun readInput(): InputEvent {
        validatedTerminal.enterRawMode().use { rawMode ->
            while (true) {
                val input = try {
                    withContext(Dispatchers.IO) {
                        rawMode.readEvent(inputTimeout)
                    }
                } catch (_: RuntimeException) {
                    currentCoroutineContext().ensureActive()
                    continue // on timeout try again
                }
                logger.printlnOnDebug { "Received input event: $input" }
                if (input is KeyboardEvent) {
                    onKeyboardEvent(input)
                    if (input.isCtrlC) onCtrlC()
                }
                return input
            }
        }
    }
}
