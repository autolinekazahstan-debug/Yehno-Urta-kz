package kz.technoyurta.jarvishome.core.runtime

import kz.technoyurta.jarvishome.core.model.Automation

/** Domain-facing read contract used by the rule runtime. */
interface RuleStore {
    suspend fun getRule(ruleId: String): Automation?
}
