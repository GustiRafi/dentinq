package com.gustirafi.gopaysoundlistener.relay

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import com.gustirafi.gopaysoundlistener.audio.PaymentAnnouncer
import com.gustirafi.gopaysoundlistener.data.AppPreferencesRepository
import com.gustirafi.gopaysoundlistener.data.DeliveryStatus
import com.gustirafi.gopaysoundlistener.data.PaymentEvent
import com.gustirafi.gopaysoundlistener.data.RelayConfig
import com.gustirafi.gopaysoundlistener.data.RelayConnectionState
import com.gustirafi.gopaysoundlistener.data.TransactionHistoryStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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

    private val _connectionState =
        MutableStateFlow<RelayConnectionState>(RelayConnectionState.Disconnected)
    val connectionState: StateFlow<RelayConnectionState> = _connectionState.asStateFlow()

    private var client: MqttAsyncClient? = null
    private var activeConfig: RelayConfig? = null
    private var shouldSubscribe: Boolean = false
    private var isDesiredConnected: Boolean = false
    private val pendingOutbound = ArrayDeque<PaymentEvent>()
    private val recentInboundIds = LinkedHashMap<String, Long>()
    private var networkCallbackRegistered = false

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            if (isDesiredConnected && _connectionState.value !is RelayConnectionState.Connected) {
                scope.launch {
                    delay(500)
                    connectInternal(shouldSubscribe)
                }
            }
        }
    }

    fun start(subscribeToPayments: Boolean) {
        shouldSubscribe = subscribeToPayments
        isDesiredConnected = true
        registerNetworkCallback()
        scope.launch {
            connectInternal(subscribeToPayments)
        }
    }

    fun restartIfRunning(subscribeToPayments: Boolean) {
        shouldSubscribe = subscribeToPayments
        if (isDesiredConnected) {
            scope.launch {
                disconnectInternal(clearDesired = false)
                connectInternal(subscribeToPayments)
            }
        }
    }

    fun stop() {
        isDesiredConnected = false
        unregisterNetworkCallback()
        scope.launch {
            disconnectInternal(clearDesired = true)
        }
    }

    fun publishPayment(event: PaymentEvent) {
        scope.launch {
            val config = prefsRepo.relayConfig.value
            if (!config.isPaired) {
                historyStore.updateDeliveryStatus(event.eventId, DeliveryStatus.FAILED)
                return@launch
            }

            if (_connectionState.value !is RelayConnectionState.Connected) {
                enqueueOutbound(event)
                connectInternal(subscribeToPayments = false)
                return@launch
            }

            sendSingleEvent(event, config)
        }
    }

    private suspend fun connectInternal(subscribeToPayments: Boolean) {
        connectMutex.withLock {
            val config = prefsRepo.relayConfig.value
            if (!config.isPaired) {
                _connectionState.value = RelayConnectionState.Error("Room ID & PIN belum diatur")
                return@withLock
            }

            val currentClient = client
            if (currentClient != null && currentClient.isConnected && activeConfig == config) {
                _connectionState.value = RelayConnectionState.Connected
                if (subscribeToPayments) subscribeTopic(currentClient, config)
                flushPendingOutbound(config)
                return@withLock
            }

            cleanupClientOnly()
            _connectionState.value = RelayConnectionState.Connecting

            val uri = config.brokerUri()
            val clientId = "paysound_${UUID.randomUUID().toString().take(12)}"

            try {
                val newClient = MqttAsyncClient(uri, clientId, MemoryPersistence())
                newClient.setCallback(object : MqttCallbackExtended {
                    override fun connectComplete(reconnect: Boolean, serverURI: String?) {
                        Log.d(TAG, "MQTT connected (reconnect=$reconnect) to $serverURI")
                        _connectionState.value = RelayConnectionState.Connected
                        if (shouldSubscribe) {
                            subscribeTopic(newClient, config)
                        }
                        scope.launch { flushPendingOutbound(config) }
                    }

                    override fun connectionLost(cause: Throwable?) {
                        Log.w(TAG, "MQTT connection lost", cause)
                        if (isDesiredConnected) {
                            _connectionState.value = RelayConnectionState.Connecting
                        } else {
                            _connectionState.value = RelayConnectionState.Disconnected
                        }
                    }

                    override fun messageArrived(topic: String?, message: MqttMessage?) {
                        if (!shouldSubscribe || message == null) return
                        handleIncomingMessage(message.payload, config)
                    }

                    override fun deliveryComplete(token: IMqttDeliveryToken?) {}
                })

                val options = MqttConnectOptions().apply {
                    isCleanSession = true
                    isAutomaticReconnect = true
                    connectionTimeout = 15
                    keepAliveInterval = 30
                    if (config.useCustomBroker && config.username.isNotBlank()) {
                        userName = config.username
                        password = config.password.toCharArray()
                    }
                }

                client = newClient
                activeConfig = config

                newClient.connect(options, null, object : IMqttActionListener {
                    override fun onSuccess(asyncActionToken: IMqttToken?) {
                        _connectionState.value = RelayConnectionState.Connected
                    }

                    override fun onFailure(asyncActionToken: IMqttToken?, exception: Throwable?) {
                        val msg = exception?.localizedMessage ?: "Gagal terhubung ke relay"
                        Log.e(TAG, "MQTT connect failed: $msg", exception)
                        _connectionState.value = RelayConnectionState.Error(msg)
                    }
                })
            } catch (t: Throwable) {
                val msg = t.localizedMessage ?: "Konfigurasi broker tidak valid"
                Log.e(TAG, "MQTT setup exception", t)
                _connectionState.value = RelayConnectionState.Error(msg)
            }
        }
    }

    private fun subscribeTopic(mqttClient: MqttAsyncClient, config: RelayConfig) {
        val topic = paymentTopic(config.roomId)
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

    private fun sendSingleEvent(event: PaymentEvent, config: RelayConfig) {
        val mqttClient = client
        if (mqttClient == null || !mqttClient.isConnected) {
            enqueueOutbound(event)
            return
        }

        runCatching {
            val payloadJson = event.toJson().toString()
            val encrypted = PayloadCrypto.encrypt(payloadJson, config.roomId, config.pin)
            val message = MqttMessage(encrypted.toByteArray(StandardCharsets.UTF_8)).apply {
                qos = 1
                isRetained = false
            }
            mqttClient.publish(paymentTopic(config.roomId), message, null, object : IMqttActionListener {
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
        toSend.forEach { sendSingleEvent(it, config) }
    }

    private suspend fun disconnectInternal(clearDesired: Boolean) = connectMutex.withLock {
        if (clearDesired) isDesiredConnected = false
        cleanupClientOnly()
        _connectionState.value = RelayConnectionState.Disconnected
    }

    private fun cleanupClientOnly() {
        val old = client
        client = null
        activeConfig = null
        if (old != null) {
            runCatching {
                if (old.isConnected) old.disconnectForcibly(500, 500)
                old.close()
            }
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
        private const val MAX_MESSAGE_AGE_MS = 10 * 60 * 1000L
        private const val MAX_PENDING_OUTBOUND = 20

        fun paymentTopic(roomId: String): String = "paysound/v1/${roomId.trim().uppercase()}/payments"
    }
}
