package de.jonasbroeckmann.nav.app.ui

import de.jonasbroeckmann.nav.config.ConfigProvider
import de.jonasbroeckmann.nav.config.StylesProvider
import de.jonasbroeckmann.nav.config.config
import de.jonasbroeckmann.nav.framework.ui.dialog.DialogShowScope
import de.jonasbroeckmann.nav.framework.ui.dialog.textPrompt

context(_: StylesProvider, _: ConfigProvider)
suspend fun DialogShowScope.defaultTextPrompt(
    title: String,
    initialText: String = "",
    placeholder: String? = null,
    validate: (String) -> Boolean = { true },
): String? = textPrompt(
    title = title,
    initialText = initialText,
    placeholder = placeholder,
    hintsBuilder = if (config.hideHints) null else defaultHintsBuilder(),
    actionRenderer = defaultActionRenderer,
    submitKey = config.keys.submit,
    clearKey = config.keys.filter.clear,
    cancelKey = config.keys.cancel,
    validate = validate
)
