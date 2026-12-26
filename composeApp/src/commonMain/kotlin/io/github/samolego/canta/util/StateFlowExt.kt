package io.github.samolego.canta.util

import kotlinx.coroutines.ExperimentalForInheritanceCoroutinesApi
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.concurrent.Volatile

/**
 * Projects a [StateFlow] into another [StateFlow] without spawning a permanent coroutine.
 * Reads [value] synchronously and caches the mapped result per upstream reference identity.
 */
internal fun <T, R> StateFlow<T>.mapState(transform: (T) -> R): StateFlow<R> =
    MappedStateFlow(this, transform)

@OptIn(ExperimentalForInheritanceCoroutinesApi::class)
private class MappedStateFlow<T, R>(
    private val upstream: StateFlow<T>,
    private val transform: (T) -> R,
) : StateFlow<R> {

    @Volatile
    private var lastInput: Any? = UNSET

    @Volatile
    private var lastOutput: Any? = UNSET

    override val value: R
        get() {
            val current = upstream.value
            val prevIn = lastInput
            val prevOut = lastOutput
            @Suppress("UNCHECKED_CAST")
            if (prevIn !== UNSET && prevIn === current && prevOut !== UNSET) {
                return prevOut as R
            }
            val mapped = transform(current)
            lastInput = current
            lastOutput = mapped
            return mapped
        }

    override val replayCache: List<R>
        get() = listOf(value)

    override suspend fun collect(collector: FlowCollector<R>): Nothing {
        var emitted = false
        var lastValue: R? = null
        upstream.collect { raw ->
            val mapped = valueFor(raw)
            if (!emitted || mapped != lastValue) {
                emitted = true
                lastValue = mapped
                collector.emit(mapped)
            }
        }
    }

    private fun valueFor(current: T): R {
        val prevIn = lastInput
        val prevOut = lastOutput
        @Suppress("UNCHECKED_CAST")
        if (prevIn !== UNSET && prevIn === current && prevOut !== UNSET) {
            return prevOut as R
        }
        val mapped = transform(current)
        lastInput = current
        lastOutput = mapped
        return mapped
    }

    private companion object {
        val UNSET = Any()
    }
}

/**
 * Combines two [StateFlow]s into a derived [StateFlow] without launching a permanent coroutine.
 * Reads [value] synchronously and only subscribes upstream while actively collected.
 */
internal fun <A, B, R> combineState(
    first: StateFlow<A>,
    second: StateFlow<B>,
    transform: (A, B) -> R,
): StateFlow<R> = CombinedStateFlow(first, second, transform)

@OptIn(ExperimentalForInheritanceCoroutinesApi::class)
private class CombinedStateFlow<A, B, R>(
    private val first: StateFlow<A>,
    private val second: StateFlow<B>,
    private val transform: (A, B) -> R,
) : StateFlow<R> {

    @Volatile
    private var lastA: Any? = UNSET

    @Volatile
    private var lastB: Any? = UNSET

    @Volatile
    private var lastOutput: Any? = UNSET

    override val value: R
        get() = compute(first.value, second.value)

    override val replayCache: List<R>
        get() = listOf(value)

    override suspend fun collect(collector: FlowCollector<R>): Nothing {
        combine(first, second) { a, b -> compute(a, b) }
            .distinctUntilChanged()
            .collect(collector)
        error("StateFlow collection terminated unexpectedly")
    }

    private fun compute(a: A, b: B): R {
        val prevA = lastA
        val prevB = lastB
        val prevOut = lastOutput
        @Suppress("UNCHECKED_CAST")
        if (prevA !== UNSET && prevA === a && prevB !== UNSET && prevB === b && prevOut !== UNSET) {
            return prevOut as R
        }
        val result = transform(a, b)
        lastA = a
        lastB = b
        lastOutput = result
        return result
    }

    private companion object {
        val UNSET = Any()
    }
}
