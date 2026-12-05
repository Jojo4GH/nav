package de.jonasbroeckmann.nav.framework.ui.dialog

import com.github.ajalt.mordant.rendering.TextAlign.LEFT
import com.github.ajalt.mordant.rendering.TextStyle
import com.github.ajalt.mordant.table.verticalLayout
import de.jonasbroeckmann.nav.framework.action.DialogKeyAction
import de.jonasbroeckmann.nav.framework.action.KeyAction
import de.jonasbroeckmann.nav.framework.action.buildDialogKeyActions
import de.jonasbroeckmann.nav.framework.action.handle
import de.jonasbroeckmann.nav.framework.action.register
import de.jonasbroeckmann.nav.framework.input.NavigationKeys
import de.jonasbroeckmann.nav.framework.semantics.*
import de.jonasbroeckmann.nav.framework.ui.ActionRenderer
import de.jonasbroeckmann.nav.framework.ui.BasicStylesProvider
import de.jonasbroeckmann.nav.framework.ui.HintsBuilder
import de.jonasbroeckmann.nav.framework.ui.ItemStyle
import de.jonasbroeckmann.nav.framework.ui.appendTextFieldContent
import de.jonasbroeckmann.nav.framework.ui.styles

@Suppress("detekt:LongMethod", "detekt:CyclomaticComplexMethod")
context(stylesProvider: BasicStylesProvider)
fun <V> DialogShowScope.choicePrompt(
    title: String,
    choices: List<ChoicePromptItem<V>>,
    defaultChoice: Int = 0,
    hintsBuilder: HintsBuilder?,
    actionRenderer: ActionRenderer,
    accessibilityDecorations: Boolean,
    keys: NavigationKeys,
    autocomplete: Autocomplete,
    filterStyle: TextStyle,
    itemStyle: ItemStyle,
): ChoicePromptItem<V>? {
    val inputFilterAction: DialogKeyAction<ChoicePromptState<V>, ChoicePromptItem<V>?>
    val actions = buildDialogKeyActions<ChoicePromptState<V>, ChoicePromptItem<V>?> {
        register(
            keys.cursor.up, keys.menu.up,
            condition = { filteredItems.isNotEmpty() },
            action = { updateState { withCursorShifted(-1) } }
        )
        register(
            keys.cursor.down, keys.menu.down,
            condition = { filteredItems.isNotEmpty() },
            action = { updateState { withCursorShifted(+1) } }
        )
        register(
            keys.filter.autocomplete, keys.filter.autocomplete.copy(shift = true),
            description = { "autocomplete" },
            condition = { unfilteredItems.isNotEmpty() },
            action = { input ->
                updateState {
                    val (newState, autoNavigate) = autocomplete(
                        autocompleteOn = { first },
                        autocomplete = autocomplete,
                        invertDirection = input.shift
                    )
                    autoNavigate?.let { item -> dismissDialog(item) }
                    newState
                }
            }
        )
        register(
            keys.filter.clear,
            description = { "clear filter" },
            condition = { filter.isNotEmpty() },
            action = { updateState { withFilter("") } }
        )
        register(
            keys.cancel,
            description = { "cancel" },
            condition = { true },
            action = { dismissDialog(null) }
        )
        register(
            keys.submit,
            description = { "submit" },
            condition = { currentItem != null },
            action = { dismissDialog(currentItem) }
        )
        register(
            keys.cursor.home,
            hidden = { true },
            condition = { filteredItems.isNotEmpty() },
            action = { updateState { withCursor(0) } }
        )
        register(
            keys.cursor.end,
            hidden = { true },
            condition = { filteredItems.isNotEmpty() },
            action = { updateState { withCursor(filteredItems.lastIndex) } }
        )
        inputFilterAction = register(
            KeyAction(
                keys = null,
                description = { "type to filter" },
                condition = { true },
                action = { input ->
                    input.updateTextField(
                        current = filter,
                        onChange = { newFilter -> updateState { withFilter(newFilter) } }
                    )
                }
            )
        )
    }
    return inputDialog(
        initialState = ChoicePromptState.initial(
            items = choices,
            cursor = defaultChoice
        ),
        onInput = { input -> actions.handle(state, input, inputMode) }
    ) {
        verticalLayout {
            align = LEFT
            cell(title)
            if (filter.isNotEmpty()) {
                val filterString = buildString {
                    append("❯ ")
                    appendTextFieldContent(
                        text = filter,
                        hasFocus = inputFilterAction.isAvailable(inputMode)
                    )
                }
                cell(filterStyle(filterString))
            }
            if (filteredItems.isEmpty()) {
                cell(styles.genericElements("nothing"))
            } else {
                val unselectedNamePrefix = " "
                val selectedNamePrefix = if (accessibilityDecorations) "▊" else " "
                for ([i, choice] in filteredItems.withIndex()) {
                    val isSelected = i == cursor


                    val decorated = itemStyle(
                        item = choice.first,
                        filter = filter,
                        isSelected = isSelected
                    ).let {
                        when (isSelected) {
                            true -> "${styles.genericElements("│")}${selectedNamePrefix}$it "
                            false -> "${styles.genericElements("│")}${unselectedNamePrefix}$it "
                        }
                    }
                    cell(decorated)
                }
            }
            if (hintsBuilder != null) {
                cell(
                    hintsBuilder {
                        addActions(actions, this@inputDialog, inputMode) { actionRenderer() }
                    }.joinToString("").let {
                        "${styles.genericElements("•")} $it"
                    }
                )
            }
        }
    }
}

