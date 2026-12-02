import org.apache.commons.compress.archivers.ar.ArArchiveEntry
import org.apache.commons.compress.archivers.ar.ArArchiveOutputStream
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream
import org.apache.commons.compress.archivers.zip.ZipArchiveEntry
import org.apache.commons.compress.archivers.zip.ZipArchiveOutputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorOutputStream
import org.jetbrains.amper.plugins.Input
import org.jetbrains.amper.plugins.Output
import org.jetbrains.amper.plugins.TaskAction
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.nio.file.Path
import java.security.MessageDigest
import kotlin.io.path.createDirectories
import kotlin.io.path.fileSize
import kotlin.io.path.inputStream
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.outputStream
import kotlin.io.path.readBytes
import kotlin.io.path.writeText

@TaskAction
fun packageAll(
    @Input(inferTaskDependency = false) buildDirectory: Path,
    @Output packagesDirectory: Path,
    @Output checksumsDirectory: Path,
    version: String?,
    description: String?,
    settings: Settings,
) {
    requireNotNull(version)
    requireNotNull(description)
    var error = false

    packagesDirectory.createDirectories()
    settings.packages.forEach { pkg ->
        try {
            packageNativeExecutable(
                buildDirectory = buildDirectory,
                binaryName = settings.binaryName,
                version = version,
                description = description,
                pkg = pkg,
                packagesDirectory = packagesDirectory
            )
        } catch (e: Exception) {
            error = true
            System.err.println("✗ ${e.message}")
        }
    }

    println("Creating checksums ...")
    checksumsDirectory.createDirectories()
    for (packageFile in packagesDirectory.listDirectoryEntries()) {
        val checksumFile = checksumsDirectory.resolve("${packageFile.name}.sha256")
        checksumFile.writeText(packageFile.sha256())
        println("✓ Created checksum $checksumFile")
    }

    check(!error) { "✗ Packaging failed" }
}

private fun packageNativeExecutable(
    buildDirectory: Path,
    binaryName: String,
    version: String,
    description: String,
    pkg: Package,
    packagesDirectory: Path
) {
    println("Packaging native executable for ${pkg.platform} (${pkg.variant}) ...")

    val executable = nativeExecutablePath(
        buildDirectory = buildDirectory,
        platform = pkg.platform,
        variant = pkg.variant
    )
    val executableNameInArchive = listOfNotNull(binaryName, pkg.executableExtension).joinToString(".")
    val archiveName = listOfNotNull(
        binaryName,
        nativeTriple(pkg.platform),
        pkg.variant.takeIf { it != "release" }
    ).joinToString("-", postfix = ".${pkg.archiveType.extension}")
    val archive = packagesDirectory.resolve(archiveName)
    when (pkg.archiveType) {
        ArchiveType.TarGz -> archive.outputStream().writeTarGz {
            setLongFileMode(TarArchiveOutputStream.LONGFILE_POSIX)
            entryFromFile(executableNameInArchive, executable) {
                mode = EXECUTABLE_MODE
            }
        }
        ArchiveType.Zip -> archive.outputStream().writeZip {
            entryFromFile(executableNameInArchive, executable) {
                unixMode = EXECUTABLE_MODE
            }
        }
    }
    println("✓ Created package $archive")

    if (pkg.deb) {
        println("Creating deb package for ${pkg.platform} (${pkg.variant}) ...")

        val architecture = when {
            pkg.platform.endsWith("X64") -> "amd64"
            pkg.platform.endsWith("X86") -> "i386"
            pkg.platform.endsWith("Arm64") -> "arm64"
            pkg.platform.endsWith("Arm32") -> "armhf"
            else -> throw IllegalArgumentException("Unknown architecture of platform '${pkg.platform}'")
        }
        val debFile = packagesDirectory.resolve("${binaryName}_$architecture.deb")
        debFile.outputStream().writeDeb(
            executable = executable to "/usr/bin/$binaryName",
            postInstall = """
                #!/bin/sh
                /usr/bin/nav --init-help
            """.trimIndent(),
            packageName = "nav",
            version = version,
            packageGroup = "utils",
            architecture = architecture,
            maintainer = "Jojo4GH",
            homepage = "https://github.com/Jojo4GH/nav",
            shortDescription = description.lineSequence().first()
        )
        println("✓ Created package $debFile")
    }
}

private fun nativeExecutablePath(
    buildDirectory: Path,
    platform: String,
    variant: String
): Path {
    val linkTaskDir = buildDirectory
        .resolve("tasks")
        .listDirectoryEntries(buildString {
            append("_app*")
            append("_link")
            append(platform.replaceFirstChar { it.uppercase() })
            append(variant.replaceFirstChar { it.uppercase() })
        })
        .single(
            onNone = { throw IllegalArgumentException("Please first build $platform ($variant)") },
            onMultiple = { throw IllegalArgumentException("Multiple link task directories found for $platform ($variant): $it") }
        )
    val executable = linkTaskDir
        .listDirectoryEntries(glob = "*.*")
        .single(
            onNone = { throw IllegalArgumentException("No executable found in $linkTaskDir") },
            onMultiple = { throw IllegalArgumentException("Multiple executables found in $linkTaskDir: $it") }
        )
    return executable
}

private inline fun <T> List<T>.single(
    onNone: () -> T,
    onMultiple: (List<T>) -> T
) = when (size) {
    0 -> onNone()
    1 -> single()
    else -> onMultiple(this)
}

