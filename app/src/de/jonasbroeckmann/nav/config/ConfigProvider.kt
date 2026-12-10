package de.jonasbroeckmann.nav.config

import de.jonasbroeckmann.nav.command.ConfigOptions
import kotlinx.io.files.Path

interface ConfigProvider {
    val config: Config
    val loadedConfigPath: Path?
    val configOptions: ConfigOptions

    companion {
        operator fun invoke(
            config: Config,
            loadedConfigPath: Path?,
            configOptions: ConfigOptions
        ) = object : ConfigProvider {
            override val config get() = config
            override val loadedConfigPath get() = loadedConfigPath
            override val configOptions get() = configOptions
        }
    }
}

context(configProvider: ConfigProvider)
val config get() = configProvider.config
