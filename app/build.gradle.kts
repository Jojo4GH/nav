import com.codingfeline.buildkonfig.compiler.FieldSpec.Type.*
import com.netflix.gradle.plugins.deb.Deb
import dev.detekt.gradle.Detekt
import org.gradle.crypto.checksum.Checksum
import org.jetbrains.kotlin.gradle.plugin.mpp.DisableCacheInKotlinVersion
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeCacheApi
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinNativeLink
import org.jetbrains.kotlin.konan.target.*
import org.jetbrains.kotlin.konan.target.Architecture
import java.net.URI

plugins {
    kotlin("multiplatform")
    kotlin("plugin.serialization")
    id("com.codingfeline.buildkonfig")
    id("io.kotest")
    id("com.google.devtools.ksp")
    id("org.gradle.crypto.checksum")
    id("dev.detekt")
    id("com.netflix.nebula.ospackage")
}

group = "de.jonasbroeckmann.nav"
version = "1.5.2"

description = "The interactive and stylish replacement for ls & cd!"

val binaryName = "nav"

buildkonfig {
    packageName = "$group"
    defaultConfigs {
        buildConfigField(STRING, "VERSION", "$version", const = true)
        buildConfigField(STRING, "BINARY_NAME", binaryName, const = true)
    }
}

kotlin {
    compilerOptions {
        freeCompilerArgs.addAll(
            "-Xexplicit-context-arguments",
            "-Xcollection-literals",
            "-Xintrinsic-const-evaluation",
            "-Xallow-returns-result-of",
            "-Xcontext-sensitive-resolution",
            "-Xexpect-actual-classes",
            "-Xreturn-value-checker=check",
            "-Xconsistent-data-class-copy-visibility",
        )
    }

    jvm()

    linuxX64()
//    linuxArm64()
    mingwX64()
//    macosX64()

    targets.withType<KotlinNativeTarget> {
        binaries {
            executable {
                baseName = binaryName
                entryPoint = "$group.main"
            }
        }
        binaries.configureEach {
            if (target.konanTarget == KonanTarget.LINUX_X64) {
                @OptIn(KotlinNativeCacheApi::class)
                disableNativeCache(
                    version = DisableCacheInKotlinVersion.`2_4_10`,
                    reason = "Cache bug with mordant",
                    issueUrl = URI(
                        "https://youtrack.jetbrains.com/issue/KT-75928/ld.lld-error-duplicate-symbol-when-enabling-.konan-cache"
                    )
                )
            }
        }
    }

    sourceSets {
        val ktorVersion = "3.5.1"

        commonMain.dependencies {
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
            implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.8.0")

            val kotlinxIOVersion = "0.9.1"
            implementation("org.jetbrains.kotlinx:kotlinx-io-core:$kotlinxIOVersion")
            implementation("org.jetbrains.kotlinx:kotlinx-io-okio:$kotlinxIOVersion")

            val ktomlVersion = "0.7.1"
            implementation("com.akuleshov7:ktoml-core:$ktomlVersion")
            implementation("com.akuleshov7:ktoml-file:$ktomlVersion")

            implementation("com.charleskorn.kaml:kaml:0.104.0")

            implementation("com.github.ajalt.clikt:clikt:5.1.0")

            val mordantVersion = "3.0.2"
            implementation("com.github.ajalt.mordant:mordant:$mordantVersion")
            implementation("com.github.ajalt.mordant:mordant-coroutines:$mordantVersion")
            implementation("com.github.ajalt.mordant:mordant-markdown:$mordantVersion")

            implementation("com.kgit2:kommand:2.3.0")

            implementation("io.ktor:ktor-client-core:$ktorVersion")
            implementation("io.ktor:ktor-client-content-negotiation:$ktorVersion")
            implementation("io.ktor:ktor-serialization-kotlinx-json:$ktorVersion")

            implementation("me.alllex.parsus:parsus:0.6.1")

            api(projects.framework)
        }

        linuxMain.dependencies {
            implementation("io.ktor:ktor-client-curl:$ktorVersion")
        }

        mingwMain.dependencies {
            implementation("io.ktor:ktor-client-winhttp:$ktorVersion")
        }

        val kotestVersion = "6.2.3"

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation("io.kotest:kotest-framework-engine:$kotestVersion")
        }

        jvmTest.dependencies {
            implementation("io.kotest:kotest-runner-junit5:$kotestVersion")
        }
    }
}

