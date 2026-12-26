package org.lattice.mesh.sim

import org.lattice.mesh.lab.AiredRecord
import org.lattice.mesh.lab.LabNode
import org.lattice.mesh.protocol.FrameType
import org.lattice.mesh.protocol.RelayEnvelope
import org.lattice.mesh.protocol.WireCodec
import java.util.Locale
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.random.Random

/** One copy of a frame reaching [to] over a link from [from], at [atNanos], with [hops] as its wrapper says. */
internal class Crossing(
    val frame: String,
    val author: String,
    val from: String,
    val to: String,
    val atNanos: Long,
    val hops: Int,
)

/**
 * How often colluding participants name a frame's author (`docs/ANTI_TRACKING_ROADMAP.md`, K5) once the frame no longer
 * does. Today it does, so the answer is always (F8); these two say what blinding the envelope alone would leave, each as a
 * share of the frames any of them saw:
 *
 * - [byHops]: the sender's id hidden, they trust a copy that says it is on its first hop.
 * - [byFirst]: the hop count hidden too, they guess that whoever handed any of them the first copy wrote it (the first-spy
 *   estimator). What holding, shuffling and guards must bring down.
 *
 * [chance] is a blind guess among the people who are not colluding.
 */
internal data class OriginInference(
    val spies: Int,
    val frames: Int,
    val seen: Int,
    val byHops: Double,
    val byFirst: Double,
    val chance: Double,
) {
    override fun toString(): String =
        "$spies colluding: saw $seen of $frames frames; named the author of ${pct(byHops)} by the hop " +
            "count, ${pct(byFirst)} by who handed it over first; a blind guess ${pct(chance)}"

    /** As [SimSummary] keys, each ending in `_`[suffix]. */
    fun summaryValues(suffix: String): List<Pair<String, Any?>> =
        listOf(
            "origin_seen_$suffix" to seen,
            "origin_by_hops_pct_$suffix" to byHops * PERCENT,
            "origin_by_first_pct_$suffix" to byFirst * PERCENT,
            "origin_chance_pct_$suffix" to chance * PERCENT,
        )

    companion object {
        private const val PERCENT = 100

        private fun pct(share: Double) = "%.0f %%".format(Locale.ROOT, share * PERCENT)

        /** [spies] pool what reached them of [crossings], among [people] in all. A frame a spy wrote is no secret: left out. */
        fun of(
            crossings: List<Crossing>,
            spies: Set<String>,
            people: Int,
        ): OriginInference {
            val secret = crossings.filter { it.author !in spies }.groupBy { it.frame }
            val heard =
                secret
                    .mapValues { (_, copies) ->
                        copies.filter { it.to in spies && it.from !in spies }
                    }.filterValues { it.isNotEmpty() }

            fun share(right: (List<Crossing>) -> Boolean) = if (heard.isEmpty()) 0.0 else heard.values.count(right).toDouble() / heard.size
            return OriginInference(
                spies = spies.size,
                frames = secret.size,
                seen = heard.size,
                byHops = share { copies -> copies.firstOrNull { it.hops == 0 }?.let { it.from == it.author } == true },
                byFirst = share { copies -> copies.minBy { it.atNanos }.let { it.from == it.author } },
                chance = 1.0 / (people - spies.size),
            )
        }

        /** [of], averaged over [draws] random sets of [count] spies out of [people]. */
        fun averaged(
            crossings: List<Crossing>,
            people: List<String>,
            count: Int,
            random: Random,
            draws: Int = 50,
        ): OriginInference {
            val runs = List(draws) { of(crossings, people.shuffled(random).take(count).toSet(), people.size) }
            return runs.first().copy(
                frames = runs.map { it.frames }.average().toInt(),
                seen = runs.map { it.seen }.average().toInt(),
                byHops = runs.map { it.byHops }.average(),
                byFirst = runs.map { it.byFirst }.average(),
            )
        }
    }
}

/**
 * Notes every copy of a room post or a direct message the lab's air links deliver, from the moment it is made. The links
 * must be modelled ones (`radio=ble1m`, [BleRadio]): a plain lab link hands frames over with no record of it.
 */
internal class OriginSpies(
    nodes: List<LabNode>,
) : AutoCloseable {
    private val queue = ConcurrentLinkedQueue<Crossing>()
    private val taps = nodes.associateWith { node -> { record: AiredRecord -> note(node.nodeId, record) } }

    init {
        taps.forEach { (node, tap) -> node.transport.airTaps += tap }
    }

    val crossings: List<Crossing> get() = queue.toList()

    private fun note(
        from: String,
        record: AiredRecord,
    ) {
        val wire = record.wire ?: return
        val env = WireCodec.decodeEnvelope(wire.signed)?.takeIf(::written) ?: return
        queue += Crossing(env.id, env.senderId, from, record.to, record.atNanos, wire.hops)
    }

    // What a person wrote: a sealed receipt or reaction rides as a DM too, and a carrier cannot tell, so it counts as one.
    private fun written(env: RelayEnvelope): Boolean = env.type == FrameType.CHAT

    override fun close() = taps.forEach { (node, tap) -> node.transport.airTaps -= tap }
}
