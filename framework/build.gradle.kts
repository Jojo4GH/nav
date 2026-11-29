import dev.detekt.gradle.Detekt

plugins {
    kotlin("multiplatform")
    id("dev.detekt")
}

group = "de.jonasbroeckmann.nav"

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
    linuxArm64()
    mingwX64()
//    macosX64()

    sourceSets {
        commonMain.dependencies {
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
            implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.8.0")

            val kotlinxIOVersion = "0.9.1"
            implementation("org.jetbrains.kotlinx:kotlinx-io-core:$kotlinxIOVersion")
            implementation("org.jetbrains.kotlinx:kotlinx-io-okio:$kotlinxIOVersion")

            implementation("com.github.ajalt.clikt:clikt:5.0.3")

            val mordantVersion = "3.0.2"
            implementation("com.github.ajalt.mordant:mordant:$mordantVersion")
            implementation("com.github.ajalt.mordant:mordant-coroutines:$mordantVersion")

            implementation("com.kgit2:kommand:2.3.0")
        }
    }
}

dependencies {
    detektPlugins("dev.detekt:detekt-rules-ktlint-wrapper:2.0.0-alpha.0")
}

tasks.withType<Detekt>().configureEach {
    jvmTarget.set("24")
    exclude("io/kotest/**")
}

tasks.register("detektAll") {
    group = "verification"
    description = "Run all detekt checks"
    dependsOn(tasks.withType<Detekt>().filter { !it.multiPlatformEnabled.get() })
}
