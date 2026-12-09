package de.jonasbroeckmann.nav.app.ui

import com.github.ajalt.mordant.rendering.TextStyles
import de.jonasbroeckmann.nav.config.StylesProvider
import de.jonasbroeckmann.nav.config.styles
import de.jonasbroeckmann.nav.framework.action.Action
import de.jonasbroeckmann.nav.framework.action.KeyAction
import de.jonasbroeckmann.nav.framework.action.MenuAction
import de.jonasbroeckmann.nav.framework.input.prettyName
import de.jonasbroeckmann.nav.framework.ui.ActionRenderer

context(_: StylesProvider)
val defaultActionRenderer get() = object : ActionRenderer {
    context(action: Action<Context, *, *>, _: Context)
    override fun <Context> invoke(): String {
        val keyStr = when (action) {
            is KeyAction<Context, *> -> action.displayKey()?.let { (styles.keyHints + TextStyles.bold)(it.prettyName) }
            is MenuAction -> null
        }
        val desc = action.description().takeUnless { it.isBlank() }
        val descStr = when (action) {
            is KeyAction<*, *> -> desc?.let { styles.keyHintLabels(it) }
            is MenuAction -> desc
        }
        val str = listOfNotNull(
            keyStr,
            descStr
        ).joinToString(" ")
        action.style()?.let { return it(str) }
        return str
    }
}
