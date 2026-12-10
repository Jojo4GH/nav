package de.jonasbroeckmann.nav.command

import com.github.ajalt.clikt.completion.CompletionCandidates
import com.github.ajalt.clikt.completion.CompletionGenerator
import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.context
import com.github.ajalt.clikt.core.terminal
import com.github.ajalt.clikt.core.theme
import com.github.ajalt.clikt.output.Localization
import com.github.ajalt.clikt.output.MordantHelpFormatter
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.convert
import com.github.ajalt.clikt.parameters.arguments.optional
import com.github.ajalt.clikt.parameters.arguments.validate
import com.github.ajalt.clikt.parameters.groups.OptionGroup
import com.github.ajalt.clikt.parameters.groups.mutuallyExclusiveOptions
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.groups.single
import com.github.ajalt.clikt.parameters.options.convert
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.help
import com.github.ajalt.clikt.parameters.options.nullableFlag
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.transform.theme
import com.github.ajalt.clikt.parameters.types.choice
import com.github.ajalt.mordant.rendering.AnsiLevel
import com.github.ajalt.mordant.rendering.TextStyles
import com.github.ajalt.mordant.rendering.Theme
import com.github.ajalt.mordant.terminal.Terminal
import de.jonasbroeckmann.nav.Constants
import de.jonasbroeckmann.nav.Constants.BinaryName
import de.jonasbroeckmann.nav.Constants.IssuesUrl
import de.jonasbroeckmann.nav.Logger
import de.jonasbroeckmann.nav.app.App
import de.jonasbroeckmann.nav.catchAllDebug
import de.jonasbroeckmann.nav.catchAllFatal
import de.jonasbroeckmann.nav.config.Config
import de.jonasbroeckmann.nav.config.Themes
import de.jonasbroeckmann.nav.dangerOnDebug
import de.jonasbroeckmann.nav.framework.utils.absolute
import de.jonasbroeckmann.nav.framework.utils.createDirectories
import de.jonasbroeckmann.nav.framework.utils.exists
import de.jonasbroeckmann.nav.framework.utils.metadataOrNull
import de.jonasbroeckmann.nav.framework.utils.sink
import de.jonasbroeckmann.nav.println
import de.jonasbroeckmann.nav.printlnOnDebug
import de.jonasbroeckmann.nav.update.CheckForUpdatesResult
import de.jonasbroeckmann.nav.update.checkForUpdates
import de.jonasbroeckmann.nav.update.checkForUpdatesAnimated
import de.jonasbroeckmann.nav.utils.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.writeString

class NavCommand : CliktCommand(name = BinaryName) {
    init {
        context {
            terminal = when (val terminalInterface = customTerminalInterface()) {
                null -> Terminal(theme = DefaultTerminalTheme)
                else -> Terminal(theme = DefaultTerminalTheme, terminalInterface = terminalInterface)
            }
            helpOptionNames = setOf("-?", "--help")
            helpFormatter = { context -> NavHelpFormatter(context) }
            localization = NavLocalization
        }
    }

    override fun help(context: Context): String {
        val stylish = listOf(
            Themes.Retro.file("st"),
            Themes.Retro.directory("yl"),
            Themes.Retro.link("i"),
            Themes.Retro.path("sh"),
        ).joinToString("")
        return "The interactive and $stylish replacement for ls & cd!"
    }

    private val commandOptions: CommandOptions by CommandOptionsGroup()

