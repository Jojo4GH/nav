package de.jonasbroeckmann.nav.app.actions

import de.jonasbroeckmann.nav.app.*
import de.jonasbroeckmann.nav.app.macros.components.Macro.Companion.computeCondition
import de.jonasbroeckmann.nav.app.macros.components.Macro.Companion.computeKeyDescription
import de.jonasbroeckmann.nav.app.macros.components.Macro.Companion.computeStyle
import de.jonasbroeckmann.nav.app.state.Entry.Type.Directory
import de.jonasbroeckmann.nav.app.state.Entry.Type.RegularFile
import de.jonasbroeckmann.nav.app.state.State
import de.jonasbroeckmann.nav.app.state.updateState
import de.jonasbroeckmann.nav.framework.action.KeyAction
import de.jonasbroeckmann.nav.framework.action.KeyActions
import de.jonasbroeckmann.nav.framework.input.InputMode
import de.jonasbroeckmann.nav.framework.semantics.autocomplete
import de.jonasbroeckmann.nav.framework.semantics.updateTextField
import de.jonasbroeckmann.nav.utils.Paths

@Suppress("unused")
class NormalModeActions(context: FullContext) : KeyActions<State, MainController, Unit>(InputMode.Normal), FullContext by context {
    val menuSubmit = registerKeyAction(
        config.keys.submit,
        condition = { isMenuOpen },
        action = { currentMenuAction?.run(null) }
    )

    val normalModeMacroActions = macros.mapNotNull { macro ->
        if (!macro.enabled) return@mapNotNull null
        if (macro.key == null) return@mapNotNull null
        registerKeyAction(
            macro.key,
            description = { macro.computeKeyDescription() },
            style = { macro.computeStyle() },
            hidden = { macro.hideKey },
            condition = { macro.computeCondition() },
            action = { contextOf<MainController>().runMacro(macro) }
        )
    }

    val cursorUp = registerKeyAction(
        config.keys.cursor.up,
        condition = { filteredItems.isNotEmpty() },
        action = { updateState { withCursorShifted(-1) } }
    )
    val cursorDown = registerKeyAction(
        config.keys.cursor.down,
        condition = { filteredItems.isNotEmpty() },
        action = { updateState { withCursorShifted(+1) } }
    )
    val cursorHome = registerKeyAction(
        config.keys.cursor.home,
        condition = { filteredItems.isNotEmpty() },
        action = { updateState { withCursor(0) } }
    )
    val cursorEnd = registerKeyAction(
        config.keys.cursor.end,
        condition = { filteredItems.isNotEmpty() },
        action = { updateState { withCursor(filteredItems.lastIndex) } }
    )

    val navigateUp = registerKeyAction(
        config.keys.nav.up,
        condition = { directory.parent != null },
        action = { updateState { navigatedUp() } }
    )
    val navigateInto = registerKeyAction(
        config.keys.nav.into,
        condition = { currentItem?.type == Directory || currentItem?.linkTarget?.targetEntry?.type == Directory },
        action = { updateState { navigatedTo(currentItem?.path) } }
    )
    val navigateOpen = registerKeyAction(
        config.keys.nav.open,
        description = { "open in ${editorCommand ?: "editor"}" },
        style = { styles.file },
        condition = { currentItem?.type == RegularFile || currentItem?.linkTarget?.targetEntry?.type == RegularFile },
        action = {
            contextOf<MainController>().openInEditor(
                currentItem?.path ?: throw IllegalStateException("Cannot open file")
            )
        }
    )

    val discardCommand = registerKeyAction(
        config.keys.cancel,
        description = { "discard command" },
        condition = { isTypingCommand },
        action = { updateState { withCommand(null) } }
    )

    val autocompleteFilter = registerKeyAction(
        config.keys.filter.autocomplete, config.keys.filter.autocomplete.copy(shift = true),
        description = { "autocomplete" },
        condition = { unfilteredItems.isNotEmpty() },
        action = { input ->
            updateState {
                val (newState, autoNavigate) = autocomplete(
                    autocompleteOn = { path.name },
                    autocomplete = config.autocomplete,
                    invertDirection = input.shift
                )
                if (autoNavigate != null) {
                    newState.navigatedTo(autoNavigate.path)
                } else {
                    newState
                }
            }
        }
    )
    val clearFilter = registerKeyAction(
        config.keys.filter.clear,
        description = { "clear filter" },
        condition = { filter.isNotEmpty() },
        action = { updateState { withFilter("") } }
    )

    val exitMenu = registerKeyAction(
        config.keys.cancel,
        description = { "close menu" },
        condition = { isMenuOpen },
        action = { updateState { withMenuCursor(-1) } }
    )
    val closeMenu = registerKeyAction(
        config.keys.menu.up,
        description = { "close menu" },
        condition = { isMenuOpen && menuCursor == 0 },
        action = { updateState { withMenuCursor(-1) } }
    )
    val openMenu = registerKeyAction(
        config.keys.menu.down,
        description = { "more" },
        condition = { !isMenuOpen },
        action = { updateState { withMenuCursor(0) } }
    )
    val menuDown = registerKeyAction(
        config.keys.menu.down,
        condition = { isMenuOpen && menuCursor < shownMenuActions.lastIndex },
        action = { updateState { withMenuCursor(menuCursor + 1) } }
    )
    val menuUp = registerKeyAction(
        config.keys.menu.up,
        condition = { isMenuOpen && menuCursor > 0 },
        action = { updateState { withMenuCursor(menuCursor - 1) } }
    )

    val exitCD = registerKeyAction(
        config.keys.submit,
        description = { "exit here" },
        style = { styles.path },
        hidden = { directory == Paths.WorkingDirectory },
        condition = { true },
        action = { contextOf<MainController>().exit(atDirectory = directory) }
    )
    val exit = registerKeyAction(
        config.keys.cancel,
        description = { "exit" },
        condition = { true },
        action = { contextOf<MainController>().exit() }
    )

    val inputCommand = registerKeyAction(
        KeyAction(
            keys = null,
            hidden = { true },
            condition = { isTypingCommand },
            action = { input ->
                input.updateTextField(
                    current = command ?: "",
                    onChange = { newCommand -> updateState { withCommand(newCommand) } }
                )
            }
        )
    )
    val inputFilter = registerKeyAction(
        KeyAction(
            keys = null,
            hidden = { true },
            condition = { true },
            action = { input ->
                input.updateTextField(
                    current = filter,
                    onChange = { newFilter -> updateState { withFilter(newFilter) } }
                )
            }
        )
    )

    val all = registered[Unit].orEmpty()
}
