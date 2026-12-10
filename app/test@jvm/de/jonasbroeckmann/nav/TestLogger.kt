package de.jonasbroeckmann.nav

import com.github.ajalt.mordant.terminal.Terminal
import com.github.ajalt.mordant.terminal.TerminalInterface
import de.jonasbroeckmann.nav.command.TerminalLogger

class TestLogger(
    override val debugMode: Boolean,
    terminalInterface: TerminalInterface
) : TerminalLogger {
    override val terminal = Terminal(terminalInterface = terminalInterface)

    override fun println(message: Any?) = terminal.println(message)

    override fun info(message: Any?) = terminal.println("INFO: $message")

    override fun success(message: Any?) = terminal.println("SUCCESS: $message")

    override fun warning(message: Any?) = terminal.println("WARNING: $message")

    override fun danger(message: Any?) = terminal.println("DANGER: $message")
}
