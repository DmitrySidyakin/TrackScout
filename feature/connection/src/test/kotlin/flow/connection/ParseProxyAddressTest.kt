package flow.connection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ParseProxyAddressTest {
    @Test
    fun `host and port fields`() {
        assertEquals("1.2.3.4" to 8080, parseProxyAddress("1.2.3.4", "8080"))
    }

    @Test
    fun `port pasted into host field`() {
        assertEquals("proxy.example.com" to 3128, parseProxyAddress("proxy.example.com:3128", ""))
    }

    @Test
    fun `full proxy url pasted into host field`() {
        assertEquals("1.2.3.4" to 1080, parseProxyAddress("socks5://user:pass@1.2.3.4:1080/", ""))
    }

    @Test
    fun `port field wins over port in host field`() {
        assertEquals("1.2.3.4" to 9050, parseProxyAddress("1.2.3.4:1080", "9050"))
    }

    @Test
    fun `bracketed ipv6 address`() {
        assertEquals("::1" to 1080, parseProxyAddress("[::1]:1080", ""))
    }

    @Test
    fun `missing or invalid port`() {
        assertNull(parseProxyAddress("1.2.3.4", ""))
        assertNull(parseProxyAddress("1.2.3.4", "0"))
        assertNull(parseProxyAddress("1.2.3.4", "70000"))
    }

    @Test
    fun `missing host`() {
        assertNull(parseProxyAddress("", "8080"))
    }
}
