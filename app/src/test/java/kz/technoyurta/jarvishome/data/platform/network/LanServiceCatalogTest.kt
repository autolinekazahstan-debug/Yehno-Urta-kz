package kz.technoyurta.jarvishome.data.platform.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class LanServiceCatalogTest {
    @Test fun identityIsCaseInsensitiveAndTrimsWhitespace() {
        assertEquals(
            LanServiceCatalog.identity("_HTTP._TCP.", "Living Room TV"),
            LanServiceCatalog.identity(" _http._tcp. ", " living room tv ")
        )
    }

    @Test fun differentServiceTypesRemainDistinct() {
        assertNotEquals(
            LanServiceCatalog.identity("_http._tcp.", "device"),
            LanServiceCatalog.identity("_mqtt._tcp.", "device")
        )
    }

    @Test fun distinctKeepsOneRecordPerNormalizedIdentity() {
        val services = listOf(
            DiscoveredLanService("TV", "_http._tcp.", "192.168.1.20", 80),
            DiscoveredLanService("tv", "_HTTP._TCP.", "192.168.1.20", 80),
            DiscoveredLanService("Broker", "_mqtt._tcp.", "192.168.1.5", 1883)
        )
        val result = LanServiceCatalog.distinct(services)
        assertEquals(2, result.size)
        assertEquals(setOf("tv", "broker"), result.map { it.serviceName.lowercase() }.toSet())
    }
}
