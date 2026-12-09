import org.jetbrains.amper.plugins.Output
import org.jetbrains.amper.plugins.TaskAction
import java.nio.file.Path
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.createDirectories
import kotlin.io.path.deleteRecursively
import kotlin.io.path.div
import kotlin.io.path.writeText

@OptIn(ExperimentalPathApi::class)
@TaskAction
fun generateBuildConfig(
    settings: Settings,
    @Output outputDir: Path,
) {
    val source = buildString {
        appendLine("package ${settings.packageName}")
        appendLine()
        appendLine("${settings.visibility.toCode()} data object ${settings.name} {")
        settings.fields.forEach { field ->
            appendLine("    const val ${field.name}: ${field.type.toCode()} = ${field.value.toKotlinLiteral(field.type)}")
        }
        appendLine("}")
    }
    
    val packageDir = settings.packageName.split('.').fold(outputDir) { dir, segment ->
        if (segment.isNotEmpty()) dir / segment else dir
    }
    outputDir.deleteRecursively()
    packageDir.createDirectories()
    (packageDir / "${settings.name}.kt").writeText(source)
}

private fun Settings.Visibility.toCode() = when (this) {
    Settings.Visibility.Public -> "public"
    Settings.Visibility.Internal -> "internal"
}

private fun Settings.Field.Type.toCode() = when (this) {
    Settings.Field.Type.String -> "String"
    Settings.Field.Type.Int -> "Int"
    Settings.Field.Type.Long -> "Long"
    Settings.Field.Type.Float -> "Float"
    Settings.Field.Type.Double -> "Double"
    Settings.Field.Type.Boolean -> "Boolean"
}

private fun String.toKotlinLiteral(type: Settings.Field.Type) = when (type) {
    Settings.Field.Type.String -> this
        .replace("\\", "\\\\")
        .replace("\t", "\\t")
        .replace("\b", "\\b")
        .replace("\n", "\\n")
        .replace("\r", "\\r")
        .replace("\"", "\\\"")
        .replace("$", "\\$")
        .let { "\"$it\"" }
    Settings.Field.Type.Int -> "${toInt()}"
    Settings.Field.Type.Long -> "${toLong()}L"
    Settings.Field.Type.Float -> "${toFloat()}f"
    Settings.Field.Type.Double -> "${toDouble()}"
    Settings.Field.Type.Boolean -> "${toBooleanStrict()}"
}

@Suppress("ConstPropertyName")
internal data object ExampleBuildConfig {
    const val String: String = "a string"
    const val Int: Int = 1
    const val Long: Long = 1L
    const val Float: Float = 1.0f
    const val Double: Double = 1.0
    const val Boolean: Boolean = true
}
