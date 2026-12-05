package de.jonasbroeckmann.nav.framework.ui

import com.github.ajalt.mordant.rendering.TextStyle

interface BasicStyles {
    val success: TextStyle
    val danger: TextStyle
    val warning: TextStyle
    val info: TextStyle

    val genericElements: TextStyle

    val debugStyle: TextStyle
}

