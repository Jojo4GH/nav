package de.jonasbroeckmann.nav.app

import com.github.ajalt.mordant.rendering.Widget
import com.kgit2.kommand.exception.KommandException
import com.kgit2.kommand.process.Command
import com.kgit2.kommand.process.Stdio.Inherit
import com.kgit2.kommand.process.Stdio.Pipe
import de.jonasbroeckmann.nav.Logger
import de.jonasbroeckmann.nav.app.macros.components.Macro
import de.jonasbroeckmann.nav.app.macros.context.MacroRunContext
import de.jonasbroeckmann.nav.app.macros.context.MacroSessionContext
import de.jonasbroeckmann.nav.app.state.State
import de.jonasbroeckmann.nav.app.state.StateProvider
import de.jonasbroeckmann.nav.app.state.StateUpdater
import de.jonasbroeckmann.nav.app.ui.buildUI
import de.jonasbroeckmann.nav.command.*
import de.jonasbroeckmann.nav.config.Config
import de.jonasbroeckmann.nav.dangerThrowable
import de.jonasbroeckmann.nav.framework.input.*
import de.jonasbroeckmann.nav.framework.input.InputMode.Normal
import de.jonasbroeckmann.nav.framework.ui.WidgetAnimation
import de.jonasbroeckmann.nav.framework.ui.dialog.DialogOptions
import de.jonasbroeckmann.nav.framework.ui.dialog.DialogShowController
import de.jonasbroeckmann.nav.framework.ui.dialog.DialogShowScope
import de.jonasbroeckmann.nav.framework.utils.StateManager
import de.jonasbroeckmann.nav.printlnOnDebug
import de.jonasbroeckmann.nav.reportUnexpectedError
import de.jonasbroeckmann.nav.utils.which
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.io.files.Path
import kotlin.contracts.contract
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.measureTime
import kotlin.time.measureTimedValue

object App {
    private data object DialogInputMode : InputMode("D")

    context(context: FullContext)
    suspend fun run(block: suspend Scope.() -> Nothing): Result {
        contract {
            callsInPlace(block, AT_MOST_ONCE)
            returns()
        }
        val exitCode = catchAllErrors {
            val stateController = StateController(context)
            val uiController = UIController(
                context = context,
                stateController = stateController
            )
            context(stateController, uiController) {
                uiController.runWithUI {
                    withExitScope {
                        withAppScope {
                            block()
                        }
                    }
                }
            }
        }
        return Result(exitCode = exitCode)
    }

    context(context: FullContext)
    suspend inline fun runWithExitCode(exitCode: ExitCode = 0, crossinline block: Scope.() -> Unit) = run {
        block()
        exit(exitCode)
    }

    context(logger: Logger)
    private inline fun catchAllErrors(block: () -> ExitCode): ExitCode = runCatching {
        block()
    }.getOrElse { e ->
        logger.reportUnexpectedError(e)
        1
    }

    context(logger: Logger)
    private suspend fun withExitScope(block: suspend ExitScope.() -> Nothing): ExitCode {
        contract {
            callsInPlace(block, AT_MOST_ONCE)
        }
        return ExitHandler(logger = logger)
            .run(block)
            .also { logger.printlnOnDebug { "Exiting with exit code $it ..." } }
    }

