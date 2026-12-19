@file:UseSerializers(KeyboardEventAsStringSerializer::class)

package de.jonasbroeckmann.nav.config

import com.akuleshov7.ktoml.TomlInputConfig
import com.akuleshov7.ktoml.TomlOutputConfig
import com.akuleshov7.ktoml.file.TomlFileReader
import com.charleskorn.kaml.Yaml
import com.charleskorn.kaml.YamlConfiguration
import com.charleskorn.kaml.YamlException
import com.github.ajalt.mordant.input.KeyboardEvent
import de.jonasbroeckmann.nav.Logger
import de.jonasbroeckmann.nav.app.macros.MacroProvider
import de.jonasbroeckmann.nav.app.macros.components.Macro
import de.jonasbroeckmann.nav.app.state.Entry
import de.jonasbroeckmann.nav.app.state.State
import de.jonasbroeckmann.nav.app.ui.EntryColumn
import de.jonasbroeckmann.nav.command.ConfigCommandOptions
import de.jonasbroeckmann.nav.dangerThrowable
import de.jonasbroeckmann.nav.framework.input.NavigationKeys
import de.jonasbroeckmann.nav.framework.semantics.Autocomplete
import de.jonasbroeckmann.nav.framework.utils.*
import de.jonasbroeckmann.nav.printlnOnDebug
import de.jonasbroeckmann.nav.utils.EnvironmentVariables
import de.jonasbroeckmann.nav.utils.KeyboardEventAsStringSerializer
import de.jonasbroeckmann.nav.utils.Paths
import de.jonasbroeckmann.nav.utils.parseColor
import kotlinx.io.files.Path
import kotlinx.io.okio.asOkioSource
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import okio.use

