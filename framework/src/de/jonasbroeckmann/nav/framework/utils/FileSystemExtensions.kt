package de.jonasbroeckmann.nav.framework.utils

import kotlinx.io.buffered
import kotlinx.io.files.FileSystem
import kotlinx.io.files.Path

/**
 * @see FileSystem.metadataOrNull
 * @see kotlinx.io.files.FileMetadata.isDirectory
 */
fun FileSystem.isDirectory(path: Path) = metadataOrNull(path)?.isDirectory == true

/**
 * @see FileSystem.metadataOrNull
 * @see kotlinx.io.files.FileMetadata.isRegularFile
 */
fun FileSystem.isRegularFile(path: Path) = metadataOrNull(path)?.isRegularFile == true

/**
 * @see FileSystem.metadataOrNull
 * @see kotlinx.io.files.FileMetadata.size
 */
fun FileSystem.size(path: Path) = metadataOrNull(path)?.size ?: -1L

/**
 * Deletes [path] and, if it is a directory, all of its contents recursively.
 *
 * @param path the file or directory to delete
 * @param mustExist whether each deleted path must exist
 */
fun FileSystem.deleteRecursively(path: Path, mustExist: Boolean = true) {
    when {
        isDirectory(path) -> {
            list(path).forEach { deleteRecursively(it, mustExist = mustExist) }
            delete(path, mustExist = mustExist)
        }
        else -> delete(path, mustExist = mustExist)
    }
}

/**
 * Copies [from] to [to], recursively copying directory contents and creating
 * destination directories as needed.
 *
 * @param from the file or directory to copy
 * @param to the destination file or directory
 */
fun FileSystem.copyRecursively(from: Path, to: Path) {
    if (isDirectory(from)) {
        createDirectories(to)
        list(from).forEach { copyRecursively(it, Path(to, it.name)) }
    } else {
        source(from).buffered().use { source ->
            sink(to).buffered().use { sink ->
                source.transferTo(sink)
            }
        }
    }
}
