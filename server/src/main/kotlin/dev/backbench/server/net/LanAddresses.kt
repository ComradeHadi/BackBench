package dev.backbench.server.net

import dev.backbench.core.host.HostAddress
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.concurrent.TimeUnit

/**
 * Finds the addresses students can reach: site-local IPv4 addresses on interfaces that are up,
 * not loopback and not virtual (Docker, VPN, VirtualBox and similar adapters are skipped).
 */
object LanAddresses {
    private val VIRTUAL_NAMES =
        listOf(
            "docker",
            "veth",
            "br-",
            "virbr",
            "vbox",
            "vmnet",
            "vnic",
            "utun",
            "tun",
            "tap",
            "wg",
            "zt",
            "tailscale",
            "awdl",
            "llw",
            "anpi",
            "gif",
            "stf",
            "bridge",
            "ham",
            "hyper-v",
            "vethernet",
            "wsl",
        )
    private val PREFERRED_NAMES = listOf("en0", "wlan", "wlp", "wi-fi", "wifi", "eth0", "en")

    /** Usable addresses, the most likely Wi-Fi address first. */
    fun discover(): List<HostAddress> = NetworkInterface
        .getNetworkInterfaces()
        .toList()
        .filter { it.isUp && !it.isLoopback && !it.isVirtual && !isVirtualName(it.name, it.displayName) }
        .flatMap { network ->
            network.inetAddresses
                .toList()
                .filterIsInstance<Inet4Address>()
                .filter { it.isSiteLocalAddress }
                .map {
                    val name = macPortNames[network.name] ?: network.displayName ?: network.name
                    HostAddress(network.name, name, it.hostAddress)
                }
        }.sortedWith(compareBy({ preference(it.interfaceName) }, { it.ip }))

    /** Whether an interface name looks like a virtual adapter. */
    fun isVirtualName(name: String, displayName: String?): Boolean {
        val lower = "$name ${displayName.orEmpty()}".lowercase()
        return VIRTUAL_NAMES.any {
            lower.startsWith(it) || lower.contains(" $it") || lower.contains("virtual") ||
                lower.contains("vpn")
        }
    }

    /**
     * macOS reports interfaces only as "en0"; `networksetup` knows them as "Wi-Fi", "Ethernet" and so on.
     * Empty on other systems or when the tool is unavailable.
     */
    private val macPortNames: Map<String, String> by lazy {
        if (!System.getProperty("os.name").orEmpty().startsWith("Mac")) return@lazy emptyMap()
        runCatching {
            val process = ProcessBuilder("networksetup", "-listallhardwareports").redirectErrorStream(true).start()
            val output = process.inputStream.bufferedReader().use { it.readText() }
            process.waitFor(PORT_LIST_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            parseHardwarePorts(output)
        }.getOrDefault(emptyMap())
    }

    private const val PORT_LIST_TIMEOUT_SECONDS = 2L

    /** Maps device names to port names in the output of `networksetup -listallhardwareports`. */
    fun parseHardwarePorts(output: String): Map<String, String> {
        val ports = mutableMapOf<String, String>()
        var port: String? = null
        output.lineSequence().map(String::trim).forEach { line ->
            when {
                line.startsWith("Hardware Port:") -> port = line.substringAfter(':').trim()
                line.startsWith("Device:") -> port?.let { ports[line.substringAfter(':').trim()] = it }
            }
        }
        return ports
    }

    private fun preference(name: String): Int = PREFERRED_NAMES
        .indexOfFirst { name.lowercase().startsWith(it) }
        .let { if (it < 0) PREFERRED_NAMES.size else it }
}
