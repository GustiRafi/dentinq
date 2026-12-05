package com.gustirafi.dentiq.relay

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.PowerManager
import android.util.Log
import com.gustirafi.dentiq.audio.PaymentAnnouncer
import com.gustirafi.dentiq.data.AppPreferencesRepository
import com.gustirafi.dentiq.data.BranchChannel
import com.gustirafi.dentiq.data.BranchRouter
import com.gustirafi.dentiq.data.DeliveryStatus
import com.gustirafi.dentiq.data.PaymentEvent
import com.gustirafi.dentiq.data.RelayConfig
import com.gustirafi.dentiq.data.RelayConnectionState
import com.gustirafi.dentiq.data.TransactionHistoryStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import org.eclipse.paho.client.mqttv3.IMqttActionListener
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken
import org.eclipse.paho.client.mqttv3.IMqttToken
import org.eclipse.paho.client.mqttv3.MqttAsyncClient
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended
import org.eclipse.paho.client.mqttv3.MqttConnectOptions
import org.eclipse.paho.client.mqttv3.MqttMessage
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.util.UUID

class MqttRelayManager(
    context: Context,
    private val prefsRepo: AppPreferencesRepository,
    private val historyStore: TransactionHistoryStore,
    private val announcer: PaymentAnnouncer
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val connectMutex = Mutex()
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val powerManager =
        context.getSystemService(Context.POWER_SERVICE) as PowerManager
    private val publishWakeLock: PowerManager.WakeLock by lazy {
        powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "dentinq:RelayPublishWakeLock").apply {
            setReferenceCounted(false)
        }
    }

    private val _connectionState =
        MutableStateFlow<RelayConnectionState>(RelayConnectionState.Disconnected)
    val connectionState: StateFlow<RelayConnectionState> = _connectionState.asStateFlow()

    private val _connectedSpeakers = MutableStateFlow<Map<String, String>>(emptyMap())
    val connectedSpeakers: StateFlow<Map<String, String>> = _connectedSpeakers.asStateFlow()

    private val _branchSpeakers = MutableStateFlow<Map<String, Map<String, String>>>(emptyMap())
    val branchSpeakers: StateFlow<Map<String, Map<String, String>>> = _branchSpeakers.asStateFlow()

    private val _pairingRevokedEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val pairingRevokedEvents: SharedFlow<Unit> = _pairingRevokedEvents.asSharedFlow()

    private var client: MqttAsyncClient? = null
    private var activeConfig: RelayConfig? = null
    private var activeClientId: String? = null
    private var shouldSubscribe: Boolean = false
    private var isDesiredConnected: Boolean = false
    private val pendingOutbound = ArrayDeque<PaymentEvent>()
    private val recentInboundIds = LinkedHashMap<String, Long>()
    private var networkCallbackRegistered = false
    private var presenceHeartbeatJob: Job? = null

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            if (isDesiredConnected && _connectionState.value !is RelayConnectionState.Connected) {
                scope.launch {
                    delay(500)
                    connectInternal(shouldSubscribe, forceReconnect = false)
                }
            }
        }
    }

    fun start(subscribeToPayments: Boolean) {
        shouldSubscribe = subscribeToPayments
        isDesiredConnected = true
        registerNetworkCallback()
        scope.launch {
            connectInternal(subscribeToPayments, forceReconnect = false)
        }
    }

    fun restartIfRunning(subscribeToPayments: Boolean) {
        shouldSubscribe = subscribeToPayments
        isDesiredConnected = true
        registerNetworkCallback()
        scope.launch {
            disconnectInternal(clearDesired = false)
            connectInternal(subscribeToPayments, forceReconnect = true)
        }
    }

    fun stop() {
        isDesiredConnected = false
        unregisterNetworkCallback()
        scope.launch {
            disconnectInternal(clearDesired = true)
        }
    }

    suspend fun revokePairing(oldConfig: RelayConfig) = withContext(Dispatchers.IO) {
        if (!oldConfig.isPaired) return@withContext
        revokeTarget(oldConfig.roomId, oldConfig.pin)
    }

    suspend fun revokeBranchPairing(branch: BranchChannel) = withContext(Dispatchers.IO) {
        if (!branch.isPaired) return@withContext
        revokeTarget(branch.roomId, branch.pin)
    }

    private suspend fun revokeTarget(roomId: String, pin: String) {
        connectMutex.withLock {
            val currentClient = client
            if (currentClient != null && currentClient.isConnected) {
                val envelope = runCatching {
                    val plain = JSONObject().apply {
                        put("action", ACTION_REVOKE)
                        put("ts", System.currentTimeMillis())
                    }.toString()
                    PayloadCrypto.encrypt(
                        plainJson = plain,
                        roomId = roomId,
                        pin = pin,
                        purpose = PayloadCrypto.PURPOSE_CONTROL
                    )
                }.getOrNull() ?: return@withLock

                val targetControlTopic = controlTopic(roomId, pin)
                withTimeoutOrNull(1500L) {
                    suspendCancellableCoroutine<Unit> { cont ->
                        val msg = MqttMessage(envelope.toByteArray(StandardCharsets.UTF_8)).apply {
                            qos = 1
                            isRetained = true
                        }
                        runCatching {
                            currentClient.publish(targetControlTopic, msg, null, object : IMqttActionListener {
                                override fun onSuccess(asyncActionToken: IMqttToken?) {
                                    Log.d(TAG, "Published REVOKE to $targetControlTopic")
                                    if (cont.isActive) cont.resume(Unit)
                                }

                                override fun onFailure(asyncActionToken: IMqttToken?, exception: Throwable?) {
                                    Log.w(TAG, "Failed to publish REVOKE", exception)
                                    if (cont.isActive) cont.resume(Unit)
                                }
                            })
                        }.onFailure {
                            if (cont.isActive) cont.resume(Unit)
                        }
                    }
                }
            } else {
                Log.w(TAG, "Skipped REVOKE publish: MQTT client not connected")
            }
        }
    }

    fun revokeBranchAndRefresh(branch: BranchChannel) {
        scope.launch {
            revokeBranchPairing(branch)
            refreshBranchSubscriptions()
        }
    }

    fun refreshBranchSubscriptions() {
        scope.launch {
            val currentClient = client
            val activeIds = prefsRepo.branchChannels.value.mapTo(HashSet()) { it.id }
            _branchSpeakers.value = _branchSpeakers.value.filterKeys { it in activeIds }
            if (!shouldSubscribe && currentClient != null && currentClient.isConnected) {
                subscribeAllBranchPresence(currentClient)
            }
        }
    }

    fun publishPaymentToBranch(event: PaymentEvent, branch: BranchChannel) {
        runCatching { publishWakeLock.acquire(15_000L) }
        scope.launch {
            try {
                if (!branch.isPaired) return@launch
                val tagged = event.copy(branchName = branch.name)
                if (_connectionState.value !is RelayConnectionState.Connected) {
                    connectInternal(subscribeToPayments = false, forceReconnect = false)
                }
                sendEventToTarget(tagged, branch.roomId, branch.pin)
            } finally {
                runCatching { if (publishWakeLock.isHeld) publishWakeLock.release() }
            }
        }
    }

    fun publishPayment(event: PaymentEvent) {
        runCatching { publishWakeLock.acquire(15_000L) }
        scope.launch {
            try {
                val config = prefsRepo.relayConfig.value
                val matchedBranches = BranchRouter.resolveTargetBranches(event, prefsRepo.branchChannels.value)

                if (matchedBranches.isEmpty() && !config.isPaired) {
                    historyStore.updateDeliveryStatus(event.eventId, DeliveryStatus.FAILED)
                    return@launch
                }

                if (_connectionState.value !is RelayConnectionState.Connected) {
                    enqueueOutbound(event)
                    connectInternal(subscribeToPayments = false, forceReconnect = false)
                    return@launch
                }

                if (matchedBranches.isNotEmpty()) {
                    val tagged = event.copy(branchName = matchedBranches.joinToString(", ") { it.name })
                    var anyOnlineSpeaker = false
                    matchedBranches.forEach { branch ->
                        if (!_branchSpeakers.value[branch.id].isNullOrEmpty()) {
                            anyOnlineSpeaker = true
                        }
                        sendEventToTarget(tagged, branch.roomId, branch.pin)
                    }
                    // Automatic offline fallback: if all target branch speakers are offline, announce locally on Owner phone
                    if (!anyOnlineSpeaker && !config.playLocalSoundInListenerMode && !event.isSimulation) {
                        announcer.enqueuePayment(tagged)
                    }
                } else {
                    sendEventToTarget(event, config.roomId, config.pin)
                }
            } finally {
                runCatching { if (publishWakeLock.isHeld) publishWakeLock.release() }
            }
        }
    }

    private suspend fun connectInternal(subscribeToPayments: Boolean, forceReconnect: Boolean) {
        connectMutex.withLock {
            val config = prefsRepo.relayConfig.value
            if (!config.isPaired) {
                _connectionState.value = RelayConnectionState.Disconnected
                return@withLock
            }

            val currentClient = client
            if (!forceReconnect && currentClient != null && currentClient.isConnected && activeConfig == config) {
                _connectionState.value = RelayConnectionState.Connected
                if (subscribeToPayments) {
                    subscribeTopic(currentClient, paymentTopic(config))
                    subscribeTopic(currentClient, controlTopic(config))
                    publishSpeakerPresence(currentClient, config, activeClientId, online = true)
                    startSpeakerPresenceHeartbeat(currentClient, config, activeClientId)
                } else {
                    subscribeTopic(currentClient, presenceWildcardTopic(config))
                    subscribeAllBranchPresence(currentClient)
                    requestSpeakerPresence(currentClient, config.roomId, config.pin)
                }
                flushPendingOutbound(config)
                return@withLock
            }

            cleanupClientOnly(publishOfflinePresence = true)
            _connectedSpeakers.value = emptyMap()
            _branchSpeakers.value = emptyMap()
            _connectionState.value = RelayConnectionState.Connecting

            val uri = config.brokerUri()
            val rolePrefix = if (subscribeToPayments) "spk" else "lst"
            val clientId = "paysound_${rolePrefix}_${UUID.randomUUID().toString().take(10)}"

            try {
                val newClient = MqttAsyncClient(uri, clientId, MemoryPersistence())
                newClient.setCallback(object : MqttCallbackExtended {
                    override fun connectComplete(reconnect: Boolean, serverURI: String?) {
                        if (client !== newClient) return
                        Log.d(TAG, "MQTT connected (reconnect=$reconnect) to $serverURI")
                        _connectionState.value = RelayConnectionState.Connected
                        if (shouldSubscribe) {
                            subscribeTopic(newClient, paymentTopic(config))
                            subscribeTopic(newClient, controlTopic(config))
                            publishSpeakerPresence(newClient, config, clientId, online = true)
                            startSpeakerPresenceHeartbeat(newClient, config, clientId)
                        } else {
                            _connectedSpeakers.value = emptyMap()
                            _branchSpeakers.value = emptyMap()
                            subscribeTopic(newClient, presenceWildcardTopic(config))
                            subscribeAllBranchPresence(newClient)
                            requestSpeakerPresence(newClient, config.roomId, config.pin)
                        }
                        scope.launch { flushPendingOutbound(config) }
                    }

                    override fun connectionLost(cause: Throwable?) {
                        if (client !== newClient) return
                        Log.w(TAG, "MQTT connection lost", cause)
                        presenceHeartbeatJob?.cancel()
                        presenceHeartbeatJob = null
                        _connectedSpeakers.value = emptyMap()
                        _branchSpeakers.value = emptyMap()
                        if (isDesiredConnected) {
                            _connectionState.value = RelayConnectionState.Connecting
                        } else {
                            _connectionState.value = RelayConnectionState.Disconnected
                        }
                    }

                    override fun messageArrived(topic: String?, message: MqttMessage?) {
                        if (client !== newClient || topic == null || message == null) return
                        val prefix = presencePrefix(config)
                        when {
                            shouldSubscribe && topic == controlTopic(config) -> {
                                handleControlMessage(message.payload, config)
                            }
                            topic.startsWith(prefix) -> {
                                val speakerId = topic.removePrefix(prefix)
                                handlePresenceMessage(speakerId, message.payload, config)
                            }
                            shouldSubscribe && topic == paymentTopic(config) -> {
                                handleIncomingMessage(message.payload, config)
                            }
                            !shouldSubscribe -> {
                                val matchedBranch = prefsRepo.branchChannels.value.find { branch ->
                                    branch.isPaired && topic.startsWith(presencePrefix(branch.roomId, branch.pin))
                                }
                                if (matchedBranch != null) {
                                    val speakerId = topic.removePrefix(presencePrefix(matchedBranch.roomId, matchedBranch.pin))
                                    handleBranchPresenceMessage(matchedBranch, speakerId, message.payload)
                                }
                            }
                        }
                    }

                    override fun deliveryComplete(token: IMqttDeliveryToken?) {}
                })

                val options = MqttConnectOptions().apply {
                    isCleanSession = true
                    isAutomaticReconnect = true
                    connectionTimeout = 15
                    keepAliveInterval = 30
                    if (subscribeToPayments) {
                        // LWT clears speaker's retained presence if speaker drops offline unexpectedly
                        setWill(presenceTopic(config, clientId), ByteArray(0), 1, true)
                    }
                    if (config.useCustomBroker && config.username.isNotBlank()) {
                        userName = config.username
                        password = config.password.toCharArray()
                    }
                }

                client = newClient
                activeConfig = config
                activeClientId = clientId

                newClient.connect(options, null, object : IMqttActionListener {
                    override fun onSuccess(asyncActionToken: IMqttToken?) {
                        if (client !== newClient) return
                        _connectionState.value = RelayConnectionState.Connected
                    }

                    override fun onFailure(asyncActionToken: IMqttToken?, exception: Throwable?) {
                        if (client !== newClient) return
                        val msg = formatConnectError(exception)
                        Log.e(TAG, "MQTT connect failed: $msg", exception)
                        _connectionState.value = RelayConnectionState.Error(msg)
                    }
                })
            } catch (t: Throwable) {
                val msg = formatConnectError(t)
                Log.e(TAG, "MQTT setup exception", t)
                _connectionState.value = RelayConnectionState.Error(msg)
            }
        }
    }

    private fun formatConnectError(t: Throwable?): String {
        val root = generateSequence(t) { it.cause }.lastOrNull() ?: t
        return when (root) {
            is java.net.UnknownHostException ->
                "Tidak dapat menghubungi ${root.message ?: "server"}. Periksa koneksi internet."
            is java.net.SocketTimeoutException ->
                "Koneksi timeout. Periksa jaringan internet lalu coba lagi."
            is java.net.ConnectException ->
                "Koneksi ditolak oleh broker. Periksa jaringan atau konfigurasi broker."
            is javax.net.ssl.SSLException ->
                "Gagal handshake TLS/SSL dengan broker."
            else -> {
                val raw = root?.localizedMessage?.takeIf {
                    it.isNotBlank() && !it.equals("MqttException", ignoreCase = true)
                }
                raw ?: t?.message?.takeIf {
                    it.isNotBlank() && !it.equals("MqttException", ignoreCase = true)
                } ?: "Gagal terhubung ke relay. Periksa internet lalu coba lagi."
            }
        }
    }

    private fun subscribeTopic(mqttClient: MqttAsyncClient, topic: String) {
        runCatching {
            mqttClient.subscribe(topic, 1, null, object : IMqttActionListener {
                override fun onSuccess(asyncActionToken: IMqttToken?) {
                    Log.d(TAG, "Subscribed to $topic")
                }

                override fun onFailure(asyncActionToken: IMqttToken?, exception: Throwable?) {
                    Log.e(TAG, "Subscribe failed on $topic", exception)
                }
            })
        }
    }

    private fun publishSpeakerPresence(
        mqttClient: MqttAsyncClient,
        config: RelayConfig,
        speakerClientId: String?,
        online: Boolean
    ) {
        if (speakerClientId.isNullOrBlank()) return
        runCatching {
            val payload = if (online) {
                val plain = JSONObject().apply {
                    put("deviceName", config.deviceName)
                    put("ts", System.currentTimeMillis())
                }.toString()
                PayloadCrypto.encrypt(
                    plainJson = plain,
                    roomId = config.roomId,
                    pin = config.pin,
                    purpose = PayloadCrypto.PURPOSE_PRESENCE
                ).toByteArray(StandardCharsets.UTF_8)
            } else {
                ByteArray(0)
            }
            val msg = MqttMessage(payload).apply {
                qos = 1
                isRetained = true
            }
            mqttClient.publish(presenceTopic(config, speakerClientId), msg)
        }
    }

    private fun handlePresenceMessage(speakerId: String, payloadBytes: ByteArray, config: RelayConfig) {
        if (speakerId.isBlank()) return
        val updated = _connectedSpeakers.value.toMutableMap()
        if (payloadBytes.isEmpty()) {
            updated.remove(speakerId)
            _connectedSpeakers.value = updated
            return
        }
        val name = runCatching {
            val decrypted = PayloadCrypto.decrypt(
                envelopeJson = String(payloadBytes, StandardCharsets.UTF_8),
                roomId = config.roomId,
                pin = config.pin,
                purpose = PayloadCrypto.PURPOSE_PRESENCE
            )
            JSONObject(decrypted)
                .optString("deviceName", "Speaker")
                .ifBlank { "Speaker" }
        }.getOrNull() ?: return // Reject unauthenticated or forged presence payloads
        updated[speakerId] = name
        _connectedSpeakers.value = updated
    }

    private fun handleControlMessage(payloadBytes: ByteArray, config: RelayConfig) {
        if (payloadBytes.isEmpty()) return
        runCatching {
            val envelope = String(payloadBytes, StandardCharsets.UTF_8)
            val decrypted = PayloadCrypto.decrypt(
                envelopeJson = envelope,
                roomId = config.roomId,
                pin = config.pin,
                purpose = PayloadCrypto.PURPOSE_CONTROL
            )
            val action = JSONObject(decrypted).optString("action", "")
            when (action) {
                ACTION_REVOKE -> {
                    Log.i(TAG, "Pairing revoked by listener for room ${config.roomId}")
                    prefsRepo.clearPairing()
                    _pairingRevokedEvents.tryEmit(Unit)
                }
                ACTION_PING -> {
                    val currentClient = client
                    if (currentClient != null && currentClient.isConnected) {
                        publishSpeakerPresence(currentClient, config, activeClientId, online = true)
                    }
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "Failed to process control payload: ${err.message}")
        }
    }

    private fun handleIncomingMessage(payloadBytes: ByteArray, config: RelayConfig) {
        runCatching {
            val envelope = String(payloadBytes, StandardCharsets.UTF_8)
            val decrypted = PayloadCrypto.decrypt(envelope, config.roomId, config.pin)
            val event = PaymentEvent.fromJson(JSONObject(decrypted))

            val now = System.currentTimeMillis()
            if (now - event.timestamp > MAX_MESSAGE_AGE_MS) {
                Log.w(TAG, "Ignoring stale payment event ${event.eventId}")
                return
            }

            synchronized(recentInboundIds) {
                val it = recentInboundIds.entries.iterator()
                while (it.hasNext()) {
                    if (now - it.next().value > MAX_MESSAGE_AGE_MS) it.remove()
                }
                if (recentInboundIds.containsKey(event.eventId)) {
                    return
                }
                recentInboundIds[event.eventId] = now
            }

            val remoteEvent = event.copy(deliveryStatus = DeliveryStatus.RECEIVED_REMOTE)
            if (!remoteEvent.isSimulation) {
                historyStore.add(remoteEvent)
            }
            announcer.enqueuePayment(remoteEvent)
        }.onFailure { err ->
            Log.w(TAG, "Failed to process incoming relay payload: ${err.message}")
        }
    }

    private fun subscribeAllBranchPresence(mqttClient: MqttAsyncClient) {
        prefsRepo.branchChannels.value
            .filter { it.enabled && it.isPaired }
            .forEach { branch ->
                subscribeTopic(mqttClient, presenceWildcardTopic(branch.roomId, branch.pin))
                requestSpeakerPresence(mqttClient, branch.roomId, branch.pin)
            }
    }

    private fun startSpeakerPresenceHeartbeat(
        mqttClient: MqttAsyncClient,
        config: RelayConfig,
        speakerClientId: String?
    ) {
        presenceHeartbeatJob?.cancel()
        if (speakerClientId.isNullOrBlank()) return
        presenceHeartbeatJob = scope.launch {
            // Re-publish shortly after connect to win any late LWT race from a prior session
            delay(2_000L)
            while (isActive && client === mqttClient && mqttClient.isConnected && shouldSubscribe) {
                publishSpeakerPresence(mqttClient, config, speakerClientId, online = true)
                delay(PRESENCE_HEARTBEAT_INTERVAL_MS)
            }
        }
    }

    private fun requestSpeakerPresence(mqttClient: MqttAsyncClient, roomId: String, pin: String) {
        if (roomId.isBlank() || pin.isBlank()) return
        runCatching {
            val plain = JSONObject().apply {
                put("action", ACTION_PING)
                put("ts", System.currentTimeMillis())
            }.toString()
            val envelope = PayloadCrypto.encrypt(
                plainJson = plain,
                roomId = roomId,
                pin = pin,
                purpose = PayloadCrypto.PURPOSE_CONTROL
            )
            val msg = MqttMessage(envelope.toByteArray(StandardCharsets.UTF_8)).apply {
                qos = 0
                isRetained = false
            }
            mqttClient.publish(controlTopic(roomId, pin), msg)
        }.onFailure { err ->
            Log.w(TAG, "Failed to request speaker presence", err)
        }
    }

    private fun handleBranchPresenceMessage(branch: BranchChannel, speakerId: String, payloadBytes: ByteArray) {
        if (speakerId.isBlank()) return
        val currentAll = _branchSpeakers.value.toMutableMap()
        val branchMap = (currentAll[branch.id] ?: emptyMap()).toMutableMap()
        if (payloadBytes.isEmpty()) {
            branchMap.remove(speakerId)
            if (branchMap.isEmpty()) currentAll.remove(branch.id) else currentAll[branch.id] = branchMap
            _branchSpeakers.value = currentAll
            return
        }
        val name = runCatching {
            val decrypted = PayloadCrypto.decrypt(
                envelopeJson = String(payloadBytes, StandardCharsets.UTF_8),
                roomId = branch.roomId,
                pin = branch.pin,
                purpose = PayloadCrypto.PURPOSE_PRESENCE
            )
            JSONObject(decrypted)
                .optString("deviceName", "Speaker")
                .ifBlank { "Speaker" }
        }.getOrNull() ?: return
        branchMap[speakerId] = name
        currentAll[branch.id] = branchMap
        _branchSpeakers.value = currentAll
    }

    private fun sendEventToTarget(event: PaymentEvent, roomId: String, pin: String) {
        val mqttClient = client
        if (mqttClient == null || !mqttClient.isConnected) {
            enqueueOutbound(event)
            return
        }

        runCatching {
            val payloadJson = event.toJson().toString()
            val encrypted = PayloadCrypto.encrypt(payloadJson, roomId, pin)
            val message = MqttMessage(encrypted.toByteArray(StandardCharsets.UTF_8)).apply {
                qos = 1
                isRetained = false
            }
            mqttClient.publish(paymentTopic(roomId, pin), message, null, object : IMqttActionListener {
                override fun onSuccess(asyncActionToken: IMqttToken?) {
                    historyStore.updateDeliveryStatus(event.eventId, DeliveryStatus.SENT)
                }

                override fun onFailure(asyncActionToken: IMqttToken?, exception: Throwable?) {
                    historyStore.updateDeliveryStatus(event.eventId, DeliveryStatus.FAILED)
                }
            })
        }.onFailure {
            historyStore.updateDeliveryStatus(event.eventId, DeliveryStatus.FAILED)
        }
    }

    private fun enqueueOutbound(event: PaymentEvent) {
        synchronized(pendingOutbound) {
            if (pendingOutbound.size >= MAX_PENDING_OUTBOUND) {
                pendingOutbound.removeFirst()
            }
            pendingOutbound.addLast(event)
        }
    }

    private fun flushPendingOutbound(config: RelayConfig) {
        val toSend = synchronized(pendingOutbound) {
            val list = pendingOutbound.toList()
            pendingOutbound.clear()
            list
        }
        toSend.forEach { ev ->
            val branches = BranchRouter.resolveTargetBranches(ev, prefsRepo.branchChannels.value)
            if (branches.isNotEmpty()) {
                val tagged = ev.copy(branchName = branches.joinToString(", ") { it.name })
                branches.forEach { sendEventToTarget(tagged, it.roomId, it.pin) }
            } else {
                sendEventToTarget(ev, config.roomId, config.pin)
            }
        }
    }

    private suspend fun disconnectInternal(clearDesired: Boolean) = connectMutex.withLock {
        if (clearDesired) isDesiredConnected = false
        cleanupClientOnly(publishOfflinePresence = true)
        _connectedSpeakers.value = emptyMap()
        _branchSpeakers.value = emptyMap()
        _connectionState.value = RelayConnectionState.Disconnected
    }

    private fun cleanupClientOnly(publishOfflinePresence: Boolean) {
        presenceHeartbeatJob?.cancel()
        presenceHeartbeatJob = null
        val old = client
        val oldConfig = activeConfig
        val oldClientId = activeClientId
        client = null
        activeConfig = null
        activeClientId = null
        if (old != null) {
            if (publishOfflinePresence && shouldSubscribe && old.isConnected && oldConfig != null) {
                publishSpeakerPresence(old, oldConfig, oldClientId, online = false)
            }
            runCatching { old.disconnectForcibly(300, 300) }
            runCatching { old.close(true) }
        }
    }

    private fun registerNetworkCallback() {
        if (networkCallbackRegistered) return
        val req = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching {
            connectivityManager.registerNetworkCallback(req, networkCallback)
            networkCallbackRegistered = true
        }
    }

    private fun unregisterNetworkCallback() {
        if (!networkCallbackRegistered) return
        runCatching {
            connectivityManager.unregisterNetworkCallback(networkCallback)
        }
        networkCallbackRegistered = false
    }

    companion object {
        private const val TAG = "MqttRelayManager"
        private const val ACTION_REVOKE = "REVOKE"
        private const val ACTION_PING = "PING"
        private const val PRESENCE_HEARTBEAT_INTERVAL_MS = 45_000L
        private const val MAX_MESSAGE_AGE_MS = 10 * 60 * 1000L
        private const val MAX_PENDING_OUTBOUND = 20

        fun paymentTopic(config: RelayConfig): String = paymentTopic(config.roomId, config.pin)
        fun paymentTopic(roomId: String, pin: String): String {
            val token = PayloadCrypto.deriveTopicToken(roomId, pin)
            return "paysound/v2/$token/payments"
        }

        fun controlTopic(config: RelayConfig): String = controlTopic(config.roomId, config.pin)
        fun controlTopic(roomId: String, pin: String): String {
            val token = PayloadCrypto.deriveTopicToken(roomId, pin)
            return "paysound/v2/$token/control"
        }

        fun presencePrefix(config: RelayConfig): String = presencePrefix(config.roomId, config.pin)
        fun presencePrefix(roomId: String, pin: String): String {
            val token = PayloadCrypto.deriveTopicToken(roomId, pin)
            return "paysound/v2/$token/presence/"
        }

        fun presenceWildcardTopic(config: RelayConfig): String = "${presencePrefix(config)}+"
        fun presenceWildcardTopic(roomId: String, pin: String): String = "${presencePrefix(roomId, pin)}+"
        fun presenceTopic(config: RelayConfig, clientId: String): String = "${presencePrefix(config)}$clientId"
    }
}
