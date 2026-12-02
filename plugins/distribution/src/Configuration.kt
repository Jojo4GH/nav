import org.jetbrains.amper.plugins.Configurable

@Configurable
interface Settings {
    val binaryName: String
    val packages: List<Package>
}
