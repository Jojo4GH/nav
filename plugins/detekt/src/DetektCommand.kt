import java.io.File
import java.nio.file.Path
import kotlin.io.path.pathString

/**
 * Usage: detekt [<options>] [<freecompilerargs>]...
 *
 * Options:
 *   -i, --input=<path>               Input paths to analyze. Multiple paths are separated by ':' on *nix or ';' on Windows. If not specified the current working directory is used.
 *   --analysis-mode=(full|light)     Analysis mode used by detekt. 'full' analysis mode is comprehensive but requires the correct compiler options to be provided. 'light' analysis cannot utilise compiler information and some rules cannot be run in this mode.
 *   -in, --includes=<text>           Globbing patterns describing paths to include in the analysis. Useful in combination with 'excludes' patterns.
 *   -ex, --excludes=<text>           Globbing patterns describing paths to exclude from the analysis.
 *   -c, --config=<path>              Path to the config file (path/to/config.yml). Multiple configuration files can be specified with ':' on *nix or ';' on Windows as separator.
 *   -cr, --config-resource=<value>   Path to the config resource on detekt's classpath (path/to/config.yml).
 *   -gc, --generate-config=<path>    Export default config to the provided path.
 *   -p, --plugins=<path>             Extra paths to plugin jars separated by ':' on *nix or ';' on Windows.
 *   --parallel                       Enables parallel compilation and analysis of source files. Do some benchmarks first before enabling this flag. Heuristics show performance benefits starting from 2000 lines of Kotlin code.
 *   -b, --baseline=<path>            If a baseline xml file is passed in, only new findings not in the baseline are printed in the console.
 *   -cb, --create-baseline           Treats current analysis findings as a smell baseline for future detekt runs.
 *   -r, --report=<value>             Generates a report for given 'report-id' and stores it on given 'path'. Entry should consist of: [report-id:path]. Available 'report-id' values: 'checkstyle', 'html', 'md', 'sarif'. These can also be used in combination with each other e.g. '-r html:reports/detekt.html -r checkstyle:reports/detekt.xml'
 *   --fail-on-severity=<value>       Specifies the minimum severity that causes the build to fail. When the value is set to 'Never' detekt will not fail regardless of the number of issues and their severities.
 *   -bp, --base-path=<path>          Specifies a directory as the base path. Currently it impacts all file paths in the formatted reports. File paths in console output are not affected and remain as absolute paths.
 *   -dd, --disable-default-rulesets  Disables default rule sets.
 *   --build-upon-default-config      Preconfigures detekt with a bunch of rules and some opinionated defaults for you. Allows additional provided configurations to override the defaults.
 *   --all-rules                      Activates all available (even unstable) rules.
 *   -ac, --auto-correct              Allow rules to auto correct code if they support it. The default rule sets do NOT support auto correcting and won't change any line in the users code base. However custom rules can be written to support auto correcting. The additional 'ktlint' rule set, added with '--plugins', does support it and needs this flag.
 *   --debug                          Prints extra information about configurations and extensions.
 *   -cp, --classpath=<path>          Paths where to find user class files and depending jar files. Used for type resolution.
 *   --api-version=<value>            Kotlin API version used by the code under analysis. Some rules use this information to provide more specific rule violation messages.
 *   --language-version=<value>       Compatibility mode for Kotlin language version X.Y, reports errors for all language features that came out later
 *   --jvm-target=<value>             Target version of the generated JVM bytecode that was generated during compilation and is now being used for type resolution
 *   --jdk-home=<path>                Use a custom JDK home directory to include into the classpath
 *   --version                        Prints the detekt CLI version.
 *   -h, --help                       Show this message and exit
 *
 * Arguments:
 *   <freecompilerargs>  Options to pass to the Kotlin compiler.
 */
