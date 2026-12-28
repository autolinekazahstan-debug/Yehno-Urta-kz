package kz.technoyurta.jarvishome.core.runtime

import java.util.UUID
import kz.technoyurta.jarvishome.core.integration.CommandResult
import kz.technoyurta.jarvishome.core.model.Automation
import kz.technoyurta.jarvishome.core.model.CommandStatus
import kz.technoyurta.jarvishome.core.model.Device
import kz.technoyurta.jarvishome.core.model.DeviceCommand
import kotlinx.coroutines.CancellationException

fun interface RuleDeviceLookup { suspend fun findDevice(deviceId: String): Device? }
fun interface RuleConditionEvaluator { suspend fun evaluate(automation: Automation): ConditionEvaluation }

sealed interface ConditionEvaluation {
    data object Passed : ConditionEvaluation
    data class Rejected(val reason: String) : ConditionEvaluation
}

/** Unknown conditions fail closed until their evaluator is implemented. */
object EmptyOnlyConditionEvaluator : RuleConditionEvaluator {
    override suspend fun evaluate(automation: Automation): ConditionEvaluation =
        if (automation.conditions.isEmpty()) ConditionEvaluation.Passed
        else ConditionEvaluation.Rejected("This rule contains conditions that are not supported yet.")
}

sealed interface RuleExecutionResult {
    data class Completed(val executedActions: Int) : RuleExecutionResult
    data class Rejected(val reason: String) : RuleExecutionResult
    data class Failed(val reason: String, val failedActionIndex: Int) : RuleExecutionResult
    data object TimedOut : RuleExecutionResult
}

data class TriggeredRuleResult(val ruleId: String, val result: RuleExecutionResult)

class RuleEngine(
    private val rules: RuleStore,
    private val devices: RuleDeviceLookup,
    private val dispatcher: CommandDispatcher,
    private val conditions: RuleConditionEvaluator = EmptyOnlyConditionEvaluator,
    private val now: () -> Long = System::currentTimeMillis,
    private val commandId: () -> String = { UUID.randomUUID().toString() }
) {
    suspend fun runManually(ruleId: String): RuleExecutionResult {
        val rule = rules.getRule(ruleId) ?: return RuleExecutionResult.Rejected("Scenario was not found.")
        if (!rule.enabled) return RuleExecutionResult.Rejected("Scenario is disabled.")
        if (rule.trigger.type != MANUAL_TRIGGER) {
            return RuleExecutionResult.Rejected("This scenario is not configured for manual launch.")
        }
        return executeActions(rule)
    }

    /** Routes platform events to matching enabled rules; all actions use the same dispatcher. */
    suspend fun onTriggerEvent(event: TriggerEvent): List<TriggeredRuleResult> {
        val triggerType = when (event) {
            is TriggerEvent.PresenceChanged -> if (event.isHome) WIFI_HOME_TRIGGER else WIFI_AWAY_TRIGGER
            is TriggerEvent.SourceUnavailable -> return emptyList()
        }
        return rules.getEnabledRules(triggerType).map { rule ->
            TriggeredRuleResult(rule.id, executeActions(rule))
        }
    }

    private suspend fun executeActions(rule: Automation): RuleExecutionResult {
        if (!rule.enabled) return RuleExecutionResult.Rejected("Scenario is disabled.")
        if (rule.actions.isEmpty()) return RuleExecutionResult.Rejected("Scenario has no actions.")

        when (val check = conditions.evaluate(rule)) {
            is ConditionEvaluation.Rejected -> return RuleExecutionResult.Rejected(check.reason)
            ConditionEvaluation.Passed -> Unit
        }

        rule.actions.forEachIndexed { index, action ->
            val device = devices.findDevice(action.deviceId)
                ?: return RuleExecutionResult.Failed("A target device was not found.", index)
            val command = DeviceCommand(
                id = commandId(), deviceId = action.deviceId, capabilityKey = action.capabilityKey,
                parameters = action.parameters, createdAtEpochMs = now(), status = CommandStatus.PENDING
            )
            val result = try {
                dispatcher.execute(device, command)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                return RuleExecutionResult.Failed("The device adapter failed.", index)
            }
            when (result) {
                is CommandResult.Confirmed -> Unit
                is CommandResult.Rejected -> return RuleExecutionResult.Failed(result.reason, index)
                is CommandResult.Failed -> return RuleExecutionResult.Failed(result.reason, index)
                CommandResult.TimedOut -> return RuleExecutionResult.TimedOut
            }
        }
        return RuleExecutionResult.Completed(rule.actions.size)
    }

    companion object {
        const val MANUAL_TRIGGER = "manual"
        const val WIFI_HOME_TRIGGER = "wifi_home"
        const val WIFI_AWAY_TRIGGER = "wifi_away"
    }
}