@Serializable
data class Config private constructor(
    val editor: String? = null,
    val hideHints: Boolean = false,
    val clearOnExit: Boolean = true,

    val limitToTerminalHeight: Boolean = true,
    val maxVisibleEntries: Int = 40,
    val maxVisiblePathElements: Int = 6,
    val showHiddenEntries: Boolean = false,
    val inputTimeoutMillis: Int = 4,
    val suppressInitCheck: Boolean = false,
    val autoCheckForUpdates: Boolean = true,

    val shownColumns: List<EntryColumn> = listOf(
        Permissions,
        // HardLinkCount,
        // UserName,
        // GroupName,
        EntrySize,
        LastModified,
    ),

    val keys: Keys = Keys(),

    @SerialName("colors")
    val partialColors: PartialColors = PartialColors(),
    val accessibility: Accessibility = Accessibility(),
    val autocomplete: AutocompleteConfig = AutocompleteConfig(),
    val modificationTime: ModificationTime = ModificationTime(),

    val entryMacros: List<EntryMacro> = emptyList(),
    override val macros: List<Macro> = emptyList(),
) : MacroProvider {
    @Serializable
    data class Keys(
        override val cursor: Cursor = Cursor(),
        override val nav: Nav = Nav(),
        override val menu: Menu = Menu(),
        override val submit: KeyboardEvent = KeyboardEvent("Enter"),
        override val cancel: KeyboardEvent = EscapeOrDelete,
        override val filter: Filter = Filter()
    ) : NavigationKeys {
        @Serializable
        data class Cursor(
            override val up: KeyboardEvent = KeyboardEvent("ArrowUp"),
            override val down: KeyboardEvent = KeyboardEvent("ArrowDown"),
            override val home: KeyboardEvent = KeyboardEvent("Home"),
            override val end: KeyboardEvent = KeyboardEvent("End")
        ) : NavigationKeys.Cursor

        @Serializable
        data class Menu(
            override val up: KeyboardEvent = KeyboardEvent("PageUp"),
            override val down: KeyboardEvent = KeyboardEvent("PageDown"),
        ) : NavigationKeys.Menu

        @Serializable
        data class Nav(
            override val up: KeyboardEvent = KeyboardEvent("ArrowLeft"),
            override val into: KeyboardEvent = KeyboardEvent("ArrowRight"),
            override val open: KeyboardEvent = KeyboardEvent("ArrowRight")
        ) : NavigationKeys.Nav

        @Serializable
        data class Filter(
            override val autocomplete: KeyboardEvent = KeyboardEvent("Tab"),
            override val clear: KeyboardEvent = EscapeOrDelete
        ) : NavigationKeys.Filter
    }

    @Serializable
    data class PartialColors(
        val theme: Theme = Retro,
        val simpleTheme: Theme = Monochrome,

        val path: String? = null,
        val filter: String? = null,
        val filterMarker: String? = null,
        val keyHints: String? = null,
        val keyHintLabels: String? = null,
        val genericElements: String? = null,

        val permissionRead: String? = null,
        val permissionWrite: String? = null,
        val permissionExecute: String? = null,
        val permissionHeader: String? = null,
        val hardlinkCount: String? = null,
        val hardlinkCountHeader: String? = null,
        val user: String? = null,
        val userHeader: String? = null,
        val group: String? = null,
        val groupHeader: String? = null,
        val entrySize: String? = null,
        val entrySizeHeader: String? = null,
        val modificationTime: String? = null,
        val modificationTimeHeader: String? = null,

        val directory: String? = null,
        val file: String? = null,
        val link: String? = null,
        val nameHeader: String? = null,
        val nameDecorations: String? = null,
    ) {
        @Suppress("detekt:CyclomaticComplexMethod")
        infix fun filledWith(styles: Styles): Styles = Styles(
            path = path?.parseColor() ?: styles.path,
            filter = filter?.parseColor() ?: styles.filter,
            filterMarker = filterMarker?.parseColor() ?: styles.filterMarker,
            keyHints = keyHints?.parseColor() ?: styles.keyHints,
            keyHintLabels = keyHintLabels?.parseColor() ?: styles.keyHintLabels,
            genericElements = genericElements?.parseColor() ?: styles.genericElements,
            permissionRead = permissionRead?.parseColor() ?: styles.permissionRead,
            permissionWrite = permissionWrite?.parseColor() ?: styles.permissionWrite,
            permissionExecute = permissionExecute?.parseColor() ?: styles.permissionExecute,
            permissionHeader = permissionHeader?.parseColor() ?: styles.permissionHeader,
            hardlinkCount = hardlinkCount?.parseColor() ?: styles.hardlinkCount,
            hardlinkCountHeader = hardlinkCountHeader?.parseColor() ?: styles.hardlinkCountHeader,
            user = user?.parseColor() ?: styles.user,
            userHeader = userHeader?.parseColor() ?: styles.userHeader,
            group = group?.parseColor() ?: styles.group,
            groupHeader = groupHeader?.parseColor() ?: styles.groupHeader,
            entrySize = entrySize?.parseColor() ?: styles.entrySize,
            entrySizeHeader = entrySizeHeader?.parseColor() ?: styles.entrySizeHeader,
            modificationTime = modificationTime?.parseColor() ?: styles.modificationTime,
            modificationTimeHeader = modificationTimeHeader?.parseColor() ?: styles.modificationTimeHeader,
            directory = directory?.parseColor() ?: styles.directory,
            file = file?.parseColor() ?: styles.file,
            link = link?.parseColor() ?: styles.link,
            nameHeader = nameHeader?.parseColor() ?: styles.nameHeader,
            nameDecorations = nameDecorations?.parseColor() ?: styles.nameDecorations,
        )

        @Suppress("unused")
        @Serializable
        enum class Theme(val styles: Styles) {
            Retro(Themes.Retro),
            Monochrome(Themes.Monochrome),
            SimpleColor(Themes.SimpleColor),
            Random(Themes.Random),
            Sunset(Themes.Sunset),
            Xmas(Themes.Xmas),
            Hub(Themes.Hub),
            Ice(Themes.Ice),
            Darcula(Themes.Darcula),
            AtomOneDark(Themes.AtomOneDark),
            HackerHacker(Themes.HackerHacker),
        }
    }

    @Serializable
    data class Accessibility(
        val decorations: Boolean? = null,
        val simpleColors: Boolean? = null
    )

    @Serializable
    data class AutocompleteConfig(
        @SerialName("style")
        private val styleConfig: Style = Style.CommonPrefixCycle,
        @SerialName("autoNavigation")
        private val autoNavigationConfig: AutoNavigation = AutoNavigation.OnSingleAfterCompletion,
    ) : Autocomplete {
        override val style get() = styleConfig.value
        override val autoNavigation get() = autoNavigationConfig.value

        @Suppress("unused")
        @Serializable
        enum class Style(val value: Autocomplete.Style) {
            /** Auto complete the largest common prefix and stop */
            CommonPrefixStop(Autocomplete.Style.CommonPrefixStop),

            /** Auto complete the largest common prefix and cycle through all entries */
            CommonPrefixCycle(Autocomplete.Style.CommonPrefixCycle),
        }

        @Suppress("unused")
        @Serializable
        enum class AutoNavigation(val value: Autocomplete.AutoNavigation) {
            /** Do not auto navigate */
            None(Autocomplete.AutoNavigation.None),

            /** Auto complete the entry and on second action navigate */
            OnSingleAfterCompletion(Autocomplete.AutoNavigation.OnSingleAfterCompletion),

            /** Auto complete the entry and navigate immediately (not recommended) */
            OnSingle(Autocomplete.AutoNavigation.OnSingle),
        }
    }

    @Serializable
    data class ModificationTime(
        val minimumBrightness: Double = 0.4,
        val halfBrightnessAtHours: Double = 12.0
    )

    @Serializable
    data class EntryMacro(
        /** Allows placeholders */
        val description: String,
        val onFile: Boolean = false,
        val onDirectory: Boolean = false,
        val onSymbolicLink: Boolean = false,
        /** Allows placeholders */
        val command: String,
        val afterCommand: AfterMacroCommand = AfterMacroCommand.DoNothing,
        val afterSuccessfulCommand: AfterMacroCommand = afterCommand,
        val afterFailedCommand: AfterMacroCommand = afterCommand,
        val quickMacroKey: KeyboardEvent? = null
    ) {
        context(state: State)
        fun computeDescription(
            currentEntry: Entry
        ) = description.replacePlaceholders(
            state = state,
            currentEntry = currentEntry
        )

        context(state: State)
        fun computeCondition(): Boolean {
            val currentEntry = state.currentItem
            return when (currentEntry?.type) {
                null -> false
                SymbolicLink -> onSymbolicLink
                Directory -> onDirectory
                RegularFile -> onFile
                Unknown -> false
            }
        }

        context(state: State)
        fun computeCommand(
            currentEntry: Entry
        ) = command.replacePlaceholders(
            state = state,
            currentEntry = currentEntry
        )

        private fun String.replacePlaceholders(
            state: State,
            currentEntry: Entry
        ) = this
            .replace(PLACEHOLDER_INITIAL_DIR, Paths.WorkingDirectory.toString())
            .replace(PLACEHOLDER_DIR, state.directory.toString())
            .replace(PLACEHOLDER_ENTRY_PATH, currentEntry.path.toString())
            .replace(PLACEHOLDER_ENTRY_NAME, currentEntry.path.name)
            .replace(PLACEHOLDER_FILTER, state.filter)

        companion {
            private const val PLACEHOLDER_INITIAL_DIR = "{initialDir}"
            private const val PLACEHOLDER_DIR = "{dir}"
            private const val PLACEHOLDER_ENTRY_PATH = "{entryPath}"
            private const val PLACEHOLDER_ENTRY_NAME = "{entryName}"
            private const val PLACEHOLDER_FILTER = "{filter}"
        }
    }

    @Serializable
    enum class AfterMacroCommand {
        DoNothing,
        ExitAtCurrentDirectory,
        ExitAtInitialDirectory,
    }

    companion {
        val Default = Config()

        val DefaultPaths by lazy {
            listOf(
                Paths.UserHome / ".config" / "nav.yaml",
                Paths.UserHome / ".config" / "nav.yml",
                Paths.UserHome / ".config" / "nav.toml",
            )
        }
        const val ENV_VAR_NAME = "NAV_CONFIG"

        fun findFilePath(
            explicitPaths: List<Path> = emptyList(),
            defaultPaths: List<Path> = emptyList(),
            mustExist: Boolean = true,
            onInvalidExplicitPath: ((Path) -> Nothing)? = null
        ): Path? {
            val explicitPath = explicitPaths.firstOrNull { it.isValidFile(mustExist) }
            if (explicitPath == null && explicitPaths.isNotEmpty() && onInvalidExplicitPath != null) {
                onInvalidExplicitPath(explicitPaths.first())
            }
            return run {
                explicitPath
                    ?: defaultPaths.firstOrNull { it.exists() && it.isRegularFile() } // Prefer existing files
                    ?: defaultPaths.firstOrNull { it.isValidFile(mustExist) }
            }?.let {
                if (it.exists()) it.absolute() else null
            }
        }

        fun findConfigPath(
            options: ConfigCommandOptions,
            mustExist: Boolean,
            onInvalidExplicitPath: ((Path) -> Nothing)? = null
        ) = findFilePath(
            explicitPaths = listOfNotNull(
                options.configPath?.let { Path(it) },
                EnvironmentVariables[ENV_VAR_NAME]?.takeUnless { it.isBlank() }?.let { Path(it) }
            ),
            defaultPaths = DefaultPaths,
            mustExist = mustExist,
            onInvalidExplicitPath = onInvalidExplicitPath
        )

        @Suppress("detekt:ReturnCount")
        context(logger: Logger)
        fun load(options: ConfigCommandOptions): ConfigProvider {
            fun errorOnLoad(e: Exception, message: Any?): Config {
                logger.dangerThrowable(e, "Could not load config: $message")
                logger.warning("Using default config")
                return Default
            }
            try {
                val path = findConfigPath(
                    options = options,
                    mustExist = true,
                    onInvalidExplicitPath = {
                        throw IllegalArgumentException(
                            "The specified config does not exist or is not a file: $it"
                        )
                    }
                ) ?: run {
                    logger.printlnOnDebug { "Could not find config, using default" }
                    return ConfigProvider(
                        config = Default,
                        loadedConfigPath = null,
                        configCommandOptions = options
                    )
                }
                val [_, extension] = path.nameAndExtension
                val config = when (extension?.lowercase()) {
                    "yaml", "yml" -> loadFromYaml(path)
                    "toml" -> loadFromToml(path)
                    else -> {
                        logger.danger("Could not determine type of config file for: $path")
                        logger.warning("Using default config")
                        Default
                    }
                }
                return ConfigProvider(
                    config = config,
                    loadedConfigPath = path,
                    configCommandOptions = options
                )
            } catch (e: YamlException) {
                return ConfigProvider(
                    config = errorOnLoad(e, e),
                    loadedConfigPath = null,
                    configCommandOptions = options
                )
            } catch (e: Exception) {
                return ConfigProvider(
                    config = errorOnLoad(e, e.message),
                    loadedConfigPath = null,
                    configCommandOptions = options
                )
            }
        }

        private fun loadFromYaml(path: Path) = path.source().asOkioSource().use { source ->
            Yaml.decodeFromSource(
                deserializer = serializer(),
                source = source
            )
        }

        private fun loadFromToml(path: Path) = Toml.decodeFromFile(
            deserializer = serializer(),
            tomlFilePath = path.toString()
        )

        val Yaml by lazy {
            Yaml(
                configuration = YamlConfiguration(
                    encodeDefaults = false,
                    strictMode = true,
                    breakScalarsAt = Int.MAX_VALUE,
                    multiLineStringStyle = Literal
                )
            )
        }

        val Toml by lazy {
            TomlFileReader(
                inputConfig = TomlInputConfig(
                    ignoreUnknownNames = false
                ),
                outputConfig = TomlOutputConfig(
                    ignoreDefaultValues = true
                )
            )
        }

        private val EscapeOrDelete get() = KeyboardEvent("Escape")
    }
}

private fun Path.isValidFile(mustExist: Boolean) = when {
    exists() -> isRegularFile()
    mustExist -> false
    else -> true
}
