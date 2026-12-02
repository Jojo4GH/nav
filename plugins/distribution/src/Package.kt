import org.jetbrains.amper.plugins.Configurable

@Configurable
interface Package {
    val platform: String
    val variant: String get() = "release"
    val executableExtension: String?
    val archiveType: ArchiveType get() = ArchiveType.TarGz
    val deb: Boolean get() = false
}
