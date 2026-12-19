package de.jonasbroeckmann.nav.command

import com.github.ajalt.mordant.rendering.AnsiLevel
import de.jonasbroeckmann.nav.config.Config
import kotlinx.io.files.Path

interface NavCommandOptions : ActionCommandOptions, MainCommandOptions {
    val command: NavCliktCommand?
    val debugMode: Boolean
    val directory: Path?

    companion {
        @Suppress("detekt:Wrapping")
        operator fun invoke(
            command: NavCliktCommand? = null,
            actionCommandOptions: ActionCommandOptions = ActionCommandOptions(),
            mainCommandOptions: MainCommandOptions = MainCommandOptions(),
            debugMode: Boolean = false,
            directory: Path? = null,
        ): NavCommandOptions = object : NavCommandOptions,
            ActionCommandOptions by actionCommandOptions,
            MainCommandOptions by mainCommandOptions {
            override val command = command
            override val debugMode = debugMode
            override val directory = directory
        }
    }
}

interface ActionCommandOptions {
    val initOption: InitOption?
    val version: Boolean
    val checkUpdate: Boolean
    val completion: Shell?

    sealed interface InitOption {
        data object Info : InitOption

        data class Init(val shell: Shell) : InitOption

        data class ProfileLocation(val shell: Shell) : InitOption

        data class ProfileCommand(val shell: Shell) : InitOption
    }

    companion {
        operator fun invoke(
            initOption: InitOption? = null,
            version: Boolean = false,
            checkUpdate: Boolean = false,
            completion: Shell? = null,
        ) = object : ActionCommandOptions {
            override val initOption = initOption
            override val version = version
            override val checkUpdate = checkUpdate
            override val completion = completion
        }
    }
}

interface MainCommandOptions : ConfigCommandOptions {
    val showHiddenEntries: Boolean?
    val editConfig: Boolean
    val editor: String?
    val forceAnsiLevel: AnsiLevel?
    val renderMode: RenderModeOption
    val shell: Shell?

    enum class RenderModeOption(
        val label: String,
        val accessibility: Config.Accessibility,
        val forceNoColor: Boolean = false
    ) {
        Auto("auto", Config.Accessibility()),
        Simple("simple", Config.Accessibility(simpleColors = true)),
        Accessible("accessible", Config.Accessibility(decorations = true)),
        SimpleAccessible("simple-accessible", Config.Accessibility(simpleColors = true, decorations = true)),
        NoColor("no-color", Config.Accessibility(simpleColors = true, decorations = true), forceNoColor = true)
    }

    companion {
        operator fun invoke(
            showHiddenEntries: Boolean? = null,
            configPath: String? = null,
            editConfig: Boolean = false,
            editor: String? = null,
            forceAnsiLevel: AnsiLevel? = null,
            renderMode: RenderModeOption = RenderModeOption.Auto,
            shell: Shell? = null,
        ) = object : MainCommandOptions {
            override val showHiddenEntries = showHiddenEntries
            override val configPath = configPath
            override val editConfig = editConfig
            override val editor = editor
            override val forceAnsiLevel = forceAnsiLevel
            override val renderMode = renderMode
            override val shell = shell
        }
    }
}
