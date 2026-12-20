package de.jonasbroeckmann.nav.app

interface CommandRunner {
    fun runCommand(command: String, collectOutput: Boolean = false, collectError: Boolean = false): Result?

    data class Result(
        val exitCode: Int,
        val stdout: String?,
        val stderr: String?
    ) {
        val isSuccess get() = exitCode == 0
    }
}
