package de.jonasbroeckmann.nav.app

import kotlin.time.Duration

interface MainScope {
    suspend fun tick(timeout: Duration = Duration.INFINITE): Boolean

    suspend fun tickUntil(
        timeout: Duration = Duration.INFINITE,
        predicate: () -> Boolean = { true }
    ): Boolean {
        while (!predicate()) {
            if (!tick(timeout = timeout)) return false
        }
        return true
    }

    suspend fun tickForever(): Nothing {
        while (true) {
            tick()
        }
    }
}
