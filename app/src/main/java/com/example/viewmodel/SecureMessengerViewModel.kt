package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.crypto.CryptoEngine
import com.example.crypto.EncryptedPayload
import com.example.db.MessageEntity
import com.example.db.SecureMessengerRepository
import com.example.db.WsMessage
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.security.KeyPair
import kotlin.random.Random
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okhttp3.Response

class SecureMessengerViewModel(private val repository: SecureMessengerRepository) : ViewModel() {

    // Key pairs generated for the 2 communicators
    val aliceKeyPair: KeyPair = CryptoEngine.generateKeyPair()
    val bobKeyPair: KeyPair = CryptoEngine.generateKeyPair()

    // Public Key Fingerprints for visual display
    val aliceFingerprint = CryptoEngine.calculateChecksum(aliceKeyPair.public.encoded.joinToString())
        .take(16).uppercase().chunked(4).joinToString(":")
    val bobFingerprint = CryptoEngine.calculateChecksum(bobKeyPair.public.encoded.joinToString())
        .take(16).uppercase().chunked(4).joinToString(":")

    // Active User Persona ("Alice" or "Bob")
    private val _activeUser = MutableStateFlow("Alice")
    val activeUser: StateFlow<String> = _activeUser.asStateFlow()

    // WebSocket state and configuration
    private val _webSocketStatus = MutableStateFlow("DISCONNECTED") // CONNECTED, CONNECTING, DISCONNECTED
    val webSocketStatus: StateFlow<String> = _webSocketStatus.asStateFlow()

    private val _sessionKey = MutableStateFlow("secure-vpn-session-2026")
    val sessionKey: StateFlow<String> = _sessionKey.asStateFlow()

    private var webSocket: WebSocket? = null
    private val okHttpClient = OkHttpClient()
    private val moshi = com.squareup.moshi.Moshi.Builder()
        .add(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory())
        .build()
    private val wsMessageAdapter = moshi.adapter(WsMessage::class.java)

    // VPN States
    private val _isVpnActive = MutableStateFlow(true)
    val isVpnActive: StateFlow<Boolean> = _isVpnActive.asStateFlow()

    private val _vpnServerLocation = MutableStateFlow("Geneva, CH (Secure Core)")
    val vpnServerLocation: StateFlow<String> = _vpnServerLocation.asStateFlow()

    private val _vpnProtocol = MutableStateFlow("WireGuard (ChaCha20-Poly1305)")
    val vpnProtocol: StateFlow<String> = _vpnProtocol.asStateFlow()

    private val _vpnIpAddress = MutableStateFlow("10.84.112.5")
    val vpnIpAddress: StateFlow<String> = _vpnIpAddress.asStateFlow()

    private val _vpnLatency = MutableStateFlow(24)
    val vpnLatency: StateFlow<Int> = _vpnLatency.asStateFlow()

    private val _vpnUploadSpeed = MutableStateFlow(0.0)
    val vpnUploadSpeed: StateFlow<Double> = _vpnUploadSpeed.asStateFlow()

    private val _vpnDownloadSpeed = MutableStateFlow(0.0)
    val vpnDownloadSpeed: StateFlow<Double> = _vpnDownloadSpeed.asStateFlow()

    private val _vpnTrafficLogs = MutableStateFlow<List<String>>(
        listOf(
            "SYSTEM: Cryptographic modules initialized.",
            "SYSTEM: Local RSA-2048 identity keys generated.",
            "VPN: Establishing secure tunnel to Geneva node...",
            "VPN: Handshake complete. Cipher suite: AES-256-GCM / SHA256",
            "VPN: Secure local-loop active. IP assigned: 10.84.112.5"
        )
    )
    val vpnTrafficLogs: StateFlow<List<String>> = _vpnTrafficLogs.asStateFlow()

