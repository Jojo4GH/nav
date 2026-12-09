package de.jonasbroeckmann.nav.framework.input

import com.github.ajalt.mordant.input.KeyboardEvent

interface NavigationKeys {
    val cursor: Cursor
    val nav: Nav
    val menu: Menu
    val submit: KeyboardEvent
    val cancel: KeyboardEvent
    val filter: Filter

    interface Cursor {
        val up: KeyboardEvent
        val down: KeyboardEvent
        val home: KeyboardEvent
        val end: KeyboardEvent
    }

    interface Nav {
        val up: KeyboardEvent
        val into: KeyboardEvent
        val open: KeyboardEvent
    }

    interface Menu {
        val up: KeyboardEvent
        val down: KeyboardEvent
    }

    interface Filter {
        val autocomplete: KeyboardEvent
        val clear: KeyboardEvent
    }
}
