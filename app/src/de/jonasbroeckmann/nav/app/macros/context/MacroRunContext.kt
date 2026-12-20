package de.jonasbroeckmann.nav.app.macros.context

import de.jonasbroeckmann.nav.Logger
import de.jonasbroeckmann.nav.app.MainController
import de.jonasbroeckmann.nav.app.macros.*
import de.jonasbroeckmann.nav.app.macros.components.Macro
import de.jonasbroeckmann.nav.app.macros.components.MacroCallable
import de.jonasbroeckmann.nav.app.macros.expressions.MacroExpression
import de.jonasbroeckmann.nav.app.macros.expressions.set
import de.jonasbroeckmann.nav.app.macros.expressions.storageTypes
import de.jonasbroeckmann.nav.app.macros.values.InMemoryMacroValueStorage
import de.jonasbroeckmann.nav.app.macros.values.MacroValue
import de.jonasbroeckmann.nav.app.ui.macroDialogDecorator
import de.jonasbroeckmann.nav.dangerThrowable
import de.jonasbroeckmann.nav.framework.ui.dialog.DialogOptions
import de.jonasbroeckmann.nav.framework.ui.dialog.DialogShowScope
import de.jonasbroeckmann.nav.framework.ui.dialog.decorate

interface MacroRunContext : MacroProvider {
    val controller: MainController
    val rootMacro: Macro

    companion {
        context(controller: MainController)
        suspend fun run(
            callable: MacroCallable,
            additionalMacros: List<Macro> = emptyList()
        ) = MacroRunContextImpl(
            controller = controller,
            callable = callable,
            additionalMacros = additionalMacros
        ).run()
    }
}

private class MacroRunContextImpl(
    override val controller: MainController,
    private val callable: MacroCallable,
    additionalMacros: List<Macro>
) : MacroRunContext,
    MacroProvider by MacroProvider(controller.macros + additionalMacros),
    Logger by controller {
    override val rootMacro get() = callable.macro

    val runStorage = InMemoryMacroValueStorage()

    suspend fun run() = MacroException.handle(
        onException = { e ->
            if (controller.debugMode) {
                controller.dangerThrowable(e, "Error while running macro")
            }
            controller.danger(e)
        }
    ) {
        macroTrace(rootMacro) {
            val callContext = MacroCallScopeImpl(
                rootContext = this,
                currentMacro = rootMacro,
                returnAction = {
                    returnToRoot()
                }
            )

            interceptReturnEvent {
                context(callContext) { callable.run() }
            }
        }
    }
}

private class MacroCallScopeImpl private constructor(
    override val rootContext: MacroRunContextImpl,
    override val parentCall: MacroCallScope?,
    override val currentMacro: Macro,
    private val returnAction: () -> Nothing
) : MacroCallScope,
    MacroRunContext by rootContext,
    MacroModificationScope by MacroModificationScopeBase(
        fullContext = rootContext.controller,
        stateProvider = rootContext.controller,
        stateUpdater = rootContext.controller,
        sessionContext = rootContext.controller,
        macroId = currentMacro.id,
        sharedLocalStorage = rootContext.runStorage
    ) {
    constructor(
        rootContext: MacroRunContextImpl,
        currentMacro: Macro,
        returnAction: () -> Nothing
    ) : this(rootContext, null, currentMacro, returnAction)

    constructor(
        parentCall: MacroCallScopeImpl,
        currentMacro: Macro,
        returnAction: () -> Nothing
    ) : this(parentCall.rootContext, parentCall, currentMacro, returnAction)

    private val localStorage = InMemoryMacroValueStorage()

    override val macros get() = rootContext.macros

    override fun macro(id: Macro.Id) = rootContext.macro(id)

    context(_: MacroTraceContext)
    override suspend fun call(
        parameters: Iterable<Pair<MacroExpression, MacroEvaluable<MacroValue?>>>?,
        capture: Iterable<Pair<MacroExpression, MacroEvaluable<MacroValue?>>>?,
        returnToRoot: Boolean,
        callable: MacroCallable
    ): Unit = macroTrace(callable) {
        val subCallContext = MacroCallScopeImpl(
            parentCall = this,
            currentMacro = callable.macro,
            returnAction = {
                if (returnToRoot) {
                    returnToRoot()
                } else {
                    returnTo(this)
                }
            }
        )

        val input = parameters
            ?.map { [expression, evaluable] ->
                if (!expression.storageTypes().all { it is PrivateLocal? }) {
                    throw MacroException("'$expression' accesses non-local storage")
                }
                expression to context(this@MacroCallScopeImpl) { evaluable.evaluate() }
            }
            ?: localStorage.value().map { (key, value) -> MacroExpression(key) to value }
        input.forEach { [expression, value] ->
            context(subCallContext) {
                expression.set(value)
            }
        }

        val returnEvent = interceptReturnEvent {
            context(subCallContext) { callable.run() }
        }

        val output = capture
            ?.map { [expression, evaluable] -> expression to context(subCallContext) { evaluable.evaluate() } }
            ?: subCallContext.localStorage.value().map { [path, value] -> MacroExpression.Root(PrivateLocal, path) to value }
        output.forEach { [expression, value] ->
            context(this@MacroCallScopeImpl) { expression.set(value) }
        }

        returnEvent?.handle()
    }

    override fun doReturn(): Nothing = returnAction()

    context(_: MacroTraceContext)
    override suspend fun <R> showMacroDialog(
        options: DialogOptions,
        block: suspend DialogShowScope.() -> R
    ) = rootContext.controller.showDialog(options) {
        decorate(macroDialogDecorator(rootContext.rootMacro)) { block() }
    }
}

private fun returnTo(target: MacroCallScope): Nothing = throw MacroReturnEvent(target)

private fun returnToRoot(): Nothing = throw MacroReturnEvent(null)

@IgnorableReturnValue
private inline fun interceptReturnEvent(block: () -> Unit): MacroReturnEvent? {
    try {
        block()
        return null
    } catch (returnEvent: MacroReturnEvent) {
        return returnEvent
    }
}

private class MacroReturnEvent(private val target: MacroCallScope?) : Throwable() {
    context(scope: MacroCallScope)
    fun handle() {
        if (scope !== target) {
            throw this
        }
    }
}
