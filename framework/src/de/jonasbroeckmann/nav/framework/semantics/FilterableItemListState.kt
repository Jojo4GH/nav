package de.jonasbroeckmann.nav.framework.semantics

data class FilterableItemListState<Item> private constructor(
    override val unfilteredItems: List<Item>,
    override val filter: String,
    private val filterOn: Item.() -> String,
    private val hiddenOn: (Item.() -> Boolean?)?,
    override val filteredItems: List<Item>
) : FilterableItemList<FilterableItemListState<Item>, Item> {
    fun with(
        unfilteredItems: List<Item> = this.unfilteredItems,
        filter: String = this.filter,
        filterOn: Item.() -> String = this.filterOn,
        hiddenOn: (Item.() -> Boolean?)? = this.hiddenOn
    ) = copy(
        unfilteredItems = unfilteredItems,
        filter = filter,
        filterOn = filterOn,
        hiddenOn = hiddenOn,
        filteredItems = computeFiltered(
            items = unfilteredItems,
            filter = filter,
            filterOn = filterOn,
            hiddenOn = hiddenOn
        )
    )

    override fun withFilter(filter: String): FilterableItemListState<Item> {
        if (filter == this.filter) return this
        val filteredItems = computeFiltered(
            items = if (this.filter.isNotEmpty() && filter.startsWith(this.filter)) {
                filteredItems // incremental filtering for better performance
            } else {
                unfilteredItems
            },
            filter = filter,
            filterOn = filterOn,
            hiddenOn = hiddenOn
        )
        return copy(
            filter = filter,
            filteredItems = filteredItems
        )
    }

    companion {
        fun <Item> initial(
            unfilteredItems: List<Item>,
            filter: String,
            filterOn: Item.() -> String,
            hiddenOn: (Item.() -> Boolean?)?
        ): FilterableItemListState<Item> {
            return FilterableItemListState(
                unfilteredItems = unfilteredItems,
                filter = filter,
                filterOn = filterOn,
                hiddenOn = hiddenOn,
                filteredItems = computeFiltered(
                    items = unfilteredItems,
                    filter = filter,
                    filterOn = filterOn,
                    hiddenOn = hiddenOn
                )
            )
        }

        private fun <Item> computeFiltered(
            items: List<Item>,
            filter: String,
            filterOn: Item.() -> String,
            hiddenOn: (Item.() -> Boolean?)?
        ): List<Item> = when {
            filter.isNotEmpty() -> {
                val lowercaseFilter = filter.lowercase()
                items
                    .mapNotNull { item ->
                        scoreFor(item.filterOn(), lowercaseFilter).takeIf { it > 0.0 }?.let { item to it }
                    }
                    .let { items ->
                        if (hiddenOn != null) {
                            items.sortedByDescending { [item] -> item.hiddenOn() != true }
                        } else {
                            items
                        }
                    }
                    .sortedByDescending { [_, score] -> score }
                    .map { [item] -> item }
            }
            else -> {
                if (hiddenOn != null) {
                    items.filter { it.hiddenOn() != true } // only remove hidden entries if filter is empty
                } else {
                    items
                }
            }
        }

        /**
         * Calculates a score for how well a [query] matches at the start of a [string].
         *
         * @param string The string to be searched in.
         * @param query The search query to score against the string.
         * @return A score between 0.0 and 2.0 indicating the match quality:
         * 0.0 means no match at all.
         * A value in (0.0, 1.0] means a partial match occurs somewhere in the string.
         * 1.0 means a match at the start of the string.
         * Values above 1.0 indicate a better match due to higher similarity or start position.
         */
        private fun scoreFor(string: String, query: String): Double {
            if (string.length < query.length) return 0.0
            val index = string.indexOf(query, ignoreCase = true)
            return when {
                index == 0 -> 1.0 + (query.length.toDouble() / string.length.toDouble())
                index >= 0 -> 0.0 + (query.length.toDouble() / string.length.toDouble())
                else -> 0.0
            }
        }
    }
}
