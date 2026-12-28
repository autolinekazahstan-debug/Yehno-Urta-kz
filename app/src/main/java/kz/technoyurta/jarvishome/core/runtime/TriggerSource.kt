package kz.technoyurta.jarvishome.core.runtime

import kotlinx.coroutines.flow.Flow

/** Events are facts reported by platform or device integrations, not commands. */
sealed interface TriggerEvent {
    data class PresenceInitialized(val isHome: Boolean) : TriggerEvent
    data class PresenceChanged(val isHome: Boolean) : TriggerEvent
    data class SourceUnavailable(val sourceId: String, val reason: String) : TriggerEvent
}

/** A source owns its subscription lifecycle and emits only state transitions. */
interface TriggerSource {
    val id: String
    fun events(): Flow<TriggerEvent>
}
