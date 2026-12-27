package de.jonasbroeckmann.nav.command

import de.jonasbroeckmann.nav.app.state.State
import de.jonasbroeckmann.nav.config.ConfigProvider
import kotlinx.serialization.Serializable

@Serializable
data class NavResumption(
    val commandOptions: SerializableCommandOptions,
    val config: ConfigProvider.Serialized,
    val state: State.Serialized
)
