package de.jonasbroeckmann.nav.app.ui

import com.github.ajalt.mordant.rendering.TextStyles
import de.jonasbroeckmann.nav.config.StylesProvider
import de.jonasbroeckmann.nav.config.styles
import de.jonasbroeckmann.nav.framework.ui.itemStyle

context(_: StylesProvider)
val defaultItemStyle get() = itemStyle(
    highlightStyle = styles.filterMarker + TextStyles.bold,
    selectedStyle = TextStyles.inverse.style
)
