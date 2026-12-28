package kz.technoyurta.jarvishome.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "automation_rules")
data class AutomationRuleEntity(
    @PrimaryKey val id: String,
    val name: String,
    val enabled: Boolean,
    val triggerType: String,
    val triggerConfiguration: String,
    val createdAtEpochMs: Long
)

@Entity(tableName = "automation_conditions", primaryKeys = ["ruleId", "position"],
    foreignKeys = [ForeignKey(entity = AutomationRuleEntity::class, parentColumns = ["id"], childColumns = ["ruleId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("ruleId")])
data class AutomationConditionEntity(val ruleId: String, val position: Int, val type: String, val configuration: String)

@Entity(tableName = "automation_actions", primaryKeys = ["ruleId", "position"],
    foreignKeys = [ForeignKey(entity = AutomationRuleEntity::class, parentColumns = ["id"], childColumns = ["ruleId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("ruleId"), Index("deviceId")])
data class AutomationActionEntity(val ruleId: String, val position: Int, val deviceId: String, val capabilityKey: String, val parameters: String)

data class AutomationRuleWithDetails(
    @Embedded val rule: AutomationRuleEntity,
    @Relation(parentColumn = "id", entityColumn = "ruleId") val conditions: List<AutomationConditionEntity>,
    @Relation(parentColumn = "id", entityColumn = "ruleId") val actions: List<AutomationActionEntity>
)