typealias ChoicePromptItem<V> = Pair<String, V>

private data class ChoicePromptState<V> private constructor(
    private val filterableItems: FilterableItemListState<ChoicePromptItem<V>>,
    private val navigableItems: NavigableItemListState<ChoicePromptItem<V>>
) : FilterableItemList<ChoicePromptState<V>, ChoicePromptItem<V>>, NavigableItemList<ChoicePromptState<V>, ChoicePromptItem<V>> {
    private fun withFilterableItems(filterableItems: FilterableItemListState<ChoicePromptItem<V>>) = copy(
        filterableItems = filterableItems,
        navigableItems = navigableItems.withItems(filterableItems.filteredItems)
    )

    override val unfilteredItems get() = filterableItems.unfilteredItems
    override val filter get() = filterableItems.filter
    override val filteredItems get() = filterableItems.filteredItems

    override fun withFilter(filter: String) = withFilterableItems(
        filterableItems.withFilter(filter)
    )

    private fun withNavigableItems(navigableItems: NavigableItemListState<ChoicePromptItem<V>>) = copy(
        navigableItems = navigableItems
    )

    override val cursor get() = navigableItems.cursor
    override val currentItem get() = navigableItems.currentItem

    override fun withCursor(cursor: Int) = withNavigableItems(
        navigableItems.withCursor(cursor)
    )

    override fun withCursorShifted(offset: Int) = withNavigableItems(
        navigableItems.withCursorShifted(offset)
    )

    override fun withCursorOnFirst(default: Int, predicate: (ChoicePromptItem<V>) -> Boolean) = withNavigableItems(
        navigableItems.withCursorOnFirst(default, predicate)
    )

    override fun withCursorOnNext(predicate: (ChoicePromptItem<V>) -> Boolean) = withNavigableItems(
        navigableItems.withCursorOnNext(predicate)
    )

    override fun withCursorOnNextReverse(predicate: (ChoicePromptItem<V>) -> Boolean) = withNavigableItems(
        navigableItems.withCursorOnNextReverse(predicate)
    )

    companion object {
        fun <V> initial(
            items: List<ChoicePromptItem<V>>,
            cursor: Int
        ): ChoicePromptState<V> {
            val filterableItems = FilterableItemListState.initial(
                unfilteredItems = items,
                filter = "",
                filterOn = { first },
                hiddenOn = null
            )
            return ChoicePromptState(
                filterableItems = filterableItems,
                navigableItems = NavigableItemListState.initial(
                    items = filterableItems.filteredItems,
                    cursor = cursor,
                    filterOn = { first }
                )
            )
        }
    }
}
