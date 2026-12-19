package de.jonasbroeckmann.nav.app

import de.jonasbroeckmann.nav.Logger
import de.jonasbroeckmann.nav.app.macros.MacroProvider
import de.jonasbroeckmann.nav.app.macros.components.DefaultMacro
import de.jonasbroeckmann.nav.app.macros.onLoaded
import de.jonasbroeckmann.nav.command.CommandContext
import de.jonasbroeckmann.nav.command.TerminalLogger
import de.jonasbroeckmann.nav.config.Config
import de.jonasbroeckmann.nav.config.ConfigProvider
import de.jonasbroeckmann.nav.config.StylesProvider
import de.jonasbroeckmann.nav.printlnOnDebug
import de.jonasbroeckmann.nav.utils.EnvironmentVariables
import de.jonasbroeckmann.nav.utils.which
import kotlinx.serialization.encodeToString

interface FullContext : TerminalLogger, ConfigProvider, StylesProvider, MacroProvider {
    val command: CommandContext

    val editorCommand: String?

    val accessibilitySimpleColors: Boolean
    val accessibilityDecorations: Boolean

    val showHiddenEntries get() = command.options.showHiddenEntries ?: context.config.showHiddenEntries

    companion {
        operator fun invoke(
            logger: TerminalLogger,
            command: CommandContext,
            configProvider: ConfigProvider
        ): FullContext = FullContextImpl(
            logger = logger,
            command = command,
            configProvider = configProvider
        )
    }
}

context(context: FullContext)
val context get() = context

private class FullContextImpl(
    logger: TerminalLogger,
    override val command: CommandContext,
    configProvider: ConfigProvider
) : FullContext,
    TerminalLogger by logger,
    ConfigProvider by configProvider,
    MacroProvider by MacroProvider(DefaultMacro.macros + configProvider.config.macros).onLoaded({
        logger.printlnOnDebug { "\nLoaded ${it.size} macros:" }
        logger.printlnOnDebug { Config.Yaml.encodeToString(it) + "\n" }
    }) {
    override val editorCommand by lazy {
        // override editor from command line argument or config or fill in default editor
        command.options.editor
            ?.also { printlnOnDebug { "Using editor from command line argument: $it" } }
            ?: config.editor
            ?: findDefaultEditorCommand()
    }

    override val styles by lazy {
        // override from command line argument or config or fill in based on terminal capabilities
        val useSimpleColors = command.options.renderMode.accessibility.simpleColors
            ?: config.accessibility.simpleColors
            ?: when (terminal.terminalInfo.ansiLevel) {
                TRUECOLOR, ANSI256 -> false
                ANSI16, NONE -> true
            }
        config.partialColors filledWith when (useSimpleColors) {
            true -> config.partialColors.simpleTheme.styles
            false -> config.partialColors.theme.styles
        }
    }

    override val accessibilitySimpleColors by lazy {
        command.options.renderMode.accessibility.simpleColors
            ?: config.accessibility.simpleColors
            ?: when (terminal.terminalInfo.ansiLevel) {
                TRUECOLOR, ANSI256 -> false
                ANSI16, NONE -> true
            }
    }

    override val accessibilityDecorations by lazy {
        command.options.renderMode.accessibility.decorations
            ?: config.accessibility.decorations
            ?: when (terminal.terminalInfo.ansiLevel) {
                TRUECOLOR, ANSI256, ANSI16 -> false
                NONE -> true
            }
    }

    companion {
        private val DefaultEditorPrograms = listOf("nano", "nvim", "vim", "vi", "code", "notepad")

        context(logger: Logger)
        private fun findDefaultEditorCommand(): String? {
            logger.printlnOnDebug { "Searching for default editor:" }

            fun checkEnvVar(name: String): String? {
                val value = EnvironmentVariables[name]?.trim() ?: run {
                    logger.printlnOnDebug { $$"  $$$name not set" }
                    return null
                }
                if (value.isBlank()) {
                    logger.printlnOnDebug { $$"  $$$name is empty" }
                    return null
                }
                logger.printlnOnDebug { $$"  Using value of $$$name: $$value" }
                return value
            }

            fun checkProgram(name: String): String? {
                val path = which(name) ?: run {
                    logger.printlnOnDebug { $$"  $$name not found in $PATH" }
                    return null
                }
                logger.printlnOnDebug { "  Found $name at $path" }
                return "\"$path\"" // quote path to handle spaces
            }

            return sequence {
                yield(checkEnvVar("EDITOR"))
                yield(checkEnvVar("VISUAL"))
                DefaultEditorPrograms.forEach { name ->
                    yield(checkProgram(name))
                }
            }.filterNotNull().firstOrNull().also {
                if (it == null) {
                    logger.danger("Could not find a default editor")
                    logger.warning(specifyEditorMessage)
                }
            }
        }

        private val specifyEditorMessage: String get() {
            return $$"""Please specify an editor via the --editor CLI option, the config file or the $EDITOR environment variable"""
        }
    }
}
