package de.jonasbroeckmann.nav.framework.ui

import de.jonasbroeckmann.nav.framework.action.Action

interface ActionRenderer {
    context(action: Action<Context, *, *>, _: Context)
    operator fun <Context> invoke(): String

    fun <Context> render(
        action: Action<Context, *, *>,
        context: Context
    ) = context(action, context) { invoke() }
}
