package de.jonasbroeckmann.nav.state

import de.jonasbroeckmann.nav.FullContextSpec
import de.jonasbroeckmann.nav.app.state.State
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

class StateTest : FullContextSpec({
    test("initial state has empty filter and cursor at 0") {
        val state = State.initial()
        state.filter shouldBe ""
        state.cursor shouldBe 0
        state.filteredItems.shouldNotBeEmpty()
    }

    test("filter reduces items correctly") {
        val state = State.initial()
        // Apply a filter that likely matches few entries (e.g., "src")
        val filtered = state.withFilter("src")
        // All filtered entries must contain the filter substring in their name
        filtered.filteredItems.forEach { it.path.name shouldContain "src" }
    }

    test("cursor shift respects bounds") {
        val state = State.initial()
        val shifted = state.withCursorShifted(1)
        if (state.filteredItems.size > 1) {
            shifted.cursor shouldBe 1
        } else {
            shifted.cursor shouldBe 0
        }
    }

    test("navigatedUp moves to parent directory when possible") {
        val state = State.initial()
        val parent = state.directory.parent
        if (parent != null) {
            val newState = state.navigatedUp()
            newState.directory shouldBe parent
        } else {
            val newState = state.navigatedUp()
            newState.directory shouldBe state.directory
        }
    }
})
