@file:UseSerializers(PathAsStringSerializer::class)

package de.jonasbroeckmann.nav.command

import com.github.ajalt.mordant.rendering.AnsiLevel
import de.jonasbroeckmann.nav.config.Config
import de.jonasbroeckmann.nav.utils.PathAsStringSerializer
import kotlinx.io.files.Path
import kotlinx.serialization.UseSerializers

interface NavCommandOptions : SerializableCommandOptions, ActionCommandOptions, MainCommandOptions {
    val command: NavCliktCommand?
    val resumption: NavResumption?

    companion {
        operator fun invoke(
            command: NavCliktCommand? = null,
            serializableCommandOptions: SerializableCommandOptions = SerializableCommandOptions.Serializable()
        ): NavCommandOptions = object : NavCommandOptions, SerializableCommandOptions by serializableCommandOptions {
            override val command = command
            override val resumption = null
        }

        operator fun invoke(
            command: NavCliktCommand? = null,
            resumption: NavResumption
        ): NavCommandOptions = object : NavCommandOptions, SerializableCommandOptions by resumption.commandOptions {
            override val command = command
            override val resumption = resumption
        }
    }
}

interface SerializableCommandOptions : ActionCommandOptions, MainCommandOptions {
    val debugMode: Boolean
    val directory: Path?

    @kotlinx.serialization.Serializable
    data class Serializable(
        val actionCommandOptions: ActionCommandOptions = ActionCommandOptions.Serializable(),
        val mainCommandOptions: MainCommandOptions = MainCommandOptions.Serializable(),
        override val directory: Path? = null,
        override val debugMode: Boolean = false,
    ) : SerializableCommandOptions, ActionCommandOptions by actionCommandOptions, MainCommandOptions by mainCommandOptions
}

interface ActionCommandOptions {
    val initOption: InitOption?
    val version: Boolean
    val checkUpdate: Boolean
    val completion: Shell?

    @kotlinx.serialization.Serializable
    sealed interface InitOption {
        data object Info : InitOption

        data class Init(val shell: Shell) : InitOption

        data class ProfileLocation(val shell: Shell) : InitOption

        data class ProfileCommand(val shell: Shell) : InitOption
    }

    @kotlinx.serialization.Serializable
    data class Serializable(
        override val initOption: InitOption? = null,
        override val version: Boolean = false,
        override val checkUpdate: Boolean = false,
        override val completion: Shell? = null,
    ) : ActionCommandOptions
}

interface MainCommandOptions : ConfigCommandOptions {
    val showHiddenEntries: Boolean?
    val editConfig: Boolean
    val editor: String?
    val forceAnsiLevel: AnsiLevel?
    val renderMode: RenderModeOption
    val shell: Shell?

    @kotlinx.serialization.Serializable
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

    @kotlinx.serialization.Serializable
    data class Serializable(
        val configCommandOptions: ConfigCommandOptions.Serializable = ConfigCommandOptions.Serializable(),
        override val showHiddenEntries: Boolean? = null,
        override val editConfig: Boolean = false,
        override val editor: String? = null,
        override val forceAnsiLevel: AnsiLevel? = null,
        override val renderMode: RenderModeOption = Auto,
        override val shell: Shell? = null,
    ) : MainCommandOptions, ConfigCommandOptions by configCommandOptions
}
