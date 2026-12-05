package de.jonasbroeckmann.nav.framework.ui

import com.github.ajalt.mordant.rendering.TextStyle

fun interface ItemStyle {
    operator fun invoke(item: String, filter: String, isSelected: Boolean): String
}

fun itemStyle(
    highlightStyle: TextStyle,
    selectedStyle: TextStyle,
): ItemStyle = { item, filter, isSelected ->
    highlighterFilterOccurrences(item, filter, highlightStyle)
        .let { if (isSelected) selectedStyle(it) else it }
        .let { "\u0006$it" } // prevent filter highlighting from getting removed
}

private fun highlighterFilterOccurrences(text: String, filter: String, highlightStyle: TextStyle): String {
    if (filter.isEmpty()) return text
    var index = 0
    var result = ""
    while (index < text.length) {
        val found = text.indexOf(filter, index, ignoreCase = true)
        if (found < 0) {
            result += text.substring(index, text.length)
            break
        }
        result += text.substring(index, found)
        index = found

        result += highlightStyle(text.substring(index, index + filter.length))
        index += filter.length
    }
    return result
}
