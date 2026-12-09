package de.jonasbroeckmann.nav.config

import de.jonasbroeckmann.nav.framework.ui.BasicStylesProvider

interface StylesProvider : BasicStylesProvider {
    override val styles: Styles
}

context(stylesProvider: StylesProvider)
val styles get() = stylesProvider.styles
