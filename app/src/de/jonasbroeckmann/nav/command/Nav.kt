package de.jonasbroeckmann.nav.command

import com.github.ajalt.clikt.completion.CompletionGenerator
import com.github.ajalt.clikt.core.BaseCliktCommand
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.context
import com.github.ajalt.clikt.core.main
import com.github.ajalt.clikt.core.terminal
import com.github.ajalt.mordant.rendering.AnsiLevel
import com.github.ajalt.mordant.rendering.TextStyles
import com.github.ajalt.mordant.terminal.Terminal
import de.jonasbroeckmann.nav.Constants
import de.jonasbroeckmann.nav.Logger
import de.jonasbroeckmann.nav.app.App
import de.jonasbroeckmann.nav.app.EditorRequestScope
import de.jonasbroeckmann.nav.app.ExitCode
import de.jonasbroeckmann.nav.app.ExitScope
import de.jonasbroeckmann.nav.app.FullContext
import de.jonasbroeckmann.nav.command.ActionCommandOptions.InitOption
import de.jonasbroeckmann.nav.config.Config
import de.jonasbroeckmann.nav.config.ConfigProvider
import de.jonasbroeckmann.nav.config.findConfigPath
import de.jonasbroeckmann.nav.dangerOnDebug
import de.jonasbroeckmann.nav.framework.utils.createDirectories
import de.jonasbroeckmann.nav.framework.utils.exists
import de.jonasbroeckmann.nav.framework.utils.sink
import de.jonasbroeckmann.nav.println
import de.jonasbroeckmann.nav.printlnOnDebug
import de.jonasbroeckmann.nav.reportUnexpectedError
import de.jonasbroeckmann.nav.update.CheckForUpdatesResult
import de.jonasbroeckmann.nav.update.checkForUpdates
import de.jonasbroeckmann.nav.update.checkForUpdatesAnimated
import de.jonasbroeckmann.nav.utils.Paths
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.supervisorScope
import kotlinx.io.buffered
import kotlinx.io.writeString

object Nav {
    fun main(vararg args: String, context: Context.Builder.() -> Unit = { }) {
        NavCliktCommand().context(context).main(args)
    }

    fun run(options: NavCommandOptions): ExitCode {
        val commandTerminal = options.command?.terminal ?: NavCliktCommand.defaultTerminal()
        val terminal = Terminal(
            ansiLevel = options.forceAnsiLevel
                ?: AnsiLevel.NONE.takeIf { options.renderMode.forceNoColor }
                ?: when (commandTerminal.terminalInfo.ansiLevel) {
                    NONE -> AnsiLevel.ANSI16 // at least ANSI16 if not forced
                    else -> null
                },
            theme = commandTerminal.theme,
            terminalInterface = commandTerminal.terminalInterface,
        )
        val logger = TerminalLogger(
            terminal = terminal,
            debugMode = options.debugMode
        )
        return runCatching {
            runBlocking(Dispatchers.Default) {
                options.runInternal(logger = logger)
            }
        }.getOrElse { e ->
            logger.reportUnexpectedError(e)
            1
        }
    }

    context(logger: TerminalLogger)
    private suspend fun NavCommandOptions.runInternal(): ExitCode {
        logger.printlnOnDebug { "${logger.terminal.terminalInfo}" }

        runPreApp()?.let { exit -> return exit }

        runApp().exitCode?.let { exit -> return exit }

        return 0
    }

    context(logger: TerminalLogger)
    private suspend fun NavCommandOptions.runPreApp(): ExitCode? {
        if (version) {
            logger.println("${Constants.BinaryName} ${Constants.Version}")
            return 0
        }

        if (checkUpdate) {
            doCheckForUpdates()
            return 0
        }

        initOption?.let {
            doInitOption(it, completion, command)
            return 0
        }

        completion?.let { shell ->
            printCompletion(command, shell)
            return 0
        }

        return null
    }

    context(logger: TerminalLogger)
    private suspend fun doCheckForUpdates() {
        when (val result = checkForUpdatesAnimated(logger.terminal)) {
            is CheckForUpdatesResult.NoUpdates -> {
                logger.success("✓ The latest version of ${Constants.BinaryName} (${Constants.Version}) is installed!")
            }
            is CheckForUpdatesResult.UpdateAvailable -> result.print()
            is CheckForUpdatesResult.Error -> {
                logger.danger("✗ Failed to check for updates: ${result.message}")
            }
        }
    }

