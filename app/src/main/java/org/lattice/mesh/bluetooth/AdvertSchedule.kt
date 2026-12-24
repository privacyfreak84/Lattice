package org.lattice.mesh.bluetooth

import org.lattice.mesh.crypto.BlindTag
import kotlin.math.ln
import kotlin.random.Random

/**
 * When this phone is on the air, for the anti-tracking program's Phase 1 (`docs/ANTI_TRACKING_ROADMAP.md` section 6.1): a
 * presence advert once a second for as long as the mesh runs is a lamp anyone can follow, whatever its bytes say. Each
 * rotation slot ([BlindTag.SLOT_MS]) a phone draws a [Role], and a Beacon speaks in short bursts with a random silence
 * after each.
 *
 * **Nothing uses it yet.** Wiring it to `BleAdvertiser` changes who finds whom, so it waits for Phase 0's baselines off real
 * phones and for the simulator to say what a quieter crowd costs in deliveries. Two things that wiring must settle: a
 * Seeker has to dial every Beacon it hears, whatever `AdvertOrder` says, since the Beacon never hears it; and a burst that
 * straddles a slot's edge must not air two tags from one address.
 *
 * Pure: the caller brings the clock and the random source. Both draws come from [random] alone, never from a key, a tag or
 * the node id: a role anyone could compute would be one more thing to follow a phone by. Confined to the caller's thread.
 */
internal class AdvertSchedule(
    private val random: Random,
    private val config: Config = Config(),
) {
    enum class Role {
        /** Advertises in bursts, and scans. */
        BEACON,

        /** Never advertises: it scans, and dials the Beacons it hears. */
        SEEKER,
    }

    enum class Pace { ACTIVE, IDLE }

    /**
     * Every number is a starting value to be tuned against measured discovery latency. Two phones in one slot meet when
     * either is a Beacon ([meetChance]).
     */
    data class Config(
        val beaconShare: Double = 0.5,
        val burstAdverts: Int = 4,
        val advertGapMs: LongRange = 100L..300L,
        val activeSilence: Silence = Silence(minMs = 8_000, meanExtraMs = 4_000, maxMs = 20_000),
        val idleSilence: Silence = Silence(minMs = 20_000, meanExtraMs = 25_000, maxMs = 90_000),
    ) {
        init {
            require(beaconShare in 0.0..1.0) { "a share is 0..1: $beaconShare" }
            require(burstAdverts >= 1) { "a burst has an advert: $burstAdverts" }
        }
    }

    /**
     * The silence after a burst: [minMs] and an exponential draw of mean [meanExtraMs] on top, cut at [maxMs]. Exponential
     * because it has no rhythm: how long a phone has been quiet says nothing of when it will speak.
     */
    data class Silence(
        val minMs: Long,
        val meanExtraMs: Long,
        val maxMs: Long,
    ) {
        init {
            require(minMs in 0..maxMs && meanExtraMs > 0) { "a silence of $minMs..$maxMs with $meanExtraMs on top" }
        }

        fun draw(random: Random): Long = (minMs - ln(1.0 - random.nextDouble()) * meanExtraMs).toLong().coerceAtMost(maxMs)
    }

    /** One burst: its adverts' times from its start, the first at 0, and the silence that follows the last. */
    data class Burst(
        val offsetsMs: List<Long>,
        val silenceMs: Long,
    )

    private var slot: Long? = null
    private var drawn = Role.BEACON

    /**
     * This phone's role at [wallMs]: drawn once per slot and kept to its end. A clock set back inside the slot it drew for
     * keeps the role; any other move draws again.
     */
    fun role(wallMs: Long): Role {
        val now = BlindTag.slotOf(wallMs)
        if (now != slot) {
            slot = now
            drawn = if (random.nextDouble() < config.beaconShare) Role.BEACON else Role.SEEKER
        }
        return drawn
    }

    /** A Beacon's next burst. Each is drawn afresh: no two have the same shape. */
    fun burst(pace: Pace): Burst {
        val gaps = List(config.burstAdverts - 1) { random.nextLong(config.advertGapMs.first, config.advertGapMs.last + 1) }
        val silence = if (pace == Pace.ACTIVE) config.activeSilence else config.idleSilence
        return Burst(gaps.runningFold(0L, Long::plus), silence.draw(random))
    }

    companion object {
        /** The chance that two phones in one slot can find each other: 1 − (1 − p)², unless both drew Seeker. */
        fun meetChance(beaconShare: Double): Double = 1 - (1 - beaconShare) * (1 - beaconShare)
    }
}
