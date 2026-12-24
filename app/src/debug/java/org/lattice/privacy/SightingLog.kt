package org.lattice.privacy

import java.io.File

/** One thing [ObserverTap]'s radio heard, raw. [address] is what the radio called the sender, never a node id. */
internal class Sighting(
    val wallMs: Long,
    val elapsedMs: Long,
    val radio: Radio,
    val address: String,
    val rssi: Int?,
    val payload: ByteArray,
    val reading: ClearReader.Reading,
) {
    enum class Radio(
        val label: String,
    ) {
        BLE("ble"),
        BLE_CODED("ble-coded"),
        BLE_PAGE("ble-page"),
        AWARE("aware"),
    }

    fun csv(): String =
        listOf(wallMs, elapsedMs, radio.label, address, rssi ?: "", payload.toHexString(), reading.what, reading.nodeId.orEmpty())
            .joinToString(",")

    companion object {
        /** The columns `scripts/privacy/linkability.py` reads. Every value is digits, hex, base32 or a fixed word: no quoting. */
        const val HEADER = "wall_ms,elapsed_ms,radio,address,rssi,payload_hex,what,clear_id"
    }
}

/**
 * The sightings as a CSV file, up to [maxBytes]: a full log refuses the next sighting and counts it ([refused]) and never
 * drops an old one, since the analysis needs the run's start. Safe from any thread.
 */
internal class SightingLog(
    private val file: File,
    private val maxBytes: Long = MAX_BYTES,
) {
    private var written = 0L
    private val counts = sortedMapOf<String, Int>()

    /** Sightings kept, by radio, since [begin]. */
    val kept: Map<String, Int> @Synchronized get() = counts.toMap()

    @get:Synchronized
    var refused = 0
        private set

    val bytes: Long @Synchronized get() = written

    /** Starts a new, empty log over any earlier one. */
    @Synchronized
    fun begin() {
        file.parentFile?.mkdirs()
        file.writeText(Sighting.HEADER + "\n")
        written = file.length()
        counts.clear()
        refused = 0
    }

    @Synchronized
    fun add(sighting: Sighting) {
        val line = sighting.csv() + "\n"
        if (written + line.length > maxBytes) {
            refused++
            return
        }
        file.appendText(line)
        written += line.length
        counts.merge(sighting.radio.label, 1, Int::plus)
    }

    @Synchronized
    fun delete() {
        file.delete()
        written = 0
        counts.clear()
        refused = 0
    }

    private companion object {
        /** About a day of one busy room: 30 MB at some 150 bytes a sighting is 200,000 of them. */
        const val MAX_BYTES = 30L * 1024 * 1024
    }
}
