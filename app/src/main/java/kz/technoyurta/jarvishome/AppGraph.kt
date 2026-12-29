package kz.technoyurta.jarvishome

import android.content.Context
import kz.technoyurta.jarvishome.core.runtime.CommandDispatcher
import kz.technoyurta.jarvishome.core.runtime.IntegrationRegistry
import kz.technoyurta.jarvishome.core.runtime.RuleDeviceLookup
import kz.technoyurta.jarvishome.core.runtime.RuleEngine
import kz.technoyurta.jarvishome.data.local.database.JarvisDatabase
import kz.technoyurta.jarvishome.data.platform.network.NsdDiscoveryScanner
import kz.technoyurta.jarvishome.data.platform.network.SsdpDiscoveryScanner
import kz.technoyurta.jarvishome.data.repository.LocalAutomationRepository
import kz.technoyurta.jarvishome.data.repository.LocalDeviceRepository

/** One process-wide composition root shared by the UI and foreground runtime. */
class AppGraph(context: Context) {
    private val database = JarvisDatabase.getInstance(context)
    val discoveryScanner = NsdDiscoveryScanner(context.applicationContext)
    val ssdpScanner = SsdpDiscoveryScanner(context.applicationContext)
    val automationRepository = LocalAutomationRepository(database.automationDao())
    val deviceRepository = LocalDeviceRepository(database.deviceDao())
    val ruleEngine = RuleEngine(
        rules = automationRepository,
        devices = RuleDeviceLookup { deviceId -> deviceRepository.getDevice(deviceId) },
        dispatcher = CommandDispatcher(IntegrationRegistry())
    )
}
