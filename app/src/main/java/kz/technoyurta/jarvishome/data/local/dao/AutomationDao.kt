package kz.technoyurta.jarvishome.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kz.technoyurta.jarvishome.data.local.entity.AutomationActionEntity
import kz.technoyurta.jarvishome.data.local.entity.AutomationConditionEntity
import kz.technoyurta.jarvishome.data.local.entity.AutomationRuleEntity
import kz.technoyurta.jarvishome.data.local.entity.AutomationRuleWithDetails
import kotlinx.coroutines.flow.Flow

@Dao
interface AutomationDao {
    @Transaction @Query("SELECT * FROM automation_rules ORDER BY name COLLATE NOCASE")
    fun observeRules(): Flow<List<AutomationRuleWithDetails>>

    @Transaction @Query("SELECT * FROM automation_rules WHERE id = :ruleId LIMIT 1")
    suspend fun getRule(ruleId: String): AutomationRuleWithDetails?

    @Transaction @Query("SELECT * FROM automation_rules WHERE enabled = 1 AND triggerType = :triggerType ORDER BY name COLLATE NOCASE")
    suspend fun getEnabledRulesByTrigger(triggerType: String): List<AutomationRuleWithDetails>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRule(rule: AutomationRuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConditions(conditions: List<AutomationConditionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActions(actions: List<AutomationActionEntity>)

    @Query("DELETE FROM automation_conditions WHERE ruleId = :ruleId")
    suspend fun deleteConditions(ruleId: String)

    @Query("DELETE FROM automation_actions WHERE ruleId = :ruleId")
    suspend fun deleteActions(ruleId: String)

    @Transaction
    suspend fun replaceRule(rule: AutomationRuleEntity, conditions: List<AutomationConditionEntity>, actions: List<AutomationActionEntity>) {
        upsertRule(rule)
        deleteConditions(rule.id)
        deleteActions(rule.id)
        if (conditions.isNotEmpty()) insertConditions(conditions)
        if (actions.isNotEmpty()) insertActions(actions)
    }

    @Query("UPDATE automation_rules SET enabled = :enabled WHERE id = :ruleId")
    suspend fun setEnabled(ruleId: String, enabled: Boolean)

    @Query("DELETE FROM automation_rules WHERE id = :ruleId")
    suspend fun deleteRule(ruleId: String)
}
