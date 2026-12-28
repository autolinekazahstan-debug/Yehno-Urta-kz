package kz.technoyurta.jarvishome.core.runtime

import kz.technoyurta.jarvishome.core.model.Automation

/** Domain-facing rule access; the runtime does not depend on Room. */
interface RuleStore {
    suspend fun getRule(ruleId: String): Automation?
    suspend fun getEnabledRules(triggerType: String): List<Automation>
}
