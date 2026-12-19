package de.jonasbroeckmann.nav.app

import de.jonasbroeckmann.nav.app.macros.components.Macro
import de.jonasbroeckmann.nav.app.macros.context.MacroSessionContext
import de.jonasbroeckmann.nav.app.state.StateProvider
import de.jonasbroeckmann.nav.app.state.StateUpdater
import de.jonasbroeckmann.nav.config.Config
import de.jonasbroeckmann.nav.framework.input.InputController
import de.jonasbroeckmann.nav.framework.ui.dialog.DialogShowController
import kotlinx.io.files.Path

interface MainController :
    InputController,
    DialogShowController,
    FullContext,
    MacroSessionContext,
    StateProvider,
    StateUpdater,
    EditorRequestScope,
    CommandRunner,
    MacroRunner,
    EntryMacroRunner,
    ExitScope

@Suppress("detekt:Wrapping")
context(
    inputController: InputController,
    dialogShowController: DialogShowController,
    fullContext: FullContext,
    macroSessionContext: MacroSessionContext,
    stateProvider: StateProvider,
    stateUpdater: StateUpdater,
    editorRequestScope: EditorRequestScope,
    commandRunner: CommandRunner,
    macroRunner: MacroRunner,
    entryMacroRunner: EntryMacroRunner,
    exitScope: ExitScope
)
val mainController: MainController get() = object : MainController,
    InputController by inputController,
    DialogShowController by dialogShowController,
    FullContext by fullContext,
    MacroSessionContext by macroSessionContext,
    StateProvider by stateProvider,
    StateUpdater by stateUpdater,
    EditorRequestScope by editorRequestScope,
    CommandRunner by commandRunner,
    MacroRunner by macroRunner,
    EntryMacroRunner by entryMacroRunner,
    ExitScope by exitScope {}

interface EditorRequestScope {
    fun openInEditor(file: Path): Int?
}

interface CommandRunner {
    fun runCommand(command: String, collectOutput: Boolean = false, collectError: Boolean = false): Result?

    data class Result(
        val exitCode: Int,
        val stdout: String?,
        val stderr: String?
    ) {
        val isSuccess get() = exitCode == 0
    }
}

interface MacroRunner {
    fun runMacro(macro: Macro): Boolean
}

interface EntryMacroRunner {
    fun runEntryMacro(entryMacro: Config.EntryMacro)
}

interface ExitScope {
    fun exit(exitCode: ExitCode = 0, atDirectory: Path? = null): Nothing
}

typealias ExitCode = Int
