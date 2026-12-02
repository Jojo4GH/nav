import org.jetbrains.amper.plugins.Classpath
import org.jetbrains.amper.plugins.Configurable

@Configurable
interface CommonRunDetectSettings {
    val settings: Settings
    val moduleClasspath: Classpath
    val detektClasspath: Classpath
}
