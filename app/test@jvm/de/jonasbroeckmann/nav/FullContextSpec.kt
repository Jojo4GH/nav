package de.jonasbroeckmann.nav

import io.kotest.core.spec.style.FunSpec

abstract class FullContextSpec(
    testFullContext: TestFullContext,
    body: context(TestFullContext) FunSpec.() -> Unit = {}
) : FunSpec({ context(testFullContext) { body() } }) {
    constructor(body: context(TestFullContext) FunSpec.() -> Unit = {}) : this(TestFullContext(), body)
}