    context(logger: TerminalLogger)
    private fun doInitOption(option: InitOption, completion: Shell?, command: BaseCliktCommand<*>?) {
        when (option) {
            InitOption.Info -> {
                logger.println()
                Shell.printCompleteInitInfo()
            }
            is InitOption.Init -> {
                if (completion == option.shell) {
                    printCompletion(command, option.shell)
                    logger.println()
                }
                option.shell.printInitScript()
            }
            is InitOption.ProfileLocation -> option.shell.printProfileLocation()
            is InitOption.ProfileCommand -> option.shell.printProfileCommand()
        }
    }

    context(logger: Logger)
    private fun printCompletion(command: BaseCliktCommand<*>?, shell: Shell) {
        checkNotNull(command) {
            "Cannot print completions without command invocation"
        }
        logger.println(CompletionGenerator.generateCompletionForCommand(command, shell = shell.shell))
    }

    context(logger: Logger)
    private fun warnIncompleteInit() {
        logger.danger("The installation is not complete and some feature will not work.")
        logger.info("Use --init-help to get more information.")
    }

    context(logger: Logger)
    private inline fun <R> ConfigCommandOptions.withConfigProvider(
        resumption: NavResumption?,
        block: ConfigProvider.() -> R
    ): R {
        val configProvider = resumption?.config?.toConfigProvider(this) ?: Config.load(this)

        if (configProvider.loadedConfigPath != null) {
            logger.printlnOnDebug { "Using config loaded from: ${configProvider.loadedConfigPath}" }
        } else {
            logger.printlnOnDebug { "Using config:" }
        }
        logger.printlnOnDebug { configProvider.config }

        return configProvider.block()
    }

    context(logger: TerminalLogger, configProvider: ConfigProvider)
    private inline fun <R> NavCommandOptions.withFullContext(
        block: context(FullContext) () -> R
    ): R {
        val context = FullContext(
            logger = logger,
            command = CommandContext(
                startingDirectory = directory ?: Paths.WorkingDirectory,
                options = this
            ),
            configProvider = configProvider
        )
        return context(context, block)
    }

    context(
        logger: Logger,
        configProvider: ConfigProvider,
        editorRequestScope: EditorRequestScope,
        exitScope: ExitScope
    )
    private fun doEditConfig(): Nothing {
        val configPath = configProvider.findConfigPath() ?: run {
            logger.danger("Can not use any of ${Config.DefaultPaths} as config file.")
            exitScope.exit(1)
        }
        if (!configPath.exists()) {
            logger.info("""Config file does not exist yet. Creating new config file at "$configPath" ...""")
            configPath.parent?.createDirectories(mustCreate = false)
            configPath.sink().buffered().use {
                it.writeString("# ${Constants.BinaryName} configuration file\n\n")
            }
        }
        logger.info("""Opening config file at "$configPath" ...""")
        val exitCode = editorRequestScope.openInEditor(configPath)
        exitScope.exit(exitCode ?: 1)
    }

    context(logger: TerminalLogger)
    private suspend fun doAutoCheckForUpdates() = runCatching {
        logger.printlnOnDebug { "Checking for updates ..." }
        when (val result = checkForUpdates()) {
            is NoUpdates -> logger.printlnOnDebug { "No updates available." }
            is UpdateAvailable -> {
                result.print(includeReleaseNotes = false)
                logger.println(
                    TextStyles.dim("To disable checking for updates, set 'autoCheckForUpdates' to false in the config file.")
                )
            }
            is CheckForUpdatesResult.Error -> logger.dangerOnDebug { "Failed to check for updates: ${result.message}" }
        }
    }.onFailure { e ->
        if (logger.debugMode) {
            logger.reportUnexpectedError(e)
        }
    }

    context(logger: TerminalLogger)
    private suspend fun NavCommandOptions.runApp() = withConfigProvider(resumption) {
        if (shell == null && !config.suppressInitCheck) {
            warnIncompleteInit()
        }

        withFullContext {
            val initialState = resumption?.state?.toState()
            when {
                editConfig -> App.run(initialState = initialState) {
                    doEditConfig()
                }
                else -> supervisorScope {
                    val checkForUpdatesJob = ifOrNull(this@withConfigProvider.config.autoCheckForUpdates) {
                        launch {
                            doAutoCheckForUpdates()
                        }
                    }
                    App.run(initialState = initialState) {
                        main()
                    }.also {
                        checkForUpdatesJob?.cancel()
                    }
                }
            }
        }
    }
}
