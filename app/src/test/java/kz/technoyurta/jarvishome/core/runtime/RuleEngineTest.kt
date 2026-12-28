package kz.technoyurta.jarvishome.core.runtime

import kz.technoyurta.jarvishome.core.integration.CommandResult
import kz.technoyurta.jarvishome.core.integration.ConnectionResult
import kz.technoyurta.jarvishome.core.integration.DiscoveredDevice
import kz.technoyurta.jarvishome.core.integration.IntegrationAdapter
import kz.technoyurta.jarvishome.core.model.Automation
import kz.technoyurta.jarvishome.core.model.AutomationCondition
import kz.technoyurta.jarvishome.core.model.AutomationTrigger
import kz.technoyurta.jarvishome.core.model.CapabilityKind
import kz.technoyurta.jarvishome.core.model.ConnectionStatus
import kz.technoyurta.jarvishome.core.model.ControlStatus
import kz.technoyurta.jarvishome.core.model.Device
import kz.technoyurta.jarvishome.core.model.DeviceCapability
import kz.technoyurta.jarvishome.core.model.DeviceCommand
import kz.technoyurta.jarvishome.core.model.DeviceState
import kz.technoyurta.jarvishome.core.model.SceneAction
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleEngineTest {
    @Test fun manualRuleRunsActionsThroughCommandDispatcher() = runBlocking {
        val adapter = FakeAdapter()
        val engine = engine(rule(), adapter, device())

        val result = engine.runManually("scene-night")

        assertEquals(RuleExecutionResult.Completed(1), result)
        assertEquals(1, adapter.executeCount)
    }

    @Test fun disabledRuleCannotRun() = runBlocking {
        val adapter = FakeAdapter()
        val engine = engine(rule(enabled = false), adapter, device())

        val result = engine.runManually("scene-night")

        assertTrue(result is RuleExecutionResult.Rejected)
        assertEquals(0, adapter.executeCount)
    }

    @Test fun unsupportedConditionsFailClosed() = runBlocking {
        val adapter = FakeAdapter()
        val engine = engine(
            rule(conditions = listOf(AutomationCondition("unknown"))),
            adapter,
            device()
        )

        val result = engine.runManually("scene-night")

        assertTrue(result is RuleExecutionResult.Rejected)
        assertEquals(0, adapter.executeCount)
    }

    @Test fun missingDeviceStopsRuleWithoutCallingAdapter() = runBlocking {
        val adapter = FakeAdapter()
        val engine = engine(rule(), adapter, null)

        val result = engine.runManually("scene-night")

        assertTrue(result is RuleExecutionResult.Failed)
        assertEquals(0, adapter.executeCount)
    }

    @Test fun offlineDeviceIsRejectedBySharedCommandPolicy() = runBlocking {
        val adapter = FakeAdapter()
        val engine = engine(rule(), adapter, device(ConnectionStatus.OFFLINE))

        val result = engine.runManually("scene-night")

        assertTrue(result is RuleExecutionResult.Failed)
        assertEquals(0, adapter.executeCount)
    }

    @Test fun homePresenceRunsOnlyWifiHomeRules() = runBlocking {
        val adapter = FakeAdapter()
        val homeRule = rule(triggerType = RuleEngine.WIFI_HOME_TRIGGER)
        val engine = engine(homeRule, adapter, device())

        val results = engine.onTriggerEvent(TriggerEvent.PresenceChanged(isHome = true))

        assertEquals(1, results.size)
        assertEquals(homeRule.id, results.single().ruleId)
        assertEquals(RuleExecutionResult.Completed(1), results.single().result)
        assertEquals(1, adapter.executeCount)
    }

    @Test fun awayPresenceDoesNotRunHomeRule() = runBlocking {
        val adapter = FakeAdapter()
        val homeRule = rule(triggerType = RuleEngine.WIFI_HOME_TRIGGER)
        val engine = engine(homeRule, adapter, device())

        val results = engine.onTriggerEvent(TriggerEvent.PresenceChanged(isHome = false))

        assertTrue(results.isEmpty())
        assertEquals(0, adapter.executeCount)
    }

    @Test fun initialAwaySnapshotDoesNotFireAwayAutomation() = runBlocking {
        val adapter = FakeAdapter()
        val awayRule = rule(triggerType = RuleEngine.WIFI_AWAY_TRIGGER)
        val engine = engine(awayRule, adapter, device())

        val results = engine.onTriggerEvent(TriggerEvent.PresenceInitialized(isHome = false))

        assertTrue(results.isEmpty())
        assertEquals(0, adapter.executeCount)
    }

    @Test fun awayPresenceRunsWifiAwayRule() = runBlocking {
        val adapter = FakeAdapter()
        val awayRule = rule(triggerType = RuleEngine.WIFI_AWAY_TRIGGER)
        val engine = engine(awayRule, adapter, device())

        val results = engine.onTriggerEvent(TriggerEvent.PresenceChanged(isHome = false))

        assertEquals(1, results.size)
        assertEquals(RuleExecutionResult.Completed(1), results.single().result)
        assertEquals(1, adapter.executeCount)
    }

    @Test fun wifiRuleCanBeTestedManuallyWithoutChangingItsTrigger() = runBlocking {
        val adapter = FakeAdapter()
        val engine = engine(rule(triggerType = RuleEngine.WIFI_HOME_TRIGGER), adapter, device())

        val result = engine.runManually("scene-night")

        assertEquals(RuleExecutionResult.Completed(1), result)
        assertEquals(1, adapter.executeCount)
    }

    @Test fun unavailableTriggerSourceNeverRunsRules() = runBlocking {
        val adapter = FakeAdapter()
        val engine = engine(rule(triggerType = RuleEngine.WIFI_HOME_TRIGGER), adapter, device())

        val results = engine.onTriggerEvent(
            TriggerEvent.SourceUnavailable("wifi_presence", "Permission denied")
        )

        assertTrue(results.isEmpty())
        assertEquals(0, adapter.executeCount)
    }

    @Test fun triggerRuntimeCollectsEventsAndRoutesThemToEngine() = runBlocking {
        val adapter = FakeAdapter()
        val engine = engine(rule(triggerType = RuleEngine.WIFI_HOME_TRIGGER), adapter, device())
        val source = object : TriggerSource {
            override val id = "fake_presence"
            override fun events() = flowOf(TriggerEvent.PresenceChanged(isHome = true))
        }

        TriggerRuntime(engine, listOf(source)).run()

        assertEquals(1, adapter.executeCount)
    }

    @Test fun triggerRuntimeForwardsInitialPresenceSnapshotToObserver() = runBlocking {
        val adapter = FakeAdapter()
        val engine = engine(rule(triggerType = RuleEngine.WIFI_HOME_TRIGGER), adapter, device())
        val observed = mutableListOf<TriggerEvent>()
        val source = object : TriggerSource {
            override val id = "fake_presence"
            override fun events() = flowOf(TriggerEvent.PresenceInitialized(isHome = false))
        }

        TriggerRuntime(engine, listOf(source), onEvent = { observed += it }).run()

        assertEquals(listOf(TriggerEvent.PresenceInitialized(isHome = false)), observed)
        assertEquals(0, adapter.executeCount)
    }

    private fun rule(
        enabled: Boolean = true,
        conditions: List<AutomationCondition> = emptyList(),
        triggerType: String = RuleEngine.MANUAL_TRIGGER
    ) = Automation(
        id = "scene-night",
        name = "Night",
        trigger = AutomationTrigger(triggerType),
        conditions = conditions,
        actions = listOf(SceneAction("lamp-1", "power", mapOf("value" to "off"))),
        enabled = enabled
    )

    private fun device(connection: ConnectionStatus = ConnectionStatus.CONNECTED) = Device(
        id = "lamp-1",
        name = "Test lamp",
        integrationId = "fake",
        connectionStatus = connection,
        controlStatus = ControlStatus.CONTROLLABLE,
        capabilities = listOf(DeviceCapability("power", CapabilityKind.POWER, "Power"))
    )

    private fun engine(rule: Automation, adapter: FakeAdapter, device: Device?) = RuleEngine(
        rules = object : RuleStore {
            override suspend fun getRule(ruleId: String) = rule.takeIf { it.id == ruleId }
            override suspend fun getEnabledRules(triggerType: String) =
                listOf(rule).filter { it.enabled && it.trigger.type == triggerType }
        },
        devices = RuleDeviceLookup { deviceId -> device?.takeIf { it.id == deviceId } },
        dispatcher = CommandDispatcher(IntegrationRegistry(listOf(adapter))),
        now = { 100L },
        commandId = { "test-command" }
    )

    private class FakeAdapter : IntegrationAdapter {
        override val id = "fake"
        override val displayName = "Fake adapter"
        var executeCount = 0
        override suspend fun discover() = emptyList<DiscoveredDevice>()
        override suspend fun connect(device: DiscoveredDevice) = ConnectionResult.Connected(device.stableId)
        override suspend fun getCapabilities(deviceId: String) = emptyList<DeviceCapability>()
        override suspend fun getState(deviceId: String): DeviceState? = null
        override suspend fun execute(command: DeviceCommand): CommandResult {
            executeCount += 1
            return CommandResult.Confirmed()
        }
        override suspend fun disconnect(deviceId: String) = Unit
    }
}