    private class CommandOptionsGroup :
        OptionGroup(
            name = "Configuration",
            help = "Options to configure the behavior of $BinaryName"
        ),
        CommandOptions {
        override val showHiddenEntries by option("-a", "--all").nullableFlag("-h", "--not-all").help {
            "Choose whether hidden entries are shown or not. ${theme.muted("(Overrides other configuration)")}"
        }

        override val configPath by option(
            "--config",
            metavar = "path"
        ).help {
            val configPaths = listOf("$${Config.ENV_VAR_NAME}") + Config.DefaultPaths.map { "\"$it\"" }
            helpLines(
                "Explicitly specify the config file to use.",
                theme.muted("Default: Search for config file in ${configPaths.joinToString(" or ")}")
            )
        }

        override val editConfig by option(
            "--edit-config",
            help = "Opens the current config file in the editor."
        ).flag()

        override val editor by option(
            "--editor",
            metavar = "command"
        ).convert { it.trim() }.help {
            "Explicitly specify the editor to use. ${theme.muted("(Overrides other configuration)")}"
        }

        override val forceAnsiLevel by option(
            "--force-ansi",
            metavar = "level"
        )
            .choice(AnsiLevel.entries.associateBy { it.name })
            .help {
                helpLines(
                    "Forces a specific ANSI level (overrides auto-detection):",
                    AnsiLevel.entries.reversed().joinToString(" • ") { level ->
                        when (level) {
                            AnsiLevel.TRUECOLOR -> "${level.name}: 24-bit colors"
                            AnsiLevel.ANSI256 -> "${level.name}: 8-bit colors"
                            AnsiLevel.ANSI16 -> "${level.name}: 4-bit colors"
                            AnsiLevel.NONE -> "${level.name}: No colors"
                        }
                    }.let { theme.muted(it) }
                )
            }

        override val renderMode by option(
            "--render",
            metavar = "mode"
        )
            .choice(
                CommandOptions.RenderModeOption.entries.associateBy { it.label },
                ignoreCase = true
            )
            .default(Auto, defaultForHelp = CommandOptions.RenderModeOption.Auto.label)
            .help {
                helpLines(
                    "Configures how the $BinaryName is rendered:",
                    *CommandOptions.RenderModeOption.entries.map { mode ->
                        when (mode) {
                            Auto -> "• ${mode.label}: Automatically detect the best mode based on terminal capabilities (default)"
                            Simple -> "• ${mode.label}: Use a simple color theme"
                            Accessible -> "• ${mode.label}: Use accessibility decorations"
                            SimpleAccessible -> "• ${mode.label}: Use a simple color theme and accessibility decorations"
                            NoColor -> "• ${mode.label}: Disable colors (forces accessibility decorations)"
                        }.let { theme.muted(it) }
                    }.toTypedArray()
                )
            }

        override val shell by option(
            "--shell",
            "--correct-init", // Deprecated
            metavar = "shell",
            help = "Uses this shell for command execution. Also signals that the initialization script is being used correctly."
        ).choice(Shell.available).help {
            helpLines(
                "Uses this shell for command execution. Also signals that the initialization script is being used correctly.",
                theme.muted(shellHelpValues())
            )
        }
    }

    private val initOption by mutuallyExclusiveOptions(
        option(
            "--init",
            metavar = "shell"
        ).choice(Shell.available).convert { InitOption.Init(it) }.help {
            helpLines(
                "Prints the initialization script for the specified shell.",
                theme.muted(shellHelpValues())
            )
        },
        option(
            "--init-help",
            "--init-info", // Deprecated
            help = "Prints information about how to initialize $BinaryName correctly"
        ).flag().convert { if (it) InitOption.Info else null },
        option(
            "--profile-command",
            metavar = "shell"
        ).choice(Shell.available).convert { InitOption.ProfileCommand(it) }.help {
            helpLines(
                "Prints the command that should be added to the profile file for the specified shell.",
                theme.muted(shellHelpValues())
            )
        },
        option(
            "--profile-location",
            metavar = "shell"
        ).choice(Shell.available).convert { InitOption.ProfileLocation(it) }.help {
            helpLines(
                "Prints the typical location of the profile file for the specified shell.",
                theme.muted(shellHelpValues())
            )
        },
        name = "Initialization",
        help = "Options related to $BinaryName initialization"
    ).single()

    private sealed interface InitOption {
        data object Info : InitOption

        data class Init(val shell: Shell) : InitOption

        data class ProfileLocation(val shell: Shell) : InitOption