kotest {
    enablePowerAssert = true
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

dependencies {
    detektPlugins("dev.detekt:detekt-rules-ktlint-wrapper:2.0.0-alpha.0")
}

tasks.withType<Detekt>().configureEach {
    jvmTarget.set("24")
    exclude("de/jonasbroeckmann/nav/BuildKonfig.kt")
    exclude("io/kotest/**")
}

tasks.register("detektAll") {
    group = "verification"
    description = "Run all detekt checks"
    dependsOn(tasks.withType<Detekt>().filter { !it.multiPlatformEnabled.get() })
}

abstract class VerifyVersion : DefaultTask() {
    @Option(option = "against", description = "The version to verify")
    @Optional
    @Input
    var verifyVersion: String? = null

    @Input
    lateinit var projectVersion: String

    @InputFile
    lateinit var pkgbuildFile: File

    @TaskAction
    fun verify() {
        if (verifyVersion != null) {
            require(projectVersion == verifyVersion) {
                "Project version '$projectVersion' does not match the provided version '$verifyVersion'"
            }
        }
        pkgbuildFile.useLines { lines ->
            val (pkgver) = lines
                .mapNotNull { line -> Regex("""^pkgver="(.*)"$""").matchEntire(line) }
                .singleOrNull()
                ?.destructured
                ?: error("Could not find exactly one version line in install/PKGBUILD")
            require(pkgver == projectVersion) {
                "PKGBUILD version '$pkgver' does not match the project version '$projectVersion'"
            }
        }
        println("Version '$projectVersion' verified successfully")
    }
}

tasks.register<VerifyVersion>("verifyVersion") {
    group = "verification"
    projectVersion = project.version.toString()
    pkgbuildFile = rootProject.file("install/PKGBUILD")
}

inline fun <reified T : AbstractArchiveTask> TaskContainer.registerPackage(
    linkTask: KotlinNativeLink,
    name: String,
    extension: String,
    deb: Boolean = false,
    crossinline block: T.() -> Unit = {}
) = buildList {
    val target = linkTask.binary.compilation.konanTarget

    this += register<T>("package$name") {
        group = "distribution"
        dependsOn(linkTask)
        from(linkTask.outputFile) {
            rename("$binaryName\\.kexe", binaryName)
            filePermissions { unix("rwxr-xr-x") }
        }
        destinationDirectory.set(layout.buildDirectory.dir("packages"))
        archiveFileName.set(
            listOfNotNull(
                binaryName,
                target.targetTriple,
                if (!linkTask.optimized) "debug" else null
            ).joinToString("-", postfix = extension)
        )
        block()
    }

    if (deb) {
        this += register<Deb>("package${name}Deb") {
            group = "distribution"
            dependsOn(linkTask)
            packageName = "nav"
            archStr = when (target.architecture) {
                Architecture.X64 -> "amd64"
                Architecture.X86 -> "i386"
                Architecture.ARM64 -> "arm64"
                Architecture.ARM32 -> "armhf"
            }
            maintainer = "Jojo4GH" // TODO email
            url = "https://github.com/Jojo4GH/nav"
            packageGroup = "utils"
            summary = project.description
            packageDescription = null // TODO long description
            from(linkTask.outputFile) {
                rename("$binaryName\\.kexe", binaryName)
                filePermissions { unix("rwxr-xr-x") }
                into("/usr/bin")
            }
            postInstall("/usr/bin/$binaryName --init-help")
            destinationDirectory.set(layout.buildDirectory.dir("packages"))
            archiveFileName.set("${packageName}_$archStr.deb")
        }
    }
}

val packageTasks = tasks.withType<KotlinNativeLink>().filter { it.optimized }.flatMap { linkTask ->
    val konanTarget = linkTask.binary.compilation.konanTarget
    val taskName = linkTask.name.removePrefix("link")

    when (konanTarget.family) {
        Family.MINGW -> tasks.registerPackage<Zip>(
            linkTask = linkTask,
            name = taskName,
            extension = ".zip"
        )
        else -> tasks.registerPackage<Tar>(
            linkTask = linkTask,
            name = taskName,
            extension = ".tar.gz",
            deb = konanTarget.family == Family.LINUX
        ) {
            compression = Compression.GZIP
        }
    }
}

val checksumTask = tasks.register<Checksum>("checksums") {
    group = "distribution"
    mustRunAfter(packageTasks)
    inputFiles.from(packageTasks)
    outputDirectory.set(layout.buildDirectory.dir("checksums"))
    checksumAlgorithm.set(Checksum.Algorithm.SHA256)
}

tasks.register("packageAll") {
    group = "distribution"
    dependsOn(packageTasks)
    dependsOn(checksumTask)
}

val KonanTarget.targetTriple: String get() = listOfNotNull(
    when (architecture) {
        Architecture.X64 -> "x86_64"
        Architecture.X86 -> "i686"
        Architecture.ARM64 -> "aarch64"
        Architecture.ARM32 -> "armv7k"
    },
    when (family) {
        Family.OSX -> "apple"
        Family.IOS -> "apple"
        Family.TVOS -> "apple"
        Family.WATCHOS -> "apple"
        Family.LINUX -> "unknown"
        Family.MINGW -> "pc"
        Family.ANDROID -> "unknown"
    },
    when (family) {
        Family.OSX -> "macos"
        Family.IOS -> "ios"
        Family.TVOS -> "tvos"
        Family.WATCHOS -> "watchos"
        Family.LINUX -> "linux-gnu"
        Family.MINGW -> "windows-gnu"
        Family.ANDROID -> when (this) {
            KonanTarget.ANDROID_ARM32 -> "linux-androideabi"
            else -> "linux-android"
        }
    },
    when (this) {
        KonanTarget.IOS_SIMULATOR_ARM64 -> "simulator"
        KonanTarget.IOS_X64 -> "simulator"
        KonanTarget.TVOS_SIMULATOR_ARM64 -> "simulator"
        KonanTarget.TVOS_X64 -> "simulator"
        KonanTarget.WATCHOS_SIMULATOR_ARM64 -> "simulator"
        KonanTarget.WATCHOS_X64 -> "simulator"
        else -> null
    }
).joinToString("-")
