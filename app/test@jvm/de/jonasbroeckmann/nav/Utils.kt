package de.jonasbroeckmann.nav

import com.github.ajalt.mordant.input.InputEvent
import de.jonasbroeckmann.nav.app.MainScope
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import kotlin.collections.plusAssign
import kotlin.time.Duration.Companion.seconds

companion fun System.captureOut(block: () -> Unit): String {
    val original = out
    val captured = ByteArrayOutputStream()
    setOut(PrintStream(captured))
    try {
        block()
    } finally {
        setOut(original)
    }
    return captured.toString()
}

context(testFullContext: TestFullContext)
suspend fun MainScope.performInputs(
    vararg inputEvent: InputEvent
) {
    testFullContext.testTerminalInterface.inputEvents += inputEvent
    tickUntil(timeout = 0.1.seconds)
}
