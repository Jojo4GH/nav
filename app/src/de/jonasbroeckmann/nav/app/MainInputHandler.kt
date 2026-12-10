package de.jonasbroeckmann.nav.app

import com.github.ajalt.mordant.input.InputEvent
import com.github.ajalt.mordant.input.KeyboardEvent
import de.jonasbroeckmann.nav.Constants.BinaryName
import de.jonasbroeckmann.nav.Logger
import de.jonasbroeckmann.nav.app.state.state
import de.jonasbroeckmann.nav.framework.action.matches
import de.jonasbroeckmann.nav.printlnOnDebug
import kotlinx.io.IOException

class MainInputHandler(
    private val errorCatcher: ErrorCatcher
) {
    @Suppress("detekt:CyclomaticComplexMethod", "detekt:ReturnCount")
    context(controller: MainController)
    fun processInput(input: InputEvent) {
        if (input !is KeyboardEvent) return
        if (input.ctrl) {
            controller.printlnOnDebug { "Entering quick macro mode ..." }
            controller.updateState { inQuickMacroMode(true) }
        }
        if (controller.state.inQuickMacroMode) {
            val inputWithoutCtrl = input.copy(ctrl = false)
            for (action in controller.state.quickMacroModeActions.all) {
                if (action.matches(inputWithoutCtrl, context = state)) {
                    errorCatcher { action.run(input, context = state) }
                    controller.updateState { inQuickMacroMode(false) }
                    return
                }
            }
            if (input.key in setOf("Control", "Shift", "Alt")) {
                return
            }
            // no action matched, so we continue as normal
            controller.printlnOnDebug { "Exiting quick macro mode ..." }
            controller.updateState { inQuickMacroMode(false) }
        }
        for (action in controller.state.normalModeActions.all) {
            if (action.matches(input, context = state)) {
                errorCatcher { action.run(input, context = state) }
                return
            }
        }
        return
    }

    typealias ErrorCatcher = (throwingBlock: () -> Unit) -> Unit

    companion {
        context(logger: Logger)
        operator fun invoke() = MainInputHandler(errorCatcher = defaultErrorCatcher(logger))

        fun defaultErrorCatcher(logger: Logger): ErrorCatcher = { throwingBlock ->
            try {
                throwingBlock()
            } catch (e: IOException) {
                val msg = e.message
                when {
                    msg == null -> {
                        logger.danger("An unknown error occurred")
                        logger.info("If this should be considered a bug, please report it.")
                    }
                    msg.contains("Permission denied", ignoreCase = true) -> {
                        logger.danger(msg)
                        logger.info("Try running $BinaryName with elevated permissions :)")
                    }
                    else -> {
                        logger.danger("An unknown error occurred: $msg")
                        logger.info("If this should be considered a bug, please report it.")
                    }
                }
            }
        }
    }
}