        data class ProfileCommand(val shell: Shell) : InitOption
    }

    private val version by option(
        "--version",
        help = "Print version and exit."
    ).flag()

    private val checkUpdate by option(
        "--check-update",
        help = "Check for updates and exit."
    ).flag()

    private val completion by option(
        "--completion",
        metavar = "shell",
    ).choice(listOf(Shell.BASH, Shell.ZSH).associateBy { it.shell }).help {
        helpLines(
            "Prints the completion script for the specified shell. Can be used at the same time as --init.",
            theme.muted(shellHelpValues(listOf(Shell.BASH, Shell.ZSH).map { it.shell }))
        )
    }

    private val debugMode by option(
        "--debug",
        help = "Enables debug mode."
    ).flag()

    private val directory by argument(
        directoryArgumentName,
        help = "Start $BinaryName in this directory.",
        completionCandidates = CompletionCandidates.Path
    )
        .convert { Path(it).absolute().cleaned() }
        .optional()
        .validate {
            val metadata = it.metadataOrNull() ?: fail("\"$it\": No such file or directory")
            require(metadata.isDirectory) { "\"$it\": Not a directory" }
        }

    override fun helpEpilog(context: Context) = context.theme.muted(
        "Version: ${Constants.Version} • Report issues at: $IssuesUrl"
    )

    private val terminal by lazy {
        val commandTerminal = currentContext.terminal
        val detected = commandTerminal.terminalInfo
        Terminal(
            ansiLevel = commandOptions.forceAnsiLevel
                ?: AnsiLevel.NONE.takeIf { commandOptions.renderMode.forceNoColor }
                ?: when (detected.ansiLevel) {
                    NONE -> AnsiLevel.ANSI16 // at least ANSI16 if not forced
                    else -> null
                },
            theme = commandTerminal.theme,
            terminalInterface = commandTerminal.terminalInterface,
        )
    }

    override fun run() {
        val logger = TerminalLogger(
            terminal = terminal,
            debugMode = debugMode
        )
        context(logger) {
            catchAllFatal {
                runBlocking(Dispatchers.Default) {
                    runInternal()
                }
            }
        }
    }

    context(logger: TerminalLogger)
    private suspend fun CoroutineScope.runInternal() {
        logger.printlnOnDebug { "${terminal.terminalInfo}" }

        if (version) {
            logger.println("$BinaryName ${Constants.Version}")
            return
        }

        if (checkUpdate) {
            doCheckForUpdates()
            return
        }

        initOption?.let {
            doInitOption(it)
            return
        }

        completion?.let { shell ->
            printCompletion(shell)
            return
        }

        val configProvider = Config.load(commandOptions)

        if (configProvider.loadedConfigPath != null) {
            logger.printlnOnDebug { "Loaded config from: ${configProvider.loadedConfigPath}" }
        }
        logger.printlnOnDebug { "Using config: ${configProvider.config}" }

        if (commandOptions.shell == null && !configProvider.config.suppressInitCheck) {
            warnIncompleteInit()
        }

        App(
            command = CommandContext(
                startingDirectory = directory ?: Paths.WorkingDirectory,
                options = commandOptions
            ),
            configProvider = configProvider
        ) {
            if (command.options.editConfig) {
                doEditConfig(loadedConfigPath)
            }

            if (config.autoCheckForUpdates) launch {
                doAutoCheckForUpdates()
            }

            main()
        }
    }

    context(logger: TerminalLogger)
    private suspend fun doCheckForUpdates() {
        when (val result = checkForUpdatesAnimated(terminal)) {
            is CheckForUpdatesResult.NoUpdates -> {
                logger.success("✓ The latest version of $BinaryName (${Constants.Version}) is installed!")
            }
            is CheckForUpdatesResult.UpdateAvailable -> result.print()
            is CheckForUpdatesResult.Error -> {
                logger.danger("✗ Failed to check for updates: ${result.message}")
            }
        }
    }

