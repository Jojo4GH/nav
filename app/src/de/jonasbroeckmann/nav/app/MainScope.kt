package de.jonasbroeckmann.nav.app

import kotlin.time.Duration

interface MainScope {
    fun tick(timeout: Duration = Duration.INFINITE): Boolean

    fun tickUntil(timeout: Duration = Duration.INFINITE, predicate: () -> Boolean = { true }): Boolean {
        while (!predicate()) {
            if (!tick(timeout = timeout)) return false
        }
        return true
    }

    fun tickForever(): Nothing {
        while (true) {
            tick()
        }
    }
}