    context(
        logger: Logger,
        context: FullContext,
        stateController: StateController,
        uiController: UIController,
        exitScope: ExitScope
    )
    private inline fun <R> withAppScope(block: Scope.() -> R): R {
        contract {
            callsInPlace(block, EXACTLY_ONCE)
        }
        val inputController = StackBasedInputController(
            logger = logger,
            terminal = context.terminal,
            inputTimeout = context.config.inputTimeoutMillis.takeIf { it > 0 }?.milliseconds ?: Duration.INFINITE,
            onInputModeChanged = { mode -> stateController.updateState { withInputMode(mode) } },
            onKeyboardEvent = { event -> stateController.updateState { withLastReceivedEvent(event) } },
            onCtrlC = { exitScope.exit() },
            onInvalidTerminal = { exitScope.exit(1) }
        )
        val commandController = CommandController(
            logger = logger,
            command = context.command,
            stateController = stateController,
            uiController = uiController
        )
        val dialogShowController = DialogShowControllerImpl(
            stateController = stateController,
            uiController = uiController,
            inputController = inputController,
            dialogInputMode = DialogInputMode
        )
        val macroSessionContext = MacroSessionContext(
            logger = logger,
            configProvider = context
        )
        val editorRequestScope = EditorRequestScopeImpl(
            context = context,
            commandController = commandController
        )
        val entryMacroRunner = EntryMacroRunnerImpl(
            logger = logger,
            stateProvider = stateController,
            commandRunner = commandController,
            exitScope = exitScope
        )
        context(
            inputController,
            dialogShowController,
            macroSessionContext,
            editorRequestScope,
            commandController,
            entryMacroRunner
        ) {
            val macroRunner = MacroRunnerImpl(
                controller = { mainController }
            )
            context(macroRunner) {
                val scope = AppScopeImpl(
                    uiController = uiController,
                    controller = mainController
                )
                return scope.block()
            }
        }
    }

    interface Scope : MainController {
        fun <R> main(block: MainScope.() -> R): R

        fun main(): Nothing = main { tickForever() }
    }

    value class Result(val exitCode: ExitCode?)
}

private class AppScopeImpl(
    private val uiController: UIController,
    private val controller: MainController,
    private val logger: Logger = controller
) : App.Scope, MainController by controller {
    override fun <R> main(block: MainScope.() -> R): R = useInputMode(Normal) {
        uiController.tryUpdate()
        val inputHandler = MainInputHandler(logger)
        object : MainScope {
            // TODO make tick suspending
            override fun tick(timeout: Duration) = runBlocking {
                val input = withTimeoutOrNull(timeout) { readInput() } ?: return@runBlocking false
                val inputProcessTime = measureTime {
                    context(controller) { inputHandler.processInput(input) }
                }
                logger.printlnOnDebug { "Processed input in $inputProcessTime" }
                val uiUpdateTime = measureTime {
                    uiController.tryUpdate()
                }
                logger.printlnOnDebug { "Updated UI in $uiUpdateTime" }
                true
            }
        }.block()
    }
}

interface MainScope {
    fun tick(timeout: Duration = Duration.INFINITE): Boolean

    fun tickUntil(timeout: Duration = Duration.INFINITE, predicate: () -> Boolean = { true }): Boolean {
        while (!predicate()) {
            if (!tick(timeout = timeout)) return false
        }
        return true
    }

    fun tickForever(): Nothing {
        while (true) {
            tick()
        }
    }
}

inline fun <A, B, C, D, E, F, G, H, R> context(
    a: A,
    b: B,
    c: C,
    d: D,
    e: E,
    f: F,
    g: G,
    h: H,
    block: context(A, B, C, D, E, F, G, H) () -> R
): R {
    contract {
        callsInPlace(block, EXACTLY_ONCE)
        returnsResultOf(block)
    }
    return block(a, b, c, d, e, f, g, h)
}

class StateController(context: FullContext) : StateProvider, StateUpdater {
    private val stateManager = StateManager(
        initial = State.initial(context = context)
    )

    override var state by stateManager
        private set

    fun consume(onNewState: (State) -> Unit) = stateManager.consume(onNewState)

    override fun updateState(updater: State.() -> State) {
        state = updater(state)
    }
}