private fun nativeTriple(platform: String) = listOfNotNull(
    when {
        platform.endsWith("X64") -> "x86_64"
        platform.endsWith("X86") -> "i686"
        platform.endsWith("Arm64") -> "aarch64"
        platform.endsWith("Arm32") -> "armv7k"
        else -> throw IllegalArgumentException("Unknown architecture of platform '$platform'")
    },
    when {
        platform.startsWith("macos") -> "apple"
        platform.startsWith("ios") -> "apple"
        platform.startsWith("tvos") -> "apple"
        platform.startsWith("watchos") -> "apple"
        platform.startsWith("linux") -> "unknown"
        platform.startsWith("mingw") -> "pc"
        platform.startsWith("androidNative") -> "unknown"
        else -> throw IllegalArgumentException("Unknown vendor of platform '$platform'")
    },
    when {
        platform.startsWith("macos") -> "macos"
        platform.startsWith("ios") -> "ios"
        platform.startsWith("tvos") -> "tvos"
        platform.startsWith("watchos") -> "watchos"
        platform.startsWith("linux") -> "linux-gnu"
        platform.startsWith("mingw") -> "windows-gnu"
        platform.startsWith("androidNative") -> when {
            platform == "androidNativeArm32" -> "linux-androideabi"
            else -> "linux-android"
        }
        else -> throw IllegalArgumentException("Unknown operating system of platform '$platform'")
    },
    when (platform) {
        "iosSimulatorArm64" -> "simulator"
        "iosX64" -> "simulator"
        "tvosSimulatorArm64" -> "simulator"
        "tvosX64" -> "simulator"
        "watchosSimulatorArm64" -> "simulator"
        "watchosX64" -> "simulator"
        else -> null
    }
).joinToString("-")

private inline fun OutputStream.writeZip(block: ZipArchiveOutputStream.() -> Unit) {
    ZipArchiveOutputStream(this).use { it.block() }
}

private inline fun ZipArchiveOutputStream.entryFromFile(name: String, file: Path, options: ZipArchiveEntry.() -> Unit = {}) {
    val entry = ZipArchiveEntry(name).apply {
        options()
    }
    putArchiveEntry(entry)
    file.inputStream().use { it.copyTo(this) }
    closeArchiveEntry()
}

private inline fun OutputStream.writeTarGz(block: TarArchiveOutputStream.() -> Unit) {
    TarArchiveOutputStream(GzipCompressorOutputStream(this)).use { tar ->
        tar.setLongFileMode(TarArchiveOutputStream.LONGFILE_POSIX)
        tar.block()
    }
}

private inline fun TarArchiveOutputStream.entryFromFile(name: String, file: Path, options: TarArchiveEntry.() -> Unit = {}) {
    val entry = TarArchiveEntry(name).apply {
        size = file.fileSize()
        options()
    }
    putArchiveEntry(entry)
    file.inputStream().use { it.copyTo(this) }
    closeArchiveEntry()
}

private fun TarArchiveOutputStream.entryFromBytes(name: String, bytes: ByteArray, options: TarArchiveEntry.() -> Unit = {}) {
    val entry = TarArchiveEntry(name).apply {
        size = bytes.size.toLong()
        options()
    }
    putArchiveEntry(entry)
    write(bytes)
    closeArchiveEntry()
}

private inline fun OutputStream.writeAr(block: ArArchiveOutputStream.() -> Unit) {
    ArArchiveOutputStream(this).use { it.block() }
}

private fun ArArchiveOutputStream.entryFromBytes(name: String, bytes: ByteArray) {
    putArchiveEntry(ArArchiveEntry(name, bytes.size.toLong()))
    write(bytes)
    closeArchiveEntry()
}

private inline fun buildByteArray(block: ByteArrayOutputStream.() -> Unit): ByteArray {
    return ByteArrayOutputStream().apply(block).toByteArray()
}

private fun String.ensureTrailingNewline() = if (endsWith('\n')) this else this + '\n'

private fun OutputStream.writeDeb(
    executable: Pair<Path, String>,
    postInstall: String? = null,
    packageName: String,
    version: String,
    packageGroup: String,
    priority: String = "optional",
    architecture: String,
    maintainer: String,
    homepage: String,
    shortDescription: String,
) {
    val controlArchive = buildByteArray {
        writeTarGz {
            val control = """
                Package: $packageName
                Version: $version
                Section: $packageGroup
                Priority: $priority
                Architecture: $architecture
                Maintainer: $maintainer
                Homepage: $homepage
                Description: $shortDescription
            """.trimIndent().ensureTrailingNewline().toByteArray()
            entryFromBytes("control", control) { mode = DATA_MODE }
            if (postInstall != null) entryFromBytes(
                "postinst",
                postInstall.ensureTrailingNewline().toByteArray()
            ) { mode = EXECUTABLE_MODE }
        }
    }
    val dataArchive = buildByteArray {
        writeTarGz {
            entryFromFile(executable.second.trim('/'), executable.first) { mode = EXECUTABLE_MODE }
        }
    }
    writeAr {
        entryFromBytes("debian-binary", "2.0\n".toByteArray())
        entryFromBytes("control.tar.gz", controlArchive)
        entryFromBytes("data.tar.gz", dataArchive)
    }
}

private fun Path.sha256() = MessageDigest.getInstance("SHA-256").digest(readBytes()).toHexString()

private const val EXECUTABLE_MODE = 0b111_101_101
private const val DATA_MODE = 0b110_100_100
