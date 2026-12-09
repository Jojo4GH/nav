import org.jetbrains.amper.plugins.Classpath
import org.jetbrains.amper.plugins.Input
import org.jetbrains.amper.plugins.ModuleSources
import org.jetbrains.amper.plugins.Output
import org.jetbrains.amper.plugins.TaskAction
import java.nio.file.Path
import kotlin.io.path.extension
import kotlin.io.path.isRegularFile
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.walk

@TaskAction
fun runDetekt(
    @Input sources: ModuleSources,
    @Input moduleClasspath: Classpath,
    @Input detektClasspath: Classpath,
    @Output outputReports: Map<String, Path>,
    @Input settings: Settings
) {
    val sourceDirectoryNamePattern = Regex("(src|test)(@.+)?")
    val inputFiles = sources.sourceDirectories
        .flatMap { sourceDirectory ->
            buildList {
                add(sourceDirectory)
                sourceDirectory.parent?.let { dir ->
                    addAll(dir.listDirectoryEntries().filter { it.name matches sourceDirectoryNamePattern })
                }
            }
        }
        .distinct()
        .flatMap { sourceDirectory ->
            sourceDirectory.walk().filter {
                it.isRegularFile() && it.extension in setOf("kt", "kts")
            }
        }
        .distinct()

    val result = DetektCommand(
        input = inputFiles,
        includes = settings.includes,
        excludes = settings.excludes,
        configFile = settings.configFile,
        buildUponDefaultConfig = settings.buildUponDefaultConfig,
        plugins = settings.rulesetClasspath.resolvedFiles,
        reports = outputReports.map { (key, path) ->
            DetektCommand.Report(reportId = key, outputPath = path)
        },
        classpath = if (settings.useTypeResolution) moduleClasspath.resolvedFiles else emptyList()
    ).run(detektClasspath.resolvedFiles)

    when (result) {
        DetektCommand.Result.Success -> return
        DetektCommand.Result.UnexpectedError -> check(false) {
            "detekt reported that an unexpected error occurred"
        }
        DetektCommand.Result.IssuesFound -> check(false) {
            "detekt found an issue"
        }
        DetektCommand.Result.InvalidDetektConfig -> check(false) {
            "Invalid detekt configuration file detected"
        }
        is DetektCommand.Result.Unknown -> check(false) {
            "detekt produced an unexpected exit code: ${result.exitCode}"
        }
    }
}
