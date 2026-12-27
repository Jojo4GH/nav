@file:UseSerializers(PathAsStringSerializer::class)

package de.jonasbroeckmann.nav.config

import de.jonasbroeckmann.nav.command.ConfigCommandOptions
import de.jonasbroeckmann.nav.utils.PathAsStringSerializer
import kotlinx.io.files.Path
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

interface ConfigProvider {
    val config: Config
    val loadedConfigPath: Path?
    val configCommandOptions: ConfigCommandOptions

    @Serializable
    data class Serialized private constructor(
        val config: Config,
        val loadedConfigPath: Path?
    ) {
        constructor(configProvider: ConfigProvider) : this(
            config = configProvider.config,
            loadedConfigPath = configProvider.loadedConfigPath
        )

        fun toConfigProvider(configCommandOptions: ConfigCommandOptions) = ConfigProvider(
            config = config,
            loadedConfigPath = loadedConfigPath,
            configCommandOptions = configCommandOptions
        )
    }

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
