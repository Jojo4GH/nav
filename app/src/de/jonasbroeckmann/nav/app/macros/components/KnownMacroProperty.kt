@file:Suppress("detekt:Wrapping")

package de.jonasbroeckmann.nav.app.macros.components

import de.jonasbroeckmann.nav.Logger
import de.jonasbroeckmann.nav.app.FullContext
import de.jonasbroeckmann.nav.app.macros.context.MacroEvaluationScope
import de.jonasbroeckmann.nav.app.macros.context.MacroModificationScope
import de.jonasbroeckmann.nav.app.macros.expressions.MacroExpression
import de.jonasbroeckmann.nav.app.macros.parseToAbsolutePathToDirectoryOrNull
import de.jonasbroeckmann.nav.app.macros.values.MacroValue
import de.jonasbroeckmann.nav.app.macros.values.MacroValueStorage
import de.jonasbroeckmann.nav.app.macros.values.MutableMacroValueStorage
import de.jonasbroeckmann.nav.app.state.Entry
import de.jonasbroeckmann.nav.app.state.state
import de.jonasbroeckmann.nav.app.state.updateState
import de.jonasbroeckmann.nav.utils.Paths
import de.jonasbroeckmann.nav.utils.RealSystemPathSeparator

sealed class KnownMacroProperty : MacroProperty {
    // From context

    object WorkingDirectory : KnownMacroProperty(), MacroProperty by MacroProperty.delegatedString(
        name = "workingDirectory",
        onGetString = { Paths.WorkingDirectory.toString() }
    )

    object StartingDirectory : KnownMacroProperty(), MacroProperty by MacroProperty.delegatedString(
        name = "startingDirectory",
        onGetString = { contextOf<FullContext>().command.startingDirectory.toString() }
    )

    object DebugMode : KnownMacroProperty(), MacroProperty by MacroProperty.delegatedString(
        name = "debugMode",
        onGetString = { contextOf<FullContext>().debugMode.toString() }
    )

    object Shell : KnownMacroProperty(), MacroProperty by MacroProperty.delegatedString(
        name = "shell",
        onGetString = { contextOf<FullContext>().command.options.shell?.shell.orEmpty() }
    )

    object Separator : KnownMacroProperty(), MacroProperty by MacroProperty.delegatedString(
        name = "separator",
        onGetString = { "$RealSystemPathSeparator" }
    )

    // From state

    object Directory : KnownMacroProperty(), MacroProperty.Mutable by MacroProperty.delegatedString(
        name = "directory",
        onGetString = { state.directory.toString() },
        onSetString = { newValue ->
            newValue.parseToAbsolutePathToDirectoryOrNull()?.let { updateState { navigatedTo(it) } }
        }
    )

    object DirectoryName : KnownMacroProperty(), MacroProperty by MacroProperty.delegatedString(
        name = "directoryName",
        onGetString = { state.directory.name }
    )

    object EntryPath : KnownMacroProperty(), MacroProperty by MacroProperty.delegatedString(
        name = "entryPath",
        onGetString = { state.currentItem?.path?.toString().orEmpty() }
    )

    object EntryName : KnownMacroProperty(), MacroProperty by MacroProperty.delegatedString(
        name = "entryName",
        onGetString = { state.currentItem?.path?.name.orEmpty() }
    )

    object EntryType : KnownMacroProperty(), MacroProperty by MacroProperty.delegatedString(
        name = "entryType",
        onGetString = {
            when (state.currentItem?.type) {
                Entry.Type.Directory -> Value.DIRECTORY
                Entry.Type.RegularFile -> Value.FILE
                Entry.Type.SymbolicLink -> Value.LINK
                Entry.Type.Unknown -> Value.UNKNOWN
                null -> null.orEmpty()
            }
        }
    ) {
        object Value {
            const val DIRECTORY = "directory"
            const val FILE = "file"
            const val LINK = "link"
            const val UNKNOWN = "unknown"
        }
    }

    object Filter : KnownMacroProperty(), MacroProperty.Mutable by MacroProperty.delegatedString(
        name = "filter",
        onGetString = { state.filter },
        onSetString = { newValue -> updateState { withFilter(newValue) } }
    )

    object FilteredEntriesCount : KnownMacroProperty(), MacroProperty by MacroProperty.delegatedString(
        name = "filteredEntriesCount",
        onGetString = { state.filteredItems.size.toString() }
    )

    object Command : KnownMacroProperty(), MacroProperty.Mutable by MacroProperty.delegatedString(
        name = "command",
        onGetString = { state.command.orEmpty() },
        onSetString = { newValue -> updateState { withCommand(newValue.takeUnless { it.isEmpty() }) } }
    )

    object EntryCursorPosition : KnownMacroProperty(), MacroProperty.Mutable by MacroProperty.delegatedString(
        name = "entryCursorPosition",
        onGetString = { state.cursor.toString() },
        onSetString = { newValue -> newValue.toIntOrNull()?.let { updateState { withCursor(it) } } }
    )

    object MenuCursorPosition : KnownMacroProperty(), MacroProperty.Mutable by MacroProperty.delegatedString(
        name = "menuCursorPosition",
        onGetString = { state.menuCursor.toString() },
        onSetString = { newValue -> newValue.toIntOrNull()?.let { updateState { withMenuCursor(it) } } }
    )

    abstract override fun toString(): String

    class Storage(
        private val scope: MacroEvaluationScope
    ) : MacroValueStorage {
        override fun contains(key: String): Boolean = key in byName

        override fun get(key: String): MacroValue? = context(scope) {
            propertyOrWarning(key)?.get()
        }

        override fun value(): Nothing {
            throw UnsupportedOperationException("Retrieving all known properties is not supported")
        }

        class Mutable(
            private val scope: MacroModificationScope
        ) : MutableMacroValueStorage, MacroValueStorage by Storage(scope) {
            override fun modify(key: String, modifier: (MacroValue?) -> MacroValue?): Unit = context(scope) {
                mutablePropertyOrWarning(key)?.modify(modifier)
            }

            override fun set(key: String, newValue: MacroValue?): Unit = context(scope) {
                mutablePropertyOrWarning(key)?.set(newValue)
            }
        }
    }

    companion {
        private val all get() = listOf(
            WorkingDirectory,
            StartingDirectory,
            DebugMode,
            Shell,
            Separator,
            Directory,
            DirectoryName,
            EntryPath,
            EntryName,
            EntryType,
            Filter,
            FilteredEntriesCount,
            Command,
            EntryCursorPosition,
            MenuCursorPosition,
        )
        private val byName by lazy {
            all.associateBy { it.name }
        }

        context(logger: Logger)
        private fun propertyOrWarning(key: String) = byName[key] ?: run {
            logger.warning("'$key' is not a known property")
            null
        }

        context(logger: Logger)
        private fun mutablePropertyOrWarning(key: String): MacroProperty.Mutable? {
            val property = propertyOrWarning(key) ?: return null
            return property as? MacroProperty.Mutable ?: run {
                logger.danger("Cannot modify ${property.name} as it is not mutable.")
                null
            }
        }

        fun from(expression: MacroExpression): Set<KnownMacroProperty> = when (expression) {
            is MacroExpression.Root -> {
                if (expression.storageType is Property?) {
                    setOfNotNull(byName[expression.key])
                } else {
                    emptySet()
                }
            }
            is MacroExpression.Key -> from(expression.expression)
            is MacroExpression.Index -> from(expression.expression)
            is MacroExpression.Function -> expression.arguments.flatMapTo(mutableSetOf()) { from(it) }
        }
    }
}
