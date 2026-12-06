package dev.backbench.server.net

import dev.backbench.core.host.HostAddress
import dev.backbench.core.host.HostNetwork
import dev.backbench.core.host.HostNetworkControl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** [HostNetworkControl] backed by [LanAddresses] and the embedded server's port. */
class HostNetworkService(
    preferredInterface: String?,
    private val discover: () -> List<HostAddress> = LanAddresses::discover,
) : HostNetworkControl {
    private var preferred = preferredInterface
    private val mutableNetwork = MutableStateFlow(HostNetwork())

    override val network: StateFlow<HostNetwork> = mutableNetwork.asStateFlow()

    init {
        refresh()
    }

    override fun refresh() {
        val addresses = discover()
        mutableNetwork.update { current ->
            current.copy(
                addresses = addresses,
                selected =
                addresses.firstOrNull { it.ip == preferred || it.interfaceName == preferred }
                    ?: addresses.firstOrNull(),
            )
        }
    }

    override fun select(ip: String) {
        preferred = ip
        mutableNetwork.update { current ->
            current.copy(
                selected =
                current.addresses.firstOrNull { it.ip == ip } ?: current.selected,
            )
        }
    }

    /** Records the bound port, or the reason the server could not start. */
    fun serverStarted(port: Int?, error: String? = null) = mutableNetwork.update { it.copy(port = port, error = error) }
}
