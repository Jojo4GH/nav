import org.jetbrains.amper.plugins.Input
import org.jetbrains.amper.plugins.Output
import org.jetbrains.amper.plugins.TaskAction
import java.io.File
import java.nio.file.FileSystems
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createParentDirectories
import kotlin.io.path.pathString

@TaskAction
fun runDetect(
    @Input commonParameters: CommonRunDetectSettings,
    @Input(inferTaskDependency = false) moduleRootDir: Path,
    @Output outputXmlReport: Path,
) {
    val settings = commonParameters.settings
    val inputFiles = sourceFiles(moduleRootDir, settings.excludes)
    if (inputFiles.isEmpty()) return

    outputXmlReport.createParentDirectories()

    val args = mutableListOf(DETEKT_MAIN_CLASS, "--input", inputFiles.joinToString(File.pathSeparator) { it.pathString })

    if (settings.useTypeResolution) {
        val classpath = commonParameters.moduleClasspath.resolvedFiles
        if (classpath.isNotEmpty()) {
            args += listOf("--classpath", classpath.joinToString(File.pathSeparator))
        }
    }

    settings.configFile?.let { args += listOf("--config", it.pathString) }
    if (settings.buildUponDefaultConfig) args += "--build-upon-default-config"

    val rulesetClasspath = settings.rulesetClasspath.resolvedFiles
    if (rulesetClasspath.isNotEmpty()) {
        args += listOf("--plugins", rulesetClasspath.joinToString(File.pathSeparator))
    }

    args += listOf("--report", "xml:$outputXmlReport")

    val detektClasspath = commonParameters.detektClasspath.resolvedFiles.joinToString(File.pathSeparator)
    val commandLine = buildList {
        add(ProcessHandle.current().info().command().orElse("java"))
        add("-cp")
        add(detektClasspath)
        addAll(args)
    }

    val exitCode = ProcessBuilder(commandLine).inheritIO().start().waitFor()
    check(exitCode == 0) {
        "Detekt terminated with code = $exitCode. See the log above for details."
    }
}

private fun sourceFiles(moduleRootDir: Path, excludes: List<String>): List<Path> {
    if (!Files.isDirectory(moduleRootDir)) return emptyList()

    val sourceDirectories: List<Path> = Files.list(moduleRootDir).use { entries ->
        entries
            .filter { Files.isDirectory(it) }
            .filter {
                val name = it.fileName.toString()
                name == "src" || name.startsWith("src@") || name == "test" || name.startsWith("test@")
            }
            .toList()
    }

    val sourceFiles = mutableListOf<Path>()
    for (directory in sourceDirectories) {
        Files.walk(directory).use { entries ->
            val iterator = entries.iterator()
            while (iterator.hasNext()) {
                val file = iterator.next()
                val name = file.fileName.toString()
                if (
                    Files.isRegularFile(file) &&
                    (name.endsWith(".kt") || name.endsWith(".kts")) &&
                    !isExcluded(moduleRootDir, file, excludes)
                ) {
                    sourceFiles.add(file)
                }
            }
        }
    }
    return sourceFiles.sorted()
}

private fun isExcluded(moduleRootDir: Path, file: Path, excludes: List<String>): Boolean {
    val relativePath = moduleRootDir.relativize(file)
    val relativeName = relativePath.toString().replace('\\', '/')
    return excludes.any { pattern ->
        val normalizedPattern = pattern.replace('\\', '/')
        val matcherPattern = normalizedPattern.replace('/', File.separatorChar)
        FileSystems.getDefault().getPathMatcher("glob:$matcherPattern").matches(relativePath) ||
            relativeName == normalizedPattern ||
            relativeName.endsWith("/$normalizedPattern") ||
            relativeName.endsWith("/${normalizedPattern.removePrefix("**/")}")
    }
}

private const val DETEKT_MAIN_CLASS = "dev.detekt.cli.Main"
