package dev.backbench.server

import dev.backbench.server.net.LanAddresses
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LanAddressesTest {
    @Test
    fun parsesMacHardwarePorts() {
        val output =
            """
            Hardware Port: USB 10/100 LAN
            Device: en9
            Ethernet Address: 20:7b:d5:2a:00:e4

            Hardware Port: Wi-Fi
            Device: en0
            Ethernet Address: 14:7d:da:5c:ec:99

            VLAN Configurations
            ===================
            """.trimIndent()

        assertEquals(mapOf("en9" to "USB 10/100 LAN", "en0" to "Wi-Fi"), LanAddresses.parseHardwarePorts(output))
    }

    @Test
    fun skipsVirtualAdapters() {
        assertTrue(LanAddresses.isVirtualName("utun3", null))
        assertTrue(LanAddresses.isVirtualName("eth1", "Hyper-V Virtual Ethernet Adapter"))
    }
}
