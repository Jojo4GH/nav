package de.jonasbroeckmann.nav.config

import de.jonasbroeckmann.nav.command.ConfigCommandOptions
import kotlinx.io.files.Path

interface ConfigProvider {
    val config: Config
    val loadedConfigPath: Path?
    val configCommandOptions: ConfigCommandOptions

    companion {
        operator fun invoke(
            config: Config,
            loadedConfigPath: Path?,
            configCommandOptions: ConfigCommandOptions
        ) = object : ConfigProvider {
            override val config get() = config
            override val loadedConfigPath get() = loadedConfigPath
            override val configCommandOptions get() = configCommandOptions
        }
    }
}

context(configProvider: ConfigProvider)
val config get() = configProvider.config

fun ConfigProvider.findConfigPath() = loadedConfigPath ?: Config.findConfigPath(configCommandOptions, mustExist = false)
