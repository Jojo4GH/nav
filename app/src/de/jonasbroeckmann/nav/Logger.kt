package de.jonasbroeckmann.nav

import de.jonasbroeckmann.nav.utils.exitProcess

interface Logger {
    val debugMode: Boolean

    fun println(message: Any?)

    fun info(message: Any?)

    fun success(message: Any?)

    fun warning(message: Any?)

    fun danger(message: Any?)
}

fun Logger.println() = println("")

fun Logger.dangerThrowable(e: Throwable, message: Any?, includeStackTrace: Boolean = debugMode) {
    danger(message)
    if (includeStackTrace) danger(e.stackTraceToString())
}

inline fun Logger.printlnOnDebug(lazyMessage: () -> Any?) {
    if (debugMode) println(lazyMessage())
}

inline fun Logger.infoOnDebug(lazyMessage: () -> Any?) {
    if (debugMode) info(lazyMessage())
}

inline fun Logger.warningOnDebug(lazyMessage: () -> Any?) {
    if (debugMode) info(lazyMessage())
}

inline fun Logger.dangerOnDebug(lazyMessage: () -> Any?) {
    if (debugMode) danger(lazyMessage())
}

context(logger: Logger)
inline fun <R> catchAllFatal(
    cleanupOnError: (Throwable) -> Unit = { },
    block: () -> R
): R = try {
    block()
} catch (e: Throwable) {
    cleanupOnError(e)
    logger.dangerThrowable(e, "An unexpected error occurred: ${e.message}", includeStackTrace = true)
    logger.info("Please report this issue at: ${Constants.IssuesUrl}")
    exitProcess(1)
}

context(logger: Logger)
inline fun catchAllDebug(
    block: () -> Unit
) = try {
    block()
} catch (e: Throwable) {
    if (logger.debugMode) logger.dangerThrowable(e, "An unexpected error occurred: ${e.message}", includeStackTrace = true)
    logger.infoOnDebug { "Please report this issue at: ${Constants.IssuesUrl}" }
}
