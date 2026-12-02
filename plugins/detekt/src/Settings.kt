import org.jetbrains.amper.plugins.Classpath
import org.jetbrains.amper.plugins.Configurable
import java.nio.file.Path

@Configurable
interface Settings {
    /**
     * Optional path to a detekt.yml configuration file.
     */
    val configFile: Path?

    /**
     * When using a custom [config file][configFile], the default values are ignored unless you also set this flag.
     */
    val buildUponDefaultConfig: Boolean get() = false

    /**
     * Run detekt with type resolution (passes the module's compile classpath via `--classpath`).
     * Defaults to `false` to match the Gradle detekt plugin's plain `detekt` tasks.
     */
    val useTypeResolution: Boolean get() = false

    /**
     * Additional rule set jars, loaded via `--plugins` (Gradle: `detektPlugins(...)`).
     */
    val rulesetClasspath: Classpath

    /**
     * Globs of files to exclude from analysis (Gradle: `exclude(...)` on the detekt task).
     */
    val excludes: List<String> get() = emptyList()
}
