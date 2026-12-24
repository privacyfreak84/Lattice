package org.lattice.privacy

import org.lattice.mesh.bluetooth.BleAdvertPayload
import org.lattice.mesh.link.FastFrameCodec
import org.lattice.mesh.link.FragReassembler
import org.lattice.mesh.protocol.Protocol
import org.lattice.mesh.protocol.WireCodec

/**
 * What anyone listening can read in a discovery payload with no key at all: whose it is, when it says so in clear.
 * [ObserverTap] writes the answer beside every sighting, so `scripts/privacy/linkability.py` counts names, not guesses.
 *
 * Pure and debug-only. It uses the app's own parsers because a stranger can: they are public source. One instance per
 * listening session, since a side page's frame can take several pages ([page]). Not thread-safe.
 */
internal class ClearReader(
    now: () -> Long,
) {
    /** The node id a payload names in clear, or null, and what kind of payload it was. */
    data class Reading(
        val what: String,
        val nodeId: String?,
    )

    private val fragments = FragReassembler<Int>(now, capacity = FRAGMENTS, timeoutMs = FRAGMENT_TIMEOUT_MS)

    /** A Bluetooth presence advert's service data: a node id, or a tag that names nobody (ADR 2026-11.xp6d). */
    fun advert(data: ByteArray): Reading {
        val parsed = BleAdvertPayload.parse(data) ?: return Reading("unreadable", null)
        return if (parsed.blinded) Reading("tag", null) else Reading("id", parsed.nodeId)
    }

    /** A Wi-Fi Aware publish's service info. */
    fun serviceInfo(info: ByteArray): Reading {
        val text = runCatching { info.decodeToString() }.getOrNull()
        val peer = text?.let(Protocol::parse) ?: return Reading("unreadable", null)
        return Reading("ssi", peer.nodeId)
    }

    /**
     * One side-channel page: the author of the frame it completes, or null while parts are missing. `ownpage-` when the
     * header says the frame is on its first hop, so the phone airing it is the author's; `page-` when a relay re-airs it.
     */
    fun page(data: ByteArray): Reading {
        val fragment = FastFrameCodec.parseFragment(data)
        val whole = if (fragment == null) data else fragments.accept(fragment.fragId, fragment) ?: return Reading("part", null)
        val wire = FastFrameCodec.decodeCompact(whole) ?: return Reading("unreadable", null)
        val frame = WireCodec.decodeEnvelope(wire.signed) ?: return Reading("unreadable", null)
        return Reading(if (wire.hops == 0) "ownpage-${frame.type}" else "page-${frame.type}", frame.senderId)
    }

    private companion object {
        const val FRAGMENTS = 32
        const val FRAGMENT_TIMEOUT_MS = 30_000L
    }
}
