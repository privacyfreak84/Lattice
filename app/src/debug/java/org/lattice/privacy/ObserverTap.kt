package org.lattice.privacy

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.net.wifi.aware.AttachCallback
import android.net.wifi.aware.DiscoverySessionCallback
import android.net.wifi.aware.PeerHandle
import android.net.wifi.aware.SubscribeConfig
import android.net.wifi.aware.SubscribeDiscoverySession
import android.net.wifi.aware.WifiAwareManager
import android.net.wifi.aware.WifiAwareSession
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.util.Log
import org.lattice.mesh.bluetooth.BleConstants
import org.lattice.mesh.bluetooth.BleScanner
import org.lattice.mesh.bluetooth.ScanPhys
import org.lattice.mesh.wifiaware.WifiAwareTransport
import java.io.File
import java.util.Collections

/**
 * The attacker's radio, on a phone we own (`docs/ANTI_TRACKING_ROADMAP.md`, Phase 0): it logs every Lattice discovery
 * payload in range, raw, with what a stranger can read in it ([ClearReader]). `scripts/privacy/linkability.py` turns the
 * log into the numbers a phase is judged by.
 *
 * **It is a listener of its own**, not a hook in the mesh's: two Bluetooth scans and one Wi-Fi Aware subscribe beside the
 * mesh's. So nothing in the shipped code knows about it, it also hears what the mesh's own filters drop, and it runs with
 * the mesh stopped, which is how to use it: a phone never hears its own adverts, so one phone observes and the others are
 * observed. It never connects, never answers and never advertises. Debug source set only.
 *
 * What it cannot see: the bytes on a link or a data path, and the sender's Wi-Fi address (Android hides it), so an Aware
 * sighting's address is the peer handle's number, good for one subscribe.
 */
