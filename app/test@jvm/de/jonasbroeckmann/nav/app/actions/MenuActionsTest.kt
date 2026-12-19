package de.jonasbroeckmann.nav.app.actions

import de.jonasbroeckmann.nav.FullContextSpec
import de.jonasbroeckmann.nav.app.App
import de.jonasbroeckmann.nav.performInputs
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

/**
 * Tests covering the menu actions defined in [MenuActions] and their interaction with
 * the normal‑mode key actions that open the menu and submit the selected action.
 */
class MenuActionsTest : FullContextSpec({
    test("'Run command here' menu action sets command to empty when not typing a command") {
        App.runWithExitCode {
            main {
                // Initially no command is being typed
                state.command shouldBe null
                // Open the menu – this should make the menu visible
                performInputs(config.keys.menu.down)
                state.isMenuOpen shouldBe true
                // The first menu action should be the "Run command here" placeholder
                with(state) { currentMenuAction?.description() } shouldBe "Run command here"
                // Submitting (Enter) should invoke the action which sets an empty command string
                performInputs(config.keys.submit)
                state.command shouldBe ""
            }
        }
    }

    test("command input menu action clears an empty command when typing command") {
        App.runWithExitCode {
            main {
                // Start typing a command – an empty string still counts as typing
                updateState { withCommand("") }
                state.command shouldBe ""
                state.isTypingCommand shouldBe true
                // Open the menu – now the visible action is the command input action
                performInputs(config.keys.menu.down)
                state.isMenuOpen shouldBe true
                // Description contains the hint text for typing a command
                with(state) { currentMenuAction?.description() } shouldContain "type command"
                // Submitting (Enter) should clear the command (set to null) because the command is blank
                performInputs(config.keys.submit)
                state.command shouldBe null
            }
        }
    }
})
