package de.jonasbroeckmann.nav.framework.ui.dialog

interface DialogShowController {
    suspend fun <R> showDialog(options: DialogOptions = DialogOptions(), block: suspend DialogShowScope.() -> R): R
}