    context(logger: TerminalLogger)
    private fun doInitOption(option: InitOption) {
        when (option) {
            InitOption.Info -> {
                logger.println()
                Shell.printCompleteInitInfo()
            }
            is InitOption.Init -> {
                if (completion == option.shell) {
                    printCompletion(option.shell)
                    logger.println()
                }
                option.shell.printInitScript()
            }
            is InitOption.ProfileLocation -> option.shell.printProfileLocation()
            is InitOption.ProfileCommand -> option.shell.printProfileCommand()
        }
    }

    context(logger: Logger)
    private fun printCompletion(shell: Shell) {
        logger.println(CompletionGenerator.generateCompletionForCommand(this@NavCommand, shell = shell.shell))
    }

    context(logger: Logger)
    private fun warnIncompleteInit() {
        logger.danger("The installation is not complete and some feature will not work.")
        logger.info("Use --init-help to get more information.")
    }

    private fun App.doEditConfig(currentConfigPath: Path?): Nothing {
        val configPath = currentConfigPath
            ?: Config.findConfigPath(command.options, mustExist = false)
            ?: run {
                danger("Can not use any of ${Config.DefaultPaths} as config file.")
                exit(1)
            }
        if (!configPath.exists()) {
            info("""Config file does not exist yet. Creating new config file at "$configPath" ...""")
            configPath.parent?.createDirectories(mustCreate = false)
            configPath.sink().buffered().use {
                it.writeString("# $BinaryName configuration file\n\n")
            }
        }
        info("""Opening config file at "$configPath" ...""")
        val exitCode = openInEditor(configPath)
        exit(exitCode ?: 1)
    }

    context(logger: TerminalLogger)
    private suspend fun doAutoCheckForUpdates() = catchAllDebug {
        logger.printlnOnDebug { "Checking for updates ..." }
        when (val result = checkForUpdates()) {
            is CheckForUpdatesResult.NoUpdates -> logger.printlnOnDebug { "No updates available." }
            is CheckForUpdatesResult.UpdateAvailable -> {
                result.print(includeReleaseNotes = false)
                logger.println(
                    TextStyles.dim("To disable checking for updates, set 'autoCheckForUpdates' to false in the config file.")
                )
            }
            is CheckForUpdatesResult.Error -> logger.dangerOnDebug { "Failed to check for updates: ${result.message}" }
        }
    }

    companion {
        private val directoryArgumentName get() = "directory"

        private fun helpLines(vararg lines: String) = lines.joinToString("\u0085")

        private fun shellHelpValues(
            shells: Collection<String> = Shell.available.keys
        ) = "Supported shells: ${shells.joinToString(", ")}"

        private val DefaultTerminalTheme get() = Theme(from = Default) {
            styles["main"] = Themes.Retro.path
            styles["style1"] = Themes.Retro.directory
            styles["style2"] = Themes.Retro.file
            styles["style3"] = Themes.Retro.link
            styles["success"] = Themes.Retro.success
            styles["danger"] = Themes.Retro.danger
            styles["warning"] = Themes.Retro.warning
            styles["info"] = Themes.Retro.info
            styles["muted"] = TextStyles.dim.style
        }
    }

    private class NavHelpFormatter(context: Context) : MordantHelpFormatter(context) {
        override fun styleUsageTitle(title: String) = theme.style("style1")(title)

        override fun styleSectionTitle(title: String) = theme.style("style1")(title)

        override fun normalizeParameter(name: String) = when (name) {
            localization.optionsMetavar() -> theme.style("style2")(super.normalizeParameter(name))
            directoryArgumentName -> theme.style("main")(super.normalizeParameter(name))
            else -> super.normalizeParameter(name)
        }

        override fun styleOptionName(name: String) = theme.style("style2")(name)

        override fun styleArgumentName(name: String) = name

        override fun styleMetavar(metavar: String) = theme.style("style3")(metavar)
    }

    private object NavLocalization : Localization {
        override fun helpOptionMessage() = "Show this message and exit."
    }
}
