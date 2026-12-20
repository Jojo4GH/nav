package de.jonasbroeckmann.nav.command

import de.jonasbroeckmann.nav.Constants
import de.jonasbroeckmann.nav.captureOut
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class NavCommandTest : FunSpec({
    test("--version flag prints binary name and version") {
        val output = System.captureOut {
            Nav.main("--version") {
                exitProcess = { }
            }
        }.trim()
        output shouldBe "${Constants.BinaryName} ${Constants.Version}"
    }
})
