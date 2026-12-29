package kz.technoyurta.jarvishome.data.platform.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SsdpResponseParserTest {
    @Test fun parsesStandardUpnpResponseCaseInsensitively() {
        val response = """HTTP/1.1 200 OK
CACHE-CONTROL: max-age=1800
LOCATION: http://192.168.1.12:1400/xml/device_description.xml
ST: urn:schemas-upnp-org:device:MediaRenderer:1
USN: uuid:device-123::urn:schemas-upnp-org:device:MediaRenderer:1
SERVER: Linux/5.4 UPnP/1.0
"""
        val parsed = SsdpResponseParser.parse(response, "192.168.1.12")
        assertNotNull(parsed)
        assertEquals("192.168.1.12", parsed?.sourceAddress)
        assertEquals("urn:schemas-upnp-org:device:MediaRenderer:1", parsed?.searchTarget)
        assertEquals("uuid:device-123::urn:schemas-upnp-org:device:MediaRenderer:1", parsed?.uniqueServiceName)
        assertEquals("http://192.168.1.12:1400/xml/device_description.xml", parsed?.location)
    }

    @Test fun ignoresNonResponsePackets() {
        assertNull(SsdpResponseParser.parse("M-SEARCH * HTTP/1.1\r\nST: ssdp:all", "192.168.1.2"))
        assertNull(SsdpResponseParser.parse("HTTP/1.1 200 OK\r\nSERVER: demo", "192.168.1.2"))
    }
}
