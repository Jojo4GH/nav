package de.jonasbroeckmann.nav.command

import com.github.ajalt.clikt.completion.CompletionCandidates
import com.github.ajalt.clikt.core.*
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
import com.github.ajalt.clikt.parameters.options.*
import com.github.ajalt.clikt.parameters.transform.theme
import com.github.ajalt.clikt.parameters.types.choice
import com.github.ajalt.mordant.rendering.AnsiLevel
import com.github.ajalt.mordant.rendering.TextStyles
import com.github.ajalt.mordant.rendering.Theme
import com.github.ajalt.mordant.terminal.Terminal
import de.jonasbroeckmann.nav.Constants
import de.jonasbroeckmann.nav.command.ActionCommandOptions.InitOption
import de.jonasbroeckmann.nav.config.Config
import de.jonasbroeckmann.nav.config.Themes
import de.jonasbroeckmann.nav.framework.utils.absolute
import de.jonasbroeckmann.nav.framework.utils.metadataOrNull
import de.jonasbroeckmann.nav.utils.cleaned
import de.jonasbroeckmann.nav.utils.customTerminalInterface
import kotlinx.io.files.Path
import kotlinx.serialization.json.Json

class NavCliktCommand : CliktCommand(name = Constants.BinaryName) {
    init {
        context {
            terminal = defaultTerminal()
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

    private val mainCommandOptions: MainCommandOptions by CommandOptionsGroup()

    private class CommandOptionsGroup :
        OptionGroup(
            name = "Configuration",
            help = "Options to configure the behavior of ${Constants.BinaryName}"
        ),
        MainCommandOptions {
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
                MainCommandOptions.RenderModeOption.entries.associateBy { it.label },
                ignoreCase = true
            )
            .default(Auto, defaultForHelp = MainCommandOptions.RenderModeOption.Auto.label)
            .help {
                helpLines(
                    "Configures how the ${Constants.BinaryName} is rendered:",
                    *MainCommandOptions.RenderModeOption.entries.map { mode ->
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
            help = "Prints information about how to initialize ${Constants.BinaryName} correctly"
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
        help = "Options related to ${Constants.BinaryName} initialization"
    ).single()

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
        help = "Start ${Constants.BinaryName} in this directory.",
        completionCandidates = CompletionCandidates.Path
    )
        .convert { Path(it).absolute().cleaned() }
        .optional()
        .validate {
            val metadata = it.metadataOrNull() ?: fail("\"$it\": No such file or directory")
            require(metadata.isDirectory) { "\"$it\": Not a directory" }
        }

    override fun helpEpilog(context: Context) = context.theme.muted(
        "Version: ${Constants.Version} • Report issues at: ${Constants.IssuesUrl}"
    )

    private val resume by option(
        "--resume",
        hidden = true
    ).convert {
        Json.decodeFromString<NavResumption>(it)
    }

    val commandOptions by lazy {
        resume?.let {
            NavCommandOptions(
                command = this,
                resumption = it
            )
        }
            ?: NavCommandOptions(
                command = this,
                serializableCommandOptions = SerializableCommandOptions.Serializable(
                    actionCommandOptions = ActionCommandOptions.Serializable(
                        initOption = initOption,
                        version = version,
                        checkUpdate = checkUpdate,
                        completion = completion
                    ),
                    mainCommandOptions = mainCommandOptions,
                    debugMode = debugMode,
                    directory = directory
                )
            )
    }

    override fun run() {
        currentContext.exitProcess(Nav.run(commandOptions))
    }

    companion {
        fun defaultTerminal() = when (val terminalInterface = customTerminalInterface()) {
            null -> Terminal(theme = DefaultTerminalTheme)
            else -> Terminal(theme = DefaultTerminalTheme, terminalInterface = terminalInterface)
        }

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
