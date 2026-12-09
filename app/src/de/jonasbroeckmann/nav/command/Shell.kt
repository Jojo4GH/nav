package de.jonasbroeckmann.nav.command

import com.github.ajalt.mordant.rendering.TextStyles
import com.github.ajalt.mordant.terminal.Terminal
import de.jonasbroeckmann.nav.Constants
import de.jonasbroeckmann.nav.Constants.BinaryName
import de.jonasbroeckmann.nav.utils.RealSystemPathSeparator
import de.jonasbroeckmann.nav.utils.which

enum class Shell(
    val shell: String,
    private val pathSanitizer: (String) -> String,
    private val initScript: (binary: String, navFileInHome: String) -> String,
    private val profileLocation: String,
    private val profileCommand: String,
    val execCommandArgs: (String) -> List<String>
) {
    BASH(
        shell = "bash",
        pathSanitizer = UnixPathSanitizer,
        initScript = { binary, navFileInHome ->
            $$"""
            function nav () {
                "$$binary" --shell bash "$@"
                navFile="$HOME/$$navFileInHome"
                if [ -f "$navFile" ]; then
                    newDir=$(cat "$navFile")
                    if [ -n "$newDir" ]; then
                        cd "$newDir" || exit
                        rm -f "$navFile"
                    fi
                fi
            }
            """.trimIndent()
        },
        profileLocation = "~/.bashrc",
        profileCommand = $$"""eval "$($$BinaryName --init bash)"""",
        execCommandArgs = { listOf("-c", it) }
    ),
    ZSH(
        shell = "zsh",
        pathSanitizer = UnixPathSanitizer,
        initScript = { binary, navFileInHome ->
            $$"""
            function nav {
                "$$binary" --shell zsh "$@"
                navFile="$HOME/$$navFileInHome"
                if [[ -f "$navFile" ]]; then
                    newDir=$(cat "$navFile")
                    if [[ -n "$newDir" ]]; then
                        cd "$newDir" || exit
                        rm -f "$navFile"
                    fi
                fi
            }
            """.trimIndent()
        },
        profileLocation = "~/.zshrc",
        profileCommand = $$"""eval "$($$BinaryName --init zsh)"""",
        execCommandArgs = { listOf("-c", it) }
    ),
    PWSH(
        shell = "pwsh",
        pathSanitizer = WindowsPathSanitizer,
        initScript = { binary, navFileInHome ->
            $$"""
            function nav {
                & "$$binary" --shell pwsh @args
                $navFile = "$HOME\$$navFileInHome"
                if (Test-Path $navFile) {
                    $newDir = Get-Content $navFile
                    if ($newDir) {
                        Set-Location $newDir
                        Remove-Item $navFile
                    }
                }
            }
            """.trimIndent()
        },
        profileLocation = $$"$PROFILE",
        profileCommand = "Invoke-Expression (& $$BinaryName --init pwsh | Out-String)",
        execCommandArgs = { listOf("-NoProfile", "-c", it) }
    ),
    POWERSHELL(
        shell = "powershell",
        pathSanitizer = WindowsPathSanitizer,
        initScript = { binary, navFileInHome ->
            $$"""
            function nav {
                & "$$binary" --shell powershell @args
                $navFile = "$HOME\$$navFileInHome"
                if (Test-Path $navFile) {
                    $newDir = Get-Content $navFile
                    if ($newDir) {
                        Set-Location $newDir
                        Remove-Item $navFile
                    }
                }
            }
            """.trimIndent()
        },
        profileLocation = $$"$PROFILE",
        profileCommand = "Invoke-Expression (& $$BinaryName --init powershell | Out-String)",
        execCommandArgs = { listOf("-NoProfile", "-c", it) }
    );

    fun printInitScript() {
        val binary = which(BinaryName) ?: error("Could not find $BinaryName binary")
        println(initScript(pathSanitizer(binary.toString()), pathSanitizer(CDFile.PathInUserHome.toString())))
    }

    fun printProfileLocation() {
        println(profileLocation)
    }

    fun printProfileCommand() {
        println(profileCommand)
    }

    fun printInitInfo(terminal: Terminal) = with(terminal) {
        println(
            """
            ${theme.style("style1")(shell.padEnd(maxShellNameLength))}
            ${TextStyles.dim("Add the following to the end of ")}${theme.style("style2")(profileLocation)}${TextStyles.dim(":")}
            
                $profileCommand
            
            """.trimIndent()
        )
    }

    companion {
        val available: Map<String, Shell> by lazy { entries.associateBy { it.shell } }

        fun printCompleteInitInfo(terminal: Terminal) = with(terminal) {
            entries.forEach { it.printInitInfo(terminal) }
            println(TextStyles.dim("Other shells may also work with the bash or zsh commands."))
            println(TextStyles.dim("To request support for other shells, visit ${TextStyles.italic(Constants.IssuesUrl)}."))
        }

        operator fun invoke(shellName: String) = entries
            .firstOrNull { it.shell.equals(shellName, ignoreCase = true) }
            ?: error("Unknown shell: $shellName")

        private val maxShellNameLength by lazy { entries.maxOf { it.shell.length } }
    }
}

private val UnixPathSanitizer: (String) -> String = {
    it.replace(RealSystemPathSeparator, '/')
}

private val WindowsPathSanitizer: (String) -> String = {
    it.replace(RealSystemPathSeparator, '\\')
}
