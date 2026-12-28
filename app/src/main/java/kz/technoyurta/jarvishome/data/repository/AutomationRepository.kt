package kz.technoyurta.jarvishome.data.repository

import kz.technoyurta.jarvishome.core.model.Automation
import kz.technoyurta.jarvishome.core.runtime.RuleStore
import kz.technoyurta.jarvishome.data.local.dao.AutomationDao
import kz.technoyurta.jarvishome.data.mapper.toActionEntities
import kz.technoyurta.jarvishome.data.mapper.toConditionEntities
import kz.technoyurta.jarvishome.data.mapper.toDomain
import kz.technoyurta.jarvishome.data.mapper.toRuleEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface AutomationRepository : RuleStore {
    fun observeRules(): Flow<List<Automation>>
    suspend fun save(rule: Automation, createdAtEpochMs: Long = 0L)
    suspend fun setEnabled(ruleId: String, enabled: Boolean)
    suspend fun delete(ruleId: String)
}

class LocalAutomationRepository(private val dao: AutomationDao) : AutomationRepository {
    override fun observeRules(): Flow<List<Automation>> = dao.observeRules().map { it.map { row -> row.toDomain() } }
    override suspend fun getRule(ruleId: String): Automation? = dao.getRule(ruleId)?.toDomain()
    override suspend fun getEnabledRules(triggerType: String): List<Automation> =
        dao.getEnabledRulesByTrigger(triggerType).map { it.toDomain() }

    override suspend fun save(rule: Automation, createdAtEpochMs: Long) {
        dao.replaceRule(rule.toRuleEntity(createdAtEpochMs), rule.toConditionEntities(), rule.toActionEntities())
    }
    override suspend fun setEnabled(ruleId: String, enabled: Boolean) = dao.setEnabled(ruleId, enabled)
    override suspend fun delete(ruleId: String) = dao.deleteRule(ruleId)
}
