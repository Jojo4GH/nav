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
     */
    val useTypeResolution: Boolean get() = false

    /**
     * Additional rule set jars.
     */
    val rulesetClasspath: Classpath

    /**
     * Globs of files to include from analysis.
     */
    val includes: List<String> get() = emptyList()

    /**
     * Globs of files to exclude from analysis.
     */
    val excludes: List<String> get() = emptyList()

    val includeGenerated: Boolean get() = false
}
