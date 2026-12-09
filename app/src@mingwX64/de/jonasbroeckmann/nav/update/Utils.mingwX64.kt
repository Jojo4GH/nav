package de.jonasbroeckmann.nav.update

internal actual fun GitHubRelease.findAssetForCurrentPlatform(): GitHubReleaseAsset? = assets
    .asSequence()
    .filterArchives()
    .firstOrNull { "windows" in it.name && "x86_64" in it.name }
