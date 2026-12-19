package de.jonasbroeckmann.nav

import de.jonasbroeckmann.nav.app.FullContext
import de.jonasbroeckmann.nav.command.CommandContext
import de.jonasbroeckmann.nav.command.NavCommandOptions
import de.jonasbroeckmann.nav.config.Config
import de.jonasbroeckmann.nav.config.ConfigProvider
import de.jonasbroeckmann.nav.utils.Paths
import kotlinx.io.files.Path

class TestFullContext(
    startingDirectory: Path = Paths.WorkingDirectory,
    options: NavCommandOptions = NavCommandOptions(),
    config: Config = Config.Default,
    loadedConfigPath: Path? = null,
    val testTerminalInterface: TestTerminalInterface = TestTerminalInterface(),
    val testLogger: TestLogger = TestLogger(
        debugMode = false,
        terminalInterface = testTerminalInterface
    )
) : FullContext by FullContext(
    logger = testLogger,
    command = CommandContext(
        startingDirectory = startingDirectory,
        options = options
    ),
    configProvider = ConfigProvider(
        config = config,
        loadedConfigPath = loadedConfigPath,
        configCommandOptions = options
    )
)