@Suppress("unused")
data class DetektCommand(
    /** Input source directories/files */
    val input: List<Path> = emptyList(),
    /** Analysis mode: "full" or "light" */
    val analysisMode: AnalysisMode? = null,
    /** Include globbing patterns */
    val includes: List<String> = emptyList(),
    /** Exclude globbing patterns */
    val excludes: List<String> = emptyList(),
    /** Path to the config file */
    val configFile: Path? = null,
    /** Path to the config resource on detekt's classpath */
    val configResource: String? = null,
    /** Export default config to the provided path */
    val generateConfig: Path? = null,
    /** Paths to plugin jars */
    val plugins: List<Path> = emptyList(),
    /** Whether to build upon default detekt config */
    val buildUponDefaultConfig: Boolean = false,
    /** Enables parallel compilation and analysis */
    val parallel: Boolean = false,
    /** Path to baseline XML file */
    val baseline: Path? = null,
    /** Whether to create a baseline file */
    val createBaseline: Boolean = false,
    /** Report configurations */
    val reports: List<Report> = emptyList(),
    /** Minimum severity to fail the build */
    val failOnSeverity: String? = null,
    /** Base path for reports */
    val basePath: Path? = null,
    /** Whether to disable default rule sets */
    val disableDefaultRuleSets: Boolean = false,
    /** Whether to activate all rules including unstable ones */
    val allRules: Boolean = false,
    /** Whether to allow auto-correct */
    val autoCorrect: Boolean = false,
    /** Whether to enable debug mode */
    val debug: Boolean = false,
    /** Classpath for type resolution */
    val classpath: List<Path> = emptyList(),
    /** Kotlin API version */
    val apiVersion: String? = null,
    /** Kotlin language version */
    val languageVersion: String? = null,
    /** JVM target version */
    val jvmTarget: String? = null,
    /** Custom JDK home directory */
    val jdkHome: Path? = null,
    /** Whether to print version */
    val version: Boolean = false,
    /** Whether to show help */
    val help: Boolean = false,
    /** Additional options to pass to the Kotlin compiler */
    val freeCompilerArgs: List<String> = emptyList(),
) {
    enum class AnalysisMode(val value: String) {
        Full("full"),
        Light("light")
    }

    data class Report(
        val reportId: String,
        val outputPath: Path,
    ) {
        override fun toString() = "$reportId:$outputPath"
    }

    private fun MutableList<String>.addArg(name: String, value: String?) {
        if (value != null) {
            add(name)
            add(value)
        }
    }

    private fun MutableList<String>.addArg(name: String, value: Boolean) {
        if (value) add(name)
    }

    private fun MutableList<String>.addArg(name: String, paths: List<Path>) {
        if (paths.isNotEmpty()) addArg(name, paths.joinToString(File.pathSeparator))
    }

    /** Build the command line arguments for Detekt */
    fun toArgs() = buildList {
        addArg("--input", input)
        addArg("--analysis-mode", analysisMode?.value)
        addArg("--includes", includes.takeUnless { it.isEmpty() }?.joinToString(";"))
        addArg("--excludes", excludes.takeUnless { it.isEmpty() }?.joinToString(";"))
        addArg("--config", configFile?.pathString)
        addArg("--config-resource", configResource)
        addArg("--generate-config", generateConfig?.pathString)
        addArg("--plugins", plugins)
        addArg("--build-upon-default-config", buildUponDefaultConfig)
        addArg("--parallel", parallel)
        addArg("--baseline", baseline?.pathString)
        addArg("--create-baseline", createBaseline)
        reports.forEach { addArg("--report", "$it") }
        addArg("--fail-on-severity", failOnSeverity)
        addArg("--base-path", basePath?.pathString)
        addArg("--disable-default-rulesets", disableDefaultRuleSets)
        addArg("--all-rules", allRules)
        addArg("--auto-correct", autoCorrect)
        addArg("--debug", debug)
        addArg("--classpath", classpath)
        addArg("--api-version", apiVersion)
        addArg("--language-version", languageVersion)
        addArg("--jvm-target", jvmTarget)
        addArg("--jdk-home", jdkHome?.pathString)
        addArg("--version", version)
        addArg("--help", help)
        addAll(freeCompilerArgs)
    }

    sealed class Result(open val exitCode: Int) {
        /** detekt ran normally and no issues were found */
        data object Success : Result(0)

        /** An unexpected error occurred */
        data object UnexpectedError : Result(1)

        /** At least one issue was found */
        data object IssuesFound : Result(2)

        /** Invalid detekt configuration file detected */
        data object InvalidDetektConfig : Result(3)

        data class Unknown(override val exitCode: Int) : Result(exitCode)

        companion object {
            fun of(exitCode: Int) = when (exitCode) {
                Success.exitCode -> Success
                UnexpectedError.exitCode -> UnexpectedError
                IssuesFound.exitCode -> IssuesFound
                InvalidDetektConfig.exitCode -> InvalidDetektConfig
                else -> Unknown(exitCode)
            }
        }
    }

    fun run(classpath: List<Path>): Result {
        val commandLine = buildList {
            add(ProcessHandle.current().info().command().orElse("java"))
            add("-cp")
            add(classpath.joinToString(File.pathSeparator))
            add(DETEKT_MAIN_CLASS)
            addAll(toArgs()) // .also { println("#### Running with args:"); it.forEach { println(it) } }
        }
        val exitCode = ProcessBuilder(commandLine).inheritIO().start().waitFor()
        return Result.of(exitCode)
    }

    companion object {
        private const val DETEKT_MAIN_CLASS = "dev.detekt.cli.Main"
    }
}
