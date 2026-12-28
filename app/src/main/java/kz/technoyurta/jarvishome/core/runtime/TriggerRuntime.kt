package kz.technoyurta.jarvishome.core.runtime

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope

/**
 * Collects independent trigger sources for the lifetime of the caller's scope.
 * A platform service can own this runtime; source failures do not cancel siblings.
 */
class TriggerRuntime(
    private val engine: RuleEngine,
    private val sources: List<TriggerSource>,
    private val onSourceError: (sourceId: String, error: Throwable) -> Unit = { _, _ -> },
    private val onEvent: (TriggerEvent) -> Unit = {}
) {
    suspend fun run() = supervisorScope {
        sources.forEach { source ->
            launch {
                try {
                    source.events().collect { event ->
                        onEvent(event)
                        engine.onTriggerEvent(event)
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Throwable) {
                    onSourceError(source.id, error)
                }
            }
        }
    }
}
