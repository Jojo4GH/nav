package de.jonasbroeckmann.nav.app.ui

import de.jonasbroeckmann.nav.config.StylesProvider
import de.jonasbroeckmann.nav.config.styles
import de.jonasbroeckmann.nav.framework.ui.HintsBuilder
import de.jonasbroeckmann.nav.framework.ui.HintsBuilderScope
import de.jonasbroeckmann.nav.framework.ui.hintsBuilder

context(_: StylesProvider)
fun defaultHintsBuilder(
    defaultStrongSpacing: String = styles.genericElements(" • "),
    defaultWeakSpacing: String = " ",
    spacingMergeStrategy: HintsBuilderScope.SpacingMergeStrategy = HintsBuilderScope.SpacingMergeStrategy.MergeNext,
): HintsBuilder = hintsBuilder(
    defaultStrongSpacing = defaultStrongSpacing,
    defaultWeakSpacing = defaultWeakSpacing,
    spacingMergeStrategy = spacingMergeStrategy
)
