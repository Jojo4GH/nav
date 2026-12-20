package de.jonasbroeckmann.nav.app.ui

import de.jonasbroeckmann.nav.app.FullContext
import de.jonasbroeckmann.nav.config.config
import de.jonasbroeckmann.nav.config.styles
import de.jonasbroeckmann.nav.framework.ui.dialog.ChoicePromptItem
import de.jonasbroeckmann.nav.framework.ui.dialog.DialogShowScope
import de.jonasbroeckmann.nav.framework.ui.dialog.choicePrompt

context(context: FullContext)
suspend fun <V> DialogShowScope.defaultChoicePrompt(
    title: String,
    choices: List<ChoicePromptItem<V>>,
    defaultChoice: Int = 0,
): ChoicePromptItem<V>? = choicePrompt(
    title = title,
    choices = choices,
    defaultChoice = defaultChoice,
    hintsBuilder = if (config.hideHints) null else defaultHintsBuilder(),
    actionRenderer = defaultActionRenderer,
    accessibilityDecorations = context.accessibilityDecorations,
    keys = config.keys,
    autocomplete = config.autocomplete,
    filterStyle = styles.filter,
    itemStyle = defaultItemStyle
)
