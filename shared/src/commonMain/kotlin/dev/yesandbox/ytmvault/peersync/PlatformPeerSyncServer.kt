package dev.yesandbox.ytmvault.peersync

/**
 * Ephemeral LAN HTTP/1.1 server for Wi-Fi P2P vault manifest diff and range file transfer.
 */
expect class PlatformPeerSyncServer(
    handler: PeerSyncServerHandler,
) {
    val isRunning: Boolean
    val endpoint: PeerEndpoint?

    fun start(
        bindHost: String = "0.0.0.0",
        port: Int = 0,
    ): PeerEndpoint

    fun stop()
}
