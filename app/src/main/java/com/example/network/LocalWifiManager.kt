package com.example.network

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import com.example.game.DiscoveredWifiRoom
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap

/**
 * Local Wi-Fi / Hotspot Multiplayer Transport & NSD Discovery Manager.
 * - Uses Android NsdManager (_dhonikhela._tcp.) for zero-config room discovery on local Wi-Fi/Hotspot.
 * - Uses reliable TCP sockets with newline-delimited JSON packets.
 * - Includes local IP display & manual IP join fallback in case Hotspot AP isolation blocks mDNS.
 */
class LocalWifiManager(private val context: Context) {

    companion object {
        const val SERVICE_TYPE = "_dhonikhela._tcp."
        const val DEFAULT_PORT = 45455
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val nsdManager: NsdManager? by lazy {
        runCatching { context.getSystemService(Context.NSD_SERVICE) as? NsdManager }.getOrNull()
    }
    private val wifiManager: WifiManager? by lazy {
        runCatching { context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager }.getOrNull()
    }

    private var multicastLock: WifiManager.MulticastLock? = null

    // Host internals
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var registeredServiceName: String? = null
    private val clientHandlers = ConcurrentHashMap<String, ClientConnection>()
    private var currentLobbyMeta: LobbyMeta = LobbyMeta("ধনী খেলার রুম", "হোস্ট", 1, false)

    // Discovery internals
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private val _discoveredRooms = MutableStateFlow<List<DiscoveredWifiRoom>>(emptyList())
    val discoveredRooms: StateFlow<List<DiscoveredWifiRoom>> = _discoveredRooms.asStateFlow()

    // Client internals
    private var clientSocket: Socket? = null
    private var clientWriter: BufferedWriter? = null
    private var clientReadJob: Job? = null

    // Callbacks wired by GameViewModel
    var onClientMessageReceived: ((ClientEnvelope, sendReply: (HostEnvelope) -> Unit) -> Unit)? = null
    var onClientDisconnected: ((String) -> Unit)? = null
    var onHostMessageReceived: ((HostEnvelope) -> Unit)? = null
    var onDisconnectedFromHost: ((String) -> Unit)? = null

    private data class LobbyMeta(
        val roomName: String,
        val hostName: String,
        val joinedCount: Int,
        val inGame: Boolean
    )

    private class ClientConnection(
        var clientId: String,
        val socket: Socket,
        val writer: BufferedWriter
    ) {
        fun send(envelope: HostEnvelope) {
            val json = WifiJson.hostEnvelopeAdapter.toJson(envelope)
            synchronized(writer) {
                writer.write(json)
                writer.newLine()
                writer.flush()
            }
        }

        fun close() {
            runCatching { socket.close() }
        }
    }

    private fun acquireMulticastLock() {
        runCatching {
            if (multicastLock == null) {
                multicastLock = wifiManager?.createMulticastLock("dhoni_khela_nsd")?.apply {
                    setReferenceCounted(false)
                }
            }
            if (multicastLock?.isHeld == false) {
                multicastLock?.acquire()
            }
        }
    }

    private fun releaseMulticastLock() {
        runCatching {
            if (multicastLock?.isHeld == true) {
                multicastLock?.release()
            }
        }
    }

    // -------------------------------------------------------------------------
    // Host Room Lifecycle
    // -------------------------------------------------------------------------

    fun startHosting(
        roomName: String,
        hostName: String,
        joinedCount: Int,
        onStarted: (ipAddress: String, port: Int) -> Unit,
        onError: (String) -> Unit
    ) {
        stopHosting()
        currentLobbyMeta = LobbyMeta(roomName, hostName, joinedCount, false)

        scope.launch {
            try {
                val ss = ServerSocket().apply {
                    reuseAddress = true
                    bind(InetSocketAddress(0))
                }
                serverSocket = ss
                val port = ss.localPort
                val localIp = resolveLocalIpv4Address()

                withContext(Dispatchers.Main) {
                    onStarted(localIp, port)
                }

                registerNsdService(port, currentLobbyMeta)

                acceptJob = scope.launch {
                    while (isActive && !ss.isClosed) {
                        val socket = try {
                            ss.accept()
                        } catch (_: Throwable) {
                            break
                        }
                        launchClientReader(socket)
                    }
                }
            } catch (t: Throwable) {
                withContext(Dispatchers.Main) {
                    onError("রুম তৈরি করা যায়নি: ${t.localizedMessage ?: "নেটওয়ার্ক ত্রুটি"}")
                }
            }
        }
    }

    fun updateHostedMetadata(roomName: String, hostName: String, joinedCount: Int, inGame: Boolean) {
        val port = serverSocket?.localPort ?: return
        val newMeta = LobbyMeta(roomName, hostName, joinedCount, inGame)
        if (newMeta == currentLobbyMeta) return
        currentLobbyMeta = newMeta
        // Re-register NSD metadata cleanly so discovering clients see fresh seat count & status
        scope.launch {
            unregisterNsdService()
            delay(150)
            if (serverSocket?.isClosed == false) {
                registerNsdService(port, newMeta)
            }
        }
    }

    private fun launchClientReader(socket: Socket) {
        scope.launch {
            var boundClientId: String? = null
            try {
                socket.tcpNoDelay = true
                val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
                val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))
                val tempKey = "pending_${System.nanoTime()}"
                val conn = ClientConnection(tempKey, socket, writer)

                while (isActive && !socket.isClosed) {
                    val line = reader.readLine() ?: break
                    if (line.isBlank()) continue
                    val env = runCatching { WifiJson.clientEnvelopeAdapter.fromJson(line) }.getOrNull() ?: continue
                    if (boundClientId == null) {
                        boundClientId = env.clientId
                        conn.clientId = env.clientId
                        clientHandlers[env.clientId]?.close()
                        clientHandlers[env.clientId] = conn
                    }
                    withContext(Dispatchers.Main) {
                        onClientMessageReceived?.invoke(env) { reply ->
                            scope.launch {
                                runCatching { conn.send(reply) }
                            }
                        }
                    }
                }
            } catch (_: Throwable) {
                // Socket closed or timed out
            } finally {
                val cid = boundClientId
                if (cid != null) {
                    clientHandlers.remove(cid)
                    withContext(Dispatchers.Main) {
                        onClientDisconnected?.invoke(cid)
                    }
                }
                runCatching { socket.close() }
            }
        }
    }

    fun broadcastToAllClients(envelope: HostEnvelope) {
        val snapshot = clientHandlers.values.toList()
        if (snapshot.isEmpty()) return
        scope.launch {
            snapshot.forEach { conn ->
                runCatching { conn.send(envelope) }.onFailure {
                    conn.close()
                    clientHandlers.remove(conn.clientId)
                    withContext(Dispatchers.Main) {
                        onClientDisconnected?.invoke(conn.clientId)
                    }
                }
            }
        }
    }

    fun stopHosting() {
        acceptJob?.cancel()
        acceptJob = null
        unregisterNsdService()
        clientHandlers.values.forEach { it.close() }
        clientHandlers.clear()
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    private fun registerNsdService(port: Int, meta: LobbyMeta) {
        val manager = nsdManager ?: return
        acquireMulticastLock()
        runCatching {
            val safeName = "DhoniKhela_${meta.roomName.take(18)}"
            val serviceInfo = NsdServiceInfo().apply {
                serviceName = safeName
                serviceType = SERVICE_TYPE
                setPort(port)
                setAttribute("room", meta.roomName.take(28))
                setAttribute("host", meta.hostName.take(20))
                setAttribute("count", meta.joinedCount.toString())
                setAttribute("ingame", if (meta.inGame) "1" else "0")
            }
            val listener = object : NsdManager.RegistrationListener {
                override fun onServiceRegistered(info: NsdServiceInfo) {
                    registeredServiceName = info.serviceName
                }
                override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
                override fun onServiceUnregistered(arg0: NsdServiceInfo) {}
                override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
            }
            registrationListener = listener
            manager.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    private fun unregisterNsdService() {
        val manager = nsdManager
        val listener = registrationListener
        registrationListener = null
        registeredServiceName = null
        if (manager != null && listener != null) {
            runCatching { manager.unregisterService(listener) }
        }
        releaseMulticastLock()
    }

    // -------------------------------------------------------------------------
    // Local Room Discovery (NSD / mDNS)
    // -------------------------------------------------------------------------

    fun startDiscovery() {
        stopDiscovery()
        _discoveredRooms.value = emptyList()
        val manager = nsdManager ?: return
        acquireMulticastLock()

        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {}
            override fun onServiceFound(service: NsdServiceInfo) {
                if (service.serviceType != SERVICE_TYPE && !service.serviceType.contains("_dhonikhela")) return
                if (service.serviceName == registeredServiceName) return
                resolveFoundService(manager, service)
            }
            override fun onServiceLost(service: NsdServiceInfo) {
                _discoveredRooms.value = _discoveredRooms.value.filterNot { it.serviceName == service.serviceName }
            }
            override fun onDiscoveryStopped(serviceType: String) {}
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                runCatching { manager.stopServiceDiscovery(this) }
            }
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                runCatching { manager.stopServiceDiscovery(this) }
            }
        }
        discoveryListener = listener
        runCatching {
            manager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    private fun resolveFoundService(manager: NsdManager, service: NsdServiceInfo) {
        runCatching {
            @Suppress("DEPRECATION")
            manager.resolveService(service, object : NsdManager.ResolveListener {
                override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
                override fun onServiceResolved(resolved: NsdServiceInfo) {
                    val hostAddr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        resolved.hostAddresses.firstOrNull { it is Inet4Address }?.hostAddress
                            ?: resolved.hostAddresses.firstOrNull()?.hostAddress
                    } else {
                        @Suppress("DEPRECATION")
                        resolved.host?.hostAddress
                    } ?: return

                    val attrs = resolved.attributes
                    val roomName = attrs["room"]?.toString(Charsets.UTF_8)
                        ?: resolved.serviceName.removePrefix("DhoniKhela_")
                    val hostName = attrs["host"]?.toString(Charsets.UTF_8) ?: "হোস্ট"
                    val count = attrs["count"]?.toString(Charsets.UTF_8)?.toIntOrNull() ?: 1
                    val inGame = attrs["ingame"]?.toString(Charsets.UTF_8) == "1"

                    val room = DiscoveredWifiRoom(
                        serviceName = resolved.serviceName,
                        roomName = roomName,
                        hostName = hostName,
                        hostAddress = hostAddr,
                        port = resolved.port,
                        joinedPlayers = count,
                        maxPlayers = 6,
                        inGame = inGame
                    )
                    val existing = _discoveredRooms.value.filterNot {
                        it.serviceName == room.serviceName || (it.hostAddress == room.hostAddress && it.port == room.port)
                    }
                    _discoveredRooms.value = existing + room
                }
            })
        }
    }

    fun stopDiscovery() {
        val manager = nsdManager
        val listener = discoveryListener
        discoveryListener = null
        if (manager != null && listener != null) {
            runCatching { manager.stopServiceDiscovery(listener) }
        }
        releaseMulticastLock()
    }

    // -------------------------------------------------------------------------
    // Client Connection
    // -------------------------------------------------------------------------

    fun connectToHost(
        hostAddress: String,
        port: Int,
        joinEnvelope: ClientEnvelope,
        onError: (String) -> Unit
    ) {
        disconnectFromHost()
        clientReadJob = scope.launch {
            try {
                val socket = Socket()
                socket.connect(InetSocketAddress(hostAddress.trim(), port), 5000)
                socket.tcpNoDelay = true
                clientSocket = socket
                val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
                val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))
                clientWriter = writer

                // Send join handshake immediately
                val json = WifiJson.clientEnvelopeAdapter.toJson(joinEnvelope)
                synchronized(writer) {
                    writer.write(json)
                    writer.newLine()
                    writer.flush()
                }

                while (isActive && !socket.isClosed) {
                    val line = reader.readLine() ?: break
                    if (line.isBlank()) continue
                    val env = runCatching { WifiJson.hostEnvelopeAdapter.fromJson(line) }.getOrNull() ?: continue
                    withContext(Dispatchers.Main) {
                        onHostMessageReceived?.invoke(env)
                    }
                }
                if (isActive) {
                    withContext(Dispatchers.Main) {
                        onDisconnectedFromHost?.invoke("হোস্টের সাথে সংযোগ বিচ্ছিন্ন হয়েছে।")
                    }
                }
            } catch (t: Throwable) {
                if (isActive) {
                    withContext(Dispatchers.Main) {
                        onError("সংযোগ ব্যর্থ: ${t.localizedMessage ?: "হোস্ট পাওয়া যায়নি"}")
                    }
                }
            } finally {
                runCatching { clientSocket?.close() }
                clientSocket = null
                clientWriter = null
            }
        }
    }

    fun sendToHost(envelope: ClientEnvelope) {
        val writer = clientWriter ?: return
        scope.launch {
            runCatching {
                val json = WifiJson.clientEnvelopeAdapter.toJson(envelope)
                synchronized(writer) {
                    writer.write(json)
                    writer.newLine()
                    writer.flush()
                }
            }.onFailure {
                withContext(Dispatchers.Main) {
                    onDisconnectedFromHost?.invoke("হোস্টে বার্তা পাঠানো যায়নি।")
                }
            }
        }
    }

    fun disconnectFromHost() {
        clientReadJob?.cancel()
        clientReadJob = null
        runCatching { clientSocket?.close() }
        clientSocket = null
        clientWriter = null
    }

    fun shutdown() {
        stopDiscovery()
        stopHosting()
        disconnectFromHost()
        scope.cancel()
    }

    private fun resolveLocalIpv4Address(): String {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            val candidates = interfaces
                .filter { it.isUp && !it.isLoopback }
                .flatMap { it.inetAddresses.toList() }
                .filterIsInstance<Inet4Address>()
                .filter { !it.isLoopbackAddress }
            // Prefer 192.168.* (Wi-Fi / Android Hotspot) or 10.* / 172.*
            candidates.firstOrNull { it.hostAddress?.startsWith("192.168.") == true }?.hostAddress
                ?: candidates.firstOrNull()?.hostAddress
                ?: "192.168.43.1"
        }.getOrDefault("192.168.43.1")
    }
}
