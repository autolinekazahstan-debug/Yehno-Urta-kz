package kz.technoyurta.jarvishome.data.mapper

import java.util.Base64
import kz.technoyurta.jarvishome.core.model.Automation
import kz.technoyurta.jarvishome.core.model.AutomationCondition
import kz.technoyurta.jarvishome.core.model.AutomationTrigger
import kz.technoyurta.jarvishome.core.model.SceneAction
import kz.technoyurta.jarvishome.data.local.entity.AutomationActionEntity
import kz.technoyurta.jarvishome.data.local.entity.AutomationConditionEntity
import kz.technoyurta.jarvishome.data.local.entity.AutomationRuleEntity
import kz.technoyurta.jarvishome.data.local.entity.AutomationRuleWithDetails

private object RuleMapCodec {
    private val encoder = Base64.getUrlEncoder().withoutPadding()
    private val decoder = Base64.getUrlDecoder()

    fun encode(values: Map<String, String>): String = values.toSortedMap().entries.joinToString(",") { (key, value) ->
        "${encoder.encodeToString(key.toByteArray(Charsets.UTF_8))}.${encoder.encodeToString(value.toByteArray(Charsets.UTF_8))}"
    }

    fun decode(value: String): Map<String, String> {
        if (value.isBlank()) return emptyMap()
        return value.split(",").associate { entry ->
            val separator = entry.indexOf('.')
            require(separator > 0) { "Invalid stored rule map." }
            val key = String(decoder.decode(entry.substring(0, separator)), Charsets.UTF_8)
            val item = String(decoder.decode(entry.substring(separator + 1)), Charsets.UTF_8)
            key to item
        }
    }
}

fun Automation.toRuleEntity(createdAtEpochMs: Long = 0L) = AutomationRuleEntity(
    id, name, enabled, trigger.type, RuleMapCodec.encode(trigger.configuration), createdAtEpochMs
)

fun Automation.toConditionEntities() = conditions.mapIndexed { index, condition ->
    AutomationConditionEntity(id, index, condition.type, RuleMapCodec.encode(condition.configuration))
}

fun Automation.toActionEntities() = actions.mapIndexed { index, action ->
    AutomationActionEntity(id, index, action.deviceId, action.capabilityKey, RuleMapCodec.encode(action.parameters))
}

fun AutomationRuleWithDetails.toDomain() = Automation(
    id = rule.id,
    name = rule.name,
    trigger = AutomationTrigger(rule.triggerType, RuleMapCodec.decode(rule.triggerConfiguration)),
    conditions = conditions.sortedBy { it.position }.map { AutomationCondition(it.type, RuleMapCodec.decode(it.configuration)) },
    actions = actions.sortedBy { it.position }.map { SceneAction(it.deviceId, it.capabilityKey, RuleMapCodec.decode(it.parameters)) },
    enabled = rule.enabled
)