@SuppressLint("MissingPermission") // a debug tool on a phone already onboarded; a missing grant is caught and reported
internal class ObserverTap(
    private val context: Context,
    private val log: SightingLog,
) {
    private val reader = ClearReader(SystemClock::elapsedRealtime)
    private var worker: HandlerThread? = null
    private var handler: Handler? = null
    private var aware: WifiAwareSession? = null
    private var subscribe: SubscribeDiscoverySession? = null

    /** What went wrong on the radios since [start], newest last: a scan the stack refused, Aware missing or off. */
    val faults: MutableList<String> = Collections.synchronizedList(mutableListOf())

    val listening: Boolean get() = worker != null

    private val adapter get() = context.getSystemService(BluetoothManager::class.java)?.adapter

    private val adverts =
        BleScanner({ adapter?.bluetoothLeScanner }, ::onAdvert, log = ::fault).apply {
            phys = if (adapter?.isLeCodedPhySupported == true) ScanPhys.ALL else ScanPhys.ONE_M
        }

    private val pages =
        BleScanner(
            { adapter?.bluetoothLeScanner },
            ::onPage,
            log = ::fault,
            serviceUuid = BleConstants.SIDE_SERVICE_UUID,
            extended = true,
        )

    @Synchronized
    fun start() {
        if (listening) return
        faults.clear()
        log.begin()
        val thread = HandlerThread("observer-tap").apply { start() }
        worker = thread
        val on = Handler(thread.looper)
        handler = on
        adverts.start(ScanSettings.SCAN_MODE_LOW_LATENCY)
        if (adapter?.isLeExtendedAdvertisingSupported == true) pages.start(ScanSettings.SCAN_MODE_LOW_LATENCY)
        on.post(::attach)
        on.postDelayed(::cycle, CYCLE_MS)
    }

    @Synchronized
    fun stop() {
        handler?.removeCallbacksAndMessages(null)
        adverts.stop()
        pages.stop()
        subscribe?.close()
        aware?.close()
        subscribe = null
        aware = null
        worker?.quitSafely()
        worker = null
        handler = null
    }

    // Android turns a scan older than 30 minutes into an opportunistic one, and an Aware subscribe reports each publisher
    // once: both are started again well inside that.
    @Synchronized
    private fun cycle() {
        if (!listening) return
        adverts.stop()
        adverts.start(ScanSettings.SCAN_MODE_LOW_LATENCY)
        if (pages.isScanning) {
            pages.stop()
            pages.start(ScanSettings.SCAN_MODE_LOW_LATENCY)
        }
        if (aware == null) attach() else resubscribe()
        handler?.postDelayed(::cycle, CYCLE_MS)
    }

    private fun attach() {
        val manager = context.getSystemService(WifiAwareManager::class.java)
        if (manager == null || !manager.isAvailable) {
            fault("Wi-Fi Aware is not available")
            return
        }
        runCatching {
            manager.attach(
                object : AttachCallback() {
                    override fun onAttached(session: WifiAwareSession) = adopt(session)

                    override fun onAttachFailed() = fault("Wi-Fi Aware attach failed")

                    override fun onAwareSessionTerminated() {
                        aware = null
                        subscribe = null
                    }
                },
                handler,
            )
        }.onFailure { fault("Wi-Fi Aware attach threw: ${it.message}") }
    }

    // A session granted after [stop] is closed again, or the phone would keep subscribing for nobody.
    @Synchronized
    private fun adopt(session: WifiAwareSession) {
        if (!listening) return session.close()
        aware = session
        resubscribe()
    }

    @SuppressLint("InlinedApi", "NewApi") // the class wants API 31; its service name is a string constant, compiled in here
    private fun resubscribe() {
        subscribe?.close()
        subscribe = null
        val config = SubscribeConfig.Builder().setServiceName(WifiAwareTransport.SERVICE_NAME).build()
        runCatching { aware?.subscribe(config, awareCallback, handler) }.onFailure { fault("subscribe threw: ${it.message}") }
    }

    private val awareCallback =
        object : DiscoverySessionCallback() {
            override fun onSubscribeStarted(session: SubscribeDiscoverySession) {
                subscribe = session
            }

            override fun onSessionConfigFailed() = fault("Wi-Fi Aware subscribe failed")

            override fun onServiceDiscovered(
                peerHandle: PeerHandle,
                serviceSpecificInfo: ByteArray?,
                matchFilter: List<ByteArray>?,
            ) {
                val info = serviceSpecificInfo ?: return
                note(Sighting.Radio.AWARE, "peer-${peerHandle.hashCode()}", rssi = null, info) { serviceInfo(info) }
            }
        }

    private fun onAdvert(result: ScanResult) {
        val data = result.scanRecord?.getServiceData(BleConstants.SERVICE_UUID) ?: return
        val radio = if (result.primaryPhy == BluetoothDevice.PHY_LE_CODED) Sighting.Radio.BLE_CODED else Sighting.Radio.BLE
        note(radio, result.device.address, result.rssi, data) { advert(data) }
    }

    private fun onPage(result: ScanResult) {
        val data = result.scanRecord?.getServiceData(BleConstants.SIDE_SERVICE_UUID) ?: return
        note(Sighting.Radio.BLE_PAGE, result.device.address, result.rssi, data) { page(data) }
    }

    // The scans answer on a binder thread and Aware on the worker: one at a time through the reader, which keeps fragments.
    @Synchronized
    private fun note(
        radio: Sighting.Radio,
        address: String,
        rssi: Int?,
        payload: ByteArray,
        read: ClearReader.() -> ClearReader.Reading,
    ) {
        if (!listening) return
        log.add(Sighting(System.currentTimeMillis(), SystemClock.elapsedRealtime(), radio, address, rssi, payload, reader.read()))
    }

    private fun fault(what: String) {
        Log.w(TAG, what)
        if (faults.size < MAX_FAULTS) faults += what
    }

    companion object {
        private const val TAG = "ObserverTap"
        private const val MAX_FAULTS = 20

        /** Two scan starts and a subscribe every ten minutes: far under Android's five scan starts in 30 s. */
        private const val CYCLE_MS = 10 * 60_000L

        /** Where the log is kept: the app's own cache, so clearing the app's cache deletes it. */
        fun file(context: Context): File = File(context.cacheDir, "observer/sightings.csv")
    }
}