class UIController(
    private val context: FullContext,
    private val stateController: StateController,
    private val logger: Logger = context
) {
    private val ui = WidgetAnimation(context.terminal)

    fun tryUpdate() = stateController.consume { state ->
        (val widget = value, val uiBuildTime = duration) = measureTimedValue {
            buildUI(state, context = context)
        }
        logger.printlnOnDebug { "Built UI in $uiBuildTime" }
        val renderTime = measureTime {
            ui.render(widget)
        }
        logger.printlnOnDebug { "Rendered UI in $renderTime" }
    }

    suspend fun <R> runWithUI(block: suspend () -> R): R {
        contract {
            callsInPlace(block, AT_MOST_ONCE)
            returnsResultOf(block)
        }
        context.terminal.cursor.hide(showOnExit = false)
        val result = runCatching {
            block()
        }
        if (!result.isFailure && context.config.clearOnExit) {
            ui.clear()
        } else {
            ui.stop()
        }
        context.terminal.cursor.show()
        return result.getOrThrow()
    }

    fun <R> withHiddenUI(block: () -> R): R {
        ui.clear()
        context.terminal.cursor.show()
        val result = block()
        context.terminal.cursor.hide(showOnExit = false)
        tryUpdate()
        return result
    }
}

private class EditorRequestScopeImpl(
    private val context: FullContext,
    private val commandController: CommandController,
    private val logger: Logger = context
) : EditorRequestScope {
    override fun openInEditor(file: Path): Int? {
        val editorCommand = context.editorCommand ?: run {
            logger.danger("Could not open file. No editor configured")
            return null
        }
        // if the command is quoted or a single word, we assume it's a single path to the executable
        val fullPath = Regex("\"(.+)\"").matchEntire(editorCommand)?.groupValues[1]
            ?: editorCommand.takeUnless { it.any { c -> c.isWhitespace() } }
        val command = if (fullPath != null) {
            CommandController.ParsedCommand(
                exe = which(fullPath)?.toString() ?: fullPath,
                args = listOf("$file")
            )
        } else {
            // otherwise we assume it's a complex command that needs to be interpreted by a shell
            var fileString = "$file"
            if (fileString.any { c -> c.isWhitespace() }) {
                // try to escape spaces in file path
                fileString = "\"$fileString\""
            }
            commandController.withShell("$editorCommand $fileString")
        }
        val result = commandController.runCommand(command) {
            stdin(Inherit)
        }
        if (result != null && !result.isSuccess) {
            logger.danger("Received exit code ${result.exitCode}")
        }
        return result?.exitCode
    }
}

private class CommandController(
    private val logger: Logger,
    private val command: CommandContext,
    private val stateController: StateController,
    private val uiController: UIController
) : CommandRunner {
    override fun runCommand(
        command: String,
        collectOutput: Boolean,
        collectError: Boolean
    ): CommandRunner.Result? = runCommand(
        command = withShell(command) ?: return null,
        collectOutput = collectOutput,
        collectError = collectError
    )

    fun runCommand(
        command: ParsedCommand?,
        collectOutput: Boolean = false,
        collectError: Boolean = false,
        configuration: Command.() -> Command = { this }
    ): CommandRunner.Result? {
        val (exe, args) = command ?: return null
        // hide UI before running command
        return uiController.withHiddenUI {
            logger.printlnOnDebug { "Running $exe with args $args" }
            val result = try {
                // run command
                val child = Command(exe)
                    .args(args)
                    .cwd(stateController.state.directory.toString())
                    .run { if (collectOutput) stdout(Pipe) else this }
                    .run { if (collectError) stderr(Pipe) else this }
                    .configuration()
                    .spawn()
                logger.printlnOnDebug { "  Child pid: ${child.id()}" }
                val stdout = if (collectOutput) child.bufferedStdout()?.readAll() else null
                val stderr = if (collectError) child.bufferedStderr()?.readAll() else null
                val exitCode = child.wait()
                logger.printlnOnDebug { "  Got exit code: $exitCode" }
                CommandRunner.Result(
                    exitCode = exitCode,
                    stdout = stdout,
                    stderr = stderr
                )
            } catch (e: KommandException) {
                logger.dangerThrowable(e, "An error occurred while running $exe with args $args: ${e.message}")
                null
            }
            stateController.updateState { updatedEntries() } // update in case the command changed something
            result
        }
    }

    value class ParsedCommand(val exe: String, val args: List<String>)

    fun withShell(command: String) = when (val shell = this.command.options.shell) {
        null -> {
            logger.danger("I do not know how to interpret the command without a shell: $command")
            logger.info("Use --init-help to get more information or use --shell to force a shell.")
            null
        }
        else -> ParsedCommand(shell.shell, shell.execCommandArgs(command))
    }
}