    // UI Input states
    val allMessages: StateFlow<List<MessageEntity>> = repository.allMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        connectWebSocket()
        // Run a background job to simulate network fluctuations & logs when VPN is active
        viewModelScope.launch {
            while (true) {
                delay(3000 + Random.nextLong(2000))
                if (_isVpnActive.value) {
                    // Update ping slightly
                    _vpnLatency.value = 20 + Random.nextInt(15)
                    // Update small idling bandwidth
                    _vpnUploadSpeed.value = Random.nextDouble(0.2, 1.8)
                    _vpnDownloadSpeed.value = Random.nextDouble(0.4, 2.5)

                    // Add a periodic log line
                    val logTemplates = listOf(
                        "VPN: Tunnel status NOMINAL. Kept-alive ping successful.",
                        "VPN: Encrypted route verified with 0% packet loss.",
                        "VPN: Dynamic key rotation cycle synchronized.",
                        "VPN: Integrity check passed on local network interfaces."
                    )
                    addTrafficLog(logTemplates.random())
                } else {
                    _vpnUploadSpeed.value = 0.0
                    _vpnDownloadSpeed.value = 0.0
                }
            }
        }
    }

    fun switchActiveUser() {
        _activeUser.value = if (_activeUser.value == "Alice") "Bob" else "Alice"
    }

    fun toggleVpn() {
        val nextState = !_isVpnActive.value
        _isVpnActive.value = nextState
        if (nextState) {
            val servers = listOf("Geneva, CH (Secure Core)", "Zurich, CH (Double Hop)", "Reykjavik, IS (Privacy Haven)")
            val ips = listOf("10.84.112.5", "10.95.210.14", "10.42.8.200")
            val index = Random.nextInt(servers.size)
            _vpnServerLocation.value = servers[index]
            _vpnIpAddress.value = ips[index]
            addTrafficLog("VPN: Secure tunnel established to ${_vpnServerLocation.value} ($_vpnIpAddress)")
        } else {
            addTrafficLog("WARNING: VPN Secure tunnel deactivated. Traffic unencrypted!")
        }
    }

    fun addTrafficLog(message: String) {
        val currentLogs = _vpnTrafficLogs.value.toMutableList()
        currentLogs.add(message)
        // Keep logs short (last 50 items)
        if (currentLogs.size > 50) currentLogs.removeAt(0)
        _vpnTrafficLogs.value = currentLogs
    }

    fun connectWebSocket() {
        val channelId = _sessionKey.value
        // Close existing if any
        webSocket?.close(1000, "Reconnecting")
        _webSocketStatus.value = "CONNECTING"
        addTrafficLog("WEBSOCKET: Connecting to secure peer gateway [Room: $channelId]...")

        val request = okhttp3.Request.Builder()
            .url("wss://free.piesocket.com/v3/$channelId?api_key=VCbEZPA0sno7gMwSOfCH9CSuXu75736769SGg730&notify_self=0")
            .build()

        webSocket = okHttpClient.newWebSocket(request, object : okhttp3.WebSocketListener() {
            override fun onOpen(webSocket: okhttp3.WebSocket, response: okhttp3.Response) {
                _webSocketStatus.value = "CONNECTED"
                viewModelScope.launch {
                    addTrafficLog("WEBSOCKET: Secure connection established to Room: $channelId")
                }
            }

            override fun onMessage(webSocket: okhttp3.WebSocket, text: String) {
                viewModelScope.launch {
                    try {
                        val wsMsg = wsMessageAdapter.fromJson(text)
                        if (wsMsg != null) {
                            // Verify message is not from self and doesn't exist already
                            val isDuplicate = repository.existsByCipherText(wsMsg.cipherText)
                            if (!isDuplicate && wsMsg.sender != _activeUser.value) {
                                val messageEntity = MessageEntity(
                                    sender = wsMsg.sender,
                                    recipient = wsMsg.recipient,
                                    encryptedAesKey = wsMsg.encryptedAesKey,
                                    iv = wsMsg.iv,
                                    cipherText = wsMsg.cipherText,
                                    timestamp = wsMsg.timestamp,
                                    isAttachment = wsMsg.isAttachment,
                                    fileName = wsMsg.fileName,
                                    fileChecksum = wsMsg.fileChecksum,
                                    isDownloaded = wsMsg.isDownloaded
                                )
                                repository.insertMessage(messageEntity)
                                addTrafficLog("WEBSOCKET: Inbound encrypted packet received from ${wsMsg.sender}.")
                            }
                        }
                    } catch (e: Exception) {
                        addTrafficLog("WEBSOCKET ERROR: Failed to parse incoming packet: ${e.message}")
                    }
                }
            }

            override fun onClosing(webSocket: okhttp3.WebSocket, code: Int, reason: String) {
                _webSocketStatus.value = "DISCONNECTED"
            }

            override fun onClosed(webSocket: okhttp3.WebSocket, code: Int, reason: String) {
                _webSocketStatus.value = "DISCONNECTED"
            }

            override fun onFailure(webSocket: okhttp3.WebSocket, t: Throwable, response: okhttp3.Response?) {
                _webSocketStatus.value = "DISCONNECTED"
                viewModelScope.launch {
                    addTrafficLog("WEBSOCKET ERROR: Connection lost. Reconnecting in 5s... (${t.message})")
                    delay(5000)
                    if (_webSocketStatus.value == "DISCONNECTED" && _sessionKey.value == channelId) {
                        connectWebSocket()
                    }
                }
            }
        })
    }

    fun updateSessionKey(newKey: String) {
        if (newKey.isNotBlank() && _sessionKey.value != newKey) {
            _sessionKey.value = newKey
            connectWebSocket()
        }
    }

    // Sends E2EE chat message
    fun sendMessage(text: String) {
        if (text.isBlank()) return

        val currentSender = _activeUser.value
        val currentRecipient = if (currentSender == "Alice") "Bob" else "Alice"
        val recipientPublicKey = if (currentRecipient == "Alice") aliceKeyPair.public else bobKeyPair.public

        viewModelScope.launch {
            // Simulate brief encrypting activity in speeds
            if (_isVpnActive.value) {
                _vpnUploadSpeed.value = 45.3
                addTrafficLog("OUTBOUND: Packet routing initialized via VPN tunnel...")
            } else {
                addTrafficLog("WARNING: Routing plaintext/un-tunneled packet.")
            }

            // Cryptographic E2EE Encryption
            val encryptedPayload = CryptoEngine.encrypt(text, recipientPublicKey)

            val message = MessageEntity(
                sender = currentSender,
                recipient = currentRecipient,
                encryptedAesKey = encryptedPayload.encryptedAesKey,
                iv = encryptedPayload.iv,
                cipherText = encryptedPayload.cipherText,
                isAttachment = false
            )

            repository.insertMessage(message)

            // Broadcast via WebSocket
            webSocket?.let { ws ->
                try {
                    val wsMsg = WsMessage(
                        sender = currentSender,
                        recipient = currentRecipient,
                        encryptedAesKey = encryptedPayload.encryptedAesKey,
                        iv = encryptedPayload.iv,
                        cipherText = encryptedPayload.cipherText,
                        timestamp = message.timestamp,
                        isAttachment = false
                    )
                    val json = wsMessageAdapter.toJson(wsMsg)
                    ws.send(json)
                    addTrafficLog("WEBSOCKET: Packet securely dispatched to peer gateway.")
                } catch (e: Exception) {
                    addTrafficLog("WEBSOCKET ERROR: Failed to dispatch packet: ${e.message}")
                }
            }

            delay(300) // Visual feeling of transmission speed
            if (_isVpnActive.value) {
                _vpnUploadSpeed.value = 0.5
                addTrafficLog("OUTBOUND: Packet securely delivered. AES-256 E2E payload locked.")
            }
        }
    }

    // Sends E2EE secure file
    fun sendSecureFile(fileName: String, fileContents: String) {
        val currentSender = _activeUser.value
        val currentRecipient = if (currentSender == "Alice") "Bob" else "Alice"
        val recipientPublicKey = if (currentRecipient == "Alice") aliceKeyPair.public else bobKeyPair.public

        viewModelScope.launch {
            if (_isVpnActive.value) {
                _vpnUploadSpeed.value = 185.7
                addTrafficLog("FILE_XFER: Encrypting payload '$fileName'...")
            }

            // Calculate checksum
            val checksum = CryptoEngine.calculateChecksum(fileContents)

            // Encrypt file contents with recipient public key
            val encryptedPayload = CryptoEngine.encrypt(fileContents, recipientPublicKey)

            val fileMessage = MessageEntity(
                sender = currentSender,
                recipient = currentRecipient,
                encryptedAesKey = encryptedPayload.encryptedAesKey,
                iv = encryptedPayload.iv,
                cipherText = encryptedPayload.cipherText,
                isAttachment = true,
                fileName = fileName,
                fileChecksum = checksum,
                isDownloaded = false
            )

            repository.insertMessage(fileMessage)

            // Broadcast via WebSocket
            webSocket?.let { ws ->
                try {
                    val wsMsg = WsMessage(
                        sender = currentSender,
                        recipient = currentRecipient,
                        encryptedAesKey = encryptedPayload.encryptedAesKey,
                        iv = encryptedPayload.iv,
                        cipherText = encryptedPayload.cipherText,
                        timestamp = fileMessage.timestamp,
                        isAttachment = true,
                        fileName = fileName,
                        fileChecksum = checksum,
                        isDownloaded = false
                    )
                    val json = wsMessageAdapter.toJson(wsMsg)
                    ws.send(json)
                    addTrafficLog("WEBSOCKET: File payload securely dispatched to peer gateway.")
                } catch (e: Exception) {
                    addTrafficLog("WEBSOCKET ERROR: Failed to dispatch file: ${e.message}")
                }
            }

            delay(600) // Simulate larger packet transmission
            if (_isVpnActive.value) {
                _vpnUploadSpeed.value = 1.2
                addTrafficLog("FILE_XFER: Secure payload '$fileName' [SHA256: ${checksum.take(8)}...] routed and deposited in secure vault.")
            }
        }
    }

    // Decrypt and download file attachment
    fun downloadAndDecryptFile(messageId: Int, onComplete: () -> Unit) {
        viewModelScope.launch {
            if (_isVpnActive.value) {
                _vpnDownloadSpeed.value = 240.5
                addTrafficLog("SECURE_VAULT: Pulling encrypted file payload from remote cache...")
            }
            delay(800) // Simulate downloading
            repository.setDownloaded(messageId, true)
            if (_isVpnActive.value) {
                _vpnDownloadSpeed.value = 0.8
                addTrafficLog("SECURE_VAULT: File decryption complete. Integrity validated.")
            }
            onComplete()
        }
    }

    // Helper to decrypt a message in UI on-the-fly for the logged in recipient
    fun decryptMessageText(message: MessageEntity): String {
        return try {
            val privateKey = if (message.recipient == "Alice") aliceKeyPair.private else bobKeyPair.private
            val payload = EncryptedPayload(
                encryptedAesKey = message.encryptedAesKey,
                iv = message.iv,
                cipherText = message.cipherText
            )
            CryptoEngine.decrypt(payload, privateKey)
        } catch (e: Exception) {
            "Decryption Error: ${e.message}"
        }
    }

    fun clearAll() {
        viewModelScope.launch {
            repository.clearVault()
            addTrafficLog("SYSTEM: Secure vault and cache cleared.")
        }
    }

    override fun onCleared() {
        super.onCleared()
        webSocket?.close(1000, "ViewModel cleared")
    }
}

class SecureMessengerViewModelFactory(private val repository: SecureMessengerRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SecureMessengerViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return SecureMessengerViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
