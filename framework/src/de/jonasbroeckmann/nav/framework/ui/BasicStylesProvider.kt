package de.jonasbroeckmann.nav.framework.ui

interface BasicStylesProvider {
    val styles: BasicStyles
}

context(stylesProvider: BasicStylesProvider)
val styles get() = stylesProvider.styles
