package de.jonasbroeckmann.nav

import de.jonasbroeckmann.nav.app.FullContext
import de.jonasbroeckmann.nav.app.MainController
import de.jonasbroeckmann.nav.app.MainInputHandler
import de.jonasbroeckmann.nav.app.actions.MenuActions
import de.jonasbroeckmann.nav.app.actions.NormalModeActions
import de.jonasbroeckmann.nav.app.actions.QuickMacroModeActions
import de.jonasbroeckmann.nav.app.macros.components.Macro
import de.jonasbroeckmann.nav.app.macros.context.MacroSessionContext
import de.jonasbroeckmann.nav.app.state.State
import de.jonasbroeckmann.nav.command.CommandContext
import de.jonasbroeckmann.nav.command.CommandOptions
import de.jonasbroeckmann.nav.command.ConfigOptions
import de.jonasbroeckmann.nav.config.Config
import de.jonasbroeckmann.nav.config.ConfigProvider
import de.jonasbroeckmann.nav.framework.input.InputController
import de.jonasbroeckmann.nav.framework.input.InputMode
import de.jonasbroeckmann.nav.framework.ui.WidgetAnimation
import de.jonasbroeckmann.nav.framework.ui.dialog.DialogOptions
import de.jonasbroeckmann.nav.framework.ui.dialog.DialogShowController
import de.jonasbroeckmann.nav.framework.ui.dialog.DialogShowScope
import de.jonasbroeckmann.nav.framework.utils.StateManager
import de.jonasbroeckmann.nav.utils.Paths
import io.kotest.core.spec.style.FunSpec
import kotlinx.io.files.Path

abstract class FullContextSpec(
    body: context(FullContext) FunSpec.() -> Unit = {}
) : FunSpec({ withFullContext { body() } })

inline fun withFullContext(
    command: CommandContext = CommandContext(
        startingDirectory = Paths.WorkingDirectory,
        options = CommandOptions()
    ),
    block: TestFullContext.() -> Unit
) {
    TestFullContext(command = command).block()
}

context(fullContext: FullContext)
inline fun withMainController(block: TestMainController.() -> Unit) = TestMainController(fullContext).block()

class TestMainController(
    fullContext: FullContext,
) : MainController,
    InputController by TestInputController(),
    DialogShowController by TestDialogShowController(),
    FullContext by fullContext,
    MacroSessionContext by MacroSessionContext(
        logger = fullContext,
        configProvider = fullContext
    ) {
    private val stateManager = StateManager(
        initial = State.initial(
            startingDirectory = command.startingDirectory,
            showHiddenEntries = command.options.showHiddenEntries ?: config.showHiddenEntries,
            normalModeActions = NormalModeActions(this),
            quickMacroModeActions = QuickMacroModeActions(this),
            menuActions = MenuActions(this)
        )
    )

    override var state by stateManager
        private set

    private val ui = WidgetAnimation(terminal)

    val inputController = MainInputHandler()

    override fun updateState(updater: State.() -> State) {
        state = state.updater()
    }

    override fun openInEditor(file: Path) = throw UnsupportedOperationException()

    override fun runCommand(
        command: String,
        collectOutput: Boolean,
        collectError: Boolean
    ) = throw UnsupportedOperationException()

    override fun runMacro(macro: Macro) = throw UnsupportedOperationException()

    override fun runEntryMacro(entryMacro: Config.EntryMacro) = throw UnsupportedOperationException()

    override fun exit(exitCode: Int, atDirectory: Path?) = throw UnsupportedOperationException()
}

class TestInputController : InputController {
    override fun enterInputMode(mode: InputMode) = throw UnsupportedOperationException()
}

class TestDialogShowController : DialogShowController {
    override fun <R> showDialog(
        options: DialogOptions,
        block: DialogShowScope.() -> R
    ) = throw UnsupportedOperationException()
}

class TestFullContext(
    command: CommandContext,
    val testTerminalInterface: TestTerminalInterface = TestTerminalInterface(),
    val testLogger: TestLogger = TestLogger(
        debugMode = false,
        terminalInterface = testTerminalInterface
    )
) : FullContext by FullContext(
    logger = testLogger,
    command = command,
    configProvider = TestConfigProvider(command)
)

class TestConfigProvider(
    command: CommandContext
) : ConfigProvider {
    override val config get() = Config.Default

    override val loadedConfigPath get() = null

    override val configOptions: ConfigOptions = command.options
}