private class DialogShowControllerImpl(
    private val stateController: StateController,
    private val uiController: UIController,
    private val inputController: InputController,
    private val dialogInputMode: InputMode
) : DialogShowController {
    override fun <R> showDialog(options: DialogOptions, block: DialogShowScope.() -> R): R {
        val previous = stateController.state.dialog
        try {
            inputController.useInputMode(dialogInputMode) {
                val scope = object : DialogShowScope, InputModeScope by this {
                    override fun render(widget: Widget) {
                        stateController.updateState { withDialog(State.Dialog(widget, options)) }
                        uiController.tryUpdate()
                    }
                }
                return scope.block()
            }
        } finally {
            stateController.updateState { withDialog(previous) }
            // delay updating UI
        }
    }
}

private class MacroRunnerImpl(
    private val controller: context(MacroRunner) () -> MainController
) : MacroRunner {
    override fun runMacro(macro: Macro) = MacroRunContext.run(macro, controller = controller())
}

private class EntryMacroRunnerImpl(
    private val logger: Logger,
    private val stateProvider: StateProvider,
    private val commandRunner: CommandRunner,
    private val exitScope: ExitScope
) : EntryMacroRunner {
    override fun runEntryMacro(entryMacro: Config.EntryMacro) {
        val command = entryMacro.computeCommand(
            currentEntry = requireNotNull(stateProvider.state.currentItem),
            state = stateProvider.state
        )
        val result = commandRunner.runCommand(command) ?: return
        if (result.isSuccess) {
            when (entryMacro.afterSuccessfulCommand) {
                Config.AfterMacroCommand.DoNothing -> { /* no-op */ }
                Config.AfterMacroCommand.ExitAtCurrentDirectory -> exitScope.exit(atDirectory = stateProvider.state.directory)
                Config.AfterMacroCommand.ExitAtInitialDirectory -> exitScope.exit()
            }
        } else {
            when (entryMacro.afterFailedCommand) {
                Config.AfterMacroCommand.DoNothing -> logger.danger("Received exit code ${result.exitCode}")
                Config.AfterMacroCommand.ExitAtCurrentDirectory -> exitScope.exit(atDirectory = stateProvider.state.directory)
                Config.AfterMacroCommand.ExitAtInitialDirectory -> exitScope.exit()
            }
        }
    }
}

private class ExitHandler(
    private val logger: Logger
) {
    private val scope get() = object : ExitScope {
        override fun exit(exitCode: Int, atDirectory: Path?): Nothing {
            atDirectory?.let {
                logger.printlnOnDebug { "Broadcasting \"$it\" to parent shell ..." }
                CDFile.broadcastChangeDirectory(it)
            }
            throw ExitEvent(exitCode)
        }
    }

    suspend fun run(block: suspend ExitScope.() -> Nothing): ExitCode {
        contract {
            callsInPlace(block, AT_MOST_ONCE)
        }
        try {
            scope.block()
        } catch (e: ExitEvent) {
            return e.exitCode
        }
    }

    private class ExitEvent(val exitCode: Int) : Throwable()
}

inline fun <T, R> T.runCatching(block: T.() -> R): Result<R> {
    contract {
        callsInPlace(block, AT_MOST_ONCE)
        returnsResultOf(block)
    }
    return try {
        Result.success(block())
    } catch (e: Throwable) {
        Result.failure(e)
    }
}
