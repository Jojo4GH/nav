import org.jetbrains.amper.plugins.Input
import org.jetbrains.amper.plugins.TaskAction
import java.nio.file.Path
import kotlin.io.path.readText

@TaskAction
fun verifyVersion(
    actualVersion: String?,
    @Input moduleFile: Path,
    @Input pkgbuildFile: Path,
) {
    requireNotNull(actualVersion)

    val versionFromEnvironment = System.getenv(NAV_VERIFY_VERSION)?.takeIf { it.isNotBlank() }
    if (versionFromEnvironment != null) {
        val expectedVersion = versionFromEnvironment.trim().removePrefix("v")
        check(actualVersion == expectedVersion) {
            "✗ Project version '$actualVersion' does not match '$expectedVersion' from $NAV_VERIFY_VERSION"
        }
        println("✓ Project version matches '$expectedVersion'")
    } else {
        println("$NAV_VERIFY_VERSION is not set, skipping")
    }

    var error = false
    fun Path.verifyVersion(regex: Regex) {
        try {
            val matches = regex.findAll(readText()).toList()
            check(matches.isNotEmpty()) { "Could not find version in $this" }
            check(matches.size <= 1) { "Found multiple versions in $this" }
            val version = matches.single().groupValues[1]
            check(version == actualVersion) {
                "Version '$version' does not match the project version '$actualVersion'"
            }
            println("✓ Verified version in $this")
        } catch (e: IllegalStateException) {
            error = true
            System.err.println("✗ $this: ${e.message}")
        }
    }

    pkgbuildFile.verifyVersion(Regex("""\r?\npkgver="(.*)"\r?\n"""))
    moduleFile.verifyVersion(Regex("""- name: Version\r?\n\s*value: ([0-9.]*)\r?\n"""))


    check(!error) { "✗ Version verification failed" }
    println("✓ Version '$actualVersion' verified successfully")
}

private const val NAV_VERIFY_VERSION = "NAV_VERIFY_VERSION"
