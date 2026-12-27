package de.jonasbroeckmann.nav.command

interface ConfigCommandOptions {
    val configPath: String?

    @kotlinx.serialization.Serializable
    data class Serializable(
        override val configPath: String? = null
    ) : ConfigCommandOptions
}
