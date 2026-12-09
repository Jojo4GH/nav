package de.jonasbroeckmann.nav.framework.input

import com.github.ajalt.mordant.input.KeyboardEvent

@Suppress("detekt:CyclomaticComplexMethod")
val KeyboardEvent.prettyName: String get() {
    var k = when (key) {
        "Enter" -> "enter"
        "Escape" -> "esc"
        "Tab" -> "tab"
        "ArrowUp" -> "↑"
        "ArrowDown" -> "↓"
        "ArrowLeft" -> "←"
        "ArrowRight" -> "→"
        "PageUp" -> "page↑"
        "PageDown" -> "page↓"
        else -> key
    }
    if (alt) k = "alt+$k"
    if (shift && key.length > 1) k = "shift+$k"
    if (ctrl) k = "ctrl+$k"
    return k
}
