package kz.technoyurta.jarvishome

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeAssistantAddressValidatorTest {
    @Test fun acceptsLocalHttpAddresses() {
        assertTrue(HomeAssistantAddressValidator.isValid("http://homeassistant.local:8123"))
        assertTrue(HomeAssistantAddressValidator.isValid("http://192.168.1.20:8123"))
        assertTrue(HomeAssistantAddressValidator.isValid("http://10.0.0.5:8123"))
        assertTrue(HomeAssistantAddressValidator.isValid("http://172.20.0.2:8123"))
    }

    @Test fun acceptsHttpsAddresses() {
        assertTrue(HomeAssistantAddressValidator.isValid("https://ha.example.com"))
    }

    @Test fun rejectsInsecureRemoteHttp() {
        assertFalse(HomeAssistantAddressValidator.isValid("http://ha.example.com"))
        assertFalse(HomeAssistantAddressValidator.isValid("http://8.8.8.8:8123"))
    }

    @Test fun rejectsMalformedOrUnsafeAddresses() {
        assertFalse(HomeAssistantAddressValidator.isValid(""))
        assertFalse(HomeAssistantAddressValidator.isValid("homeassistant.local:8123"))
        assertFalse(HomeAssistantAddressValidator.isValid("ftp://homeassistant.local"))
        assertFalse(HomeAssistantAddressValidator.isValid("http://user:pass@192.168.1.20"))
        assertFalse(HomeAssistantAddressValidator.isValid("http://ha.local/path?token=secret"))
        assertFalse(HomeAssistantAddressValidator.isValid("http://10.999.1.1:8123"))
        assertFalse(HomeAssistantAddressValidator.isValid("http://172.40.0.2:8123"))
    }
}
