package de.jonasbroeckmann.nav.app.macros.templates

interface TemplateStringHolder {
    val templateString: TemplateString

    // Required for correct delegation
    override fun toString(): String // = templateString.raw
}
