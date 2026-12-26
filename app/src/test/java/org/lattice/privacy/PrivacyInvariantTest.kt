package org.lattice.privacy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.lattice.identity.NodeId
import org.lattice.mesh.bluetooth.BleAdvertPayload
import org.lattice.mesh.bluetooth.TagSchedule
import org.lattice.mesh.crypto.BlindTag
import org.lattice.mesh.link.FastFrameCodec
import org.lattice.mesh.protocol.FrameType
import org.lattice.mesh.protocol.GroupInfo
import org.lattice.mesh.protocol.ProfileContent
import org.lattice.mesh.protocol.Protocol
import org.lattice.mesh.protocol.RelayEnvelope
import org.lattice.mesh.protocol.WireCodec
import org.lattice.mesh.protocol.WireEnvelope
import org.lattice.mesh.shouldFastFanout
import org.lattice.mesh.wifiaware.NanCueCodec
import java.util.SortedMap
import kotlin.random.Random

/**
 * The anti-tracking program's ratchet (`docs/ANTI_TRACKING_ROADMAP.md`, Phase 0): what a stranger reads off this build's
 * own bytes, measured, against [KNOWN], the leaks recorded there under the same `F` numbers. It fails both ways:
 *
 * - **a leak grew, or a new one appeared**: this change tells a listener something it did not know. Take it back, or
 *   write the decision record that accepts it and raise the number here.
 * - **a leak shrank**: lower the number in the same commit, so it can never grow back unseen.
 *
 * Every payload is made by the code that ships, over a day of slots. Nothing here says how a radio behaves: that is
 * `ObserverTap`'s and `scripts/privacy/linkability.py`'s work, on phones.
 */
class PrivacyInvariantTest {
    private val random = Random(SEED)
    private val id = random.nextBytes(NodeId.BYTES)
    private val nodeId = NodeId.fromBytes(id)

    @Test
    fun aStrangerReadsExactlyTheKnownLeaks() {
        assertEquals("leak -> count; see this class's KDoc before touching the baseline", KNOWN.lines(), measured().lines())
    }

    /** What rotation is for: of the bytes that tell two phones apart, none outlives a slot but the ones the clock moves too. */
    @Test
    fun noTellingByteOfABlindedAdvertOutlivesItsSlot() {
        val adverts = blindedDay()
        assertEquals("a tag repeated within the day", adverts.size, adverts.map { it.toList().subList(ID_START, ID_END) }.toSet().size)
        val fixed = (0 until BleAdvertPayload.SIZE).filter { p -> adverts.map { it[p] }.toSet().size == 1 }
        // The capability byte, the tag's fixed prefix (two whole bytes), the digest cue held at zero, and the flags: the same
        // on every phone of one build. The PSM is fixed here alone; the transport draws a new one with every tag.
        assertEquals(listOf(0, 1, 2) + (ID_END until BleAdvertPayload.SIZE), fixed)
        assertTrue("the digest cue is on the air", adverts.all { a -> (ID_END until PSM_START).all { a[it] == 0.toByte() } })
    }

    private fun measured(): SortedMap<String, Int> {
        val adverts = blindedDay()
        val clear = advert(nodeId, blinded = false)
        val info = Protocol.advertise(nodeId) + NanCueCodec.encodeSsiDigest(DIGEST)
        val cue = NanCueCodec.encodeCue(nodeId, DIGEST)
        val post = frame(FrameType.CHAT)
        val group = GroupInfo(id = "g1", name = "group", members = listOf(nodeId, OTHER), createdBy = nodeId)
        val direct = frame(FrameType.CHAT, recipient = OTHER)
        val profile = frame(FrameType.PROFILE, payload = WireCodec.encodePayload(ProfileContent(name = NAME, status = "")))
        return sortedMapOf(
            "F1 blinded adverts naming the phone, in a day" to adverts.count { id in it },
            "F1 clear adverts naming the phone (no extended advertising)" to if (id in clear) 1 else 0,
            "F2 Wi-Fi Aware publish names the phone" to if (Protocol.parse(info)?.nodeId == nodeId) 1 else 0,
            "F2 Wi-Fi Aware cue names the phone" to if (NanCueCodec.parseCue(cue)?.nodeId == nodeId) 1 else 0,
            "F3 blinded adverts carrying the store digest" to adverts.count { a -> (ID_END until PSM_START).any { a[it] != 0.toByte() } },
            "F3 Wi-Fi Aware publish carries the store digest" to if (NanCueCodec.parseSsiDigest(info) == DIGEST) 1 else 0,
            "F8 routing fields a relay reads" to
                routingFields(direct) + if (relayView(frame(FrameType.CHAT, group = group)).group != null) 1 else 0,
            "F9 a frame's first hop is marked" to if (post.hops == 0 && post.relayed().hops != 0) 1 else 0,
            "F10 a frame's id is the same at every hop" to if (relayView(post).id == relayView(post.relayed().relayed()).id) 1 else 0,
            "F12 a relay reads the name in a profile" to if (NAME in relayView(profile).payload.decodeToString()) 1 else 0,
            "F16 frame types broadcast beside the links, author in clear" to broadcastTypes().size,
        )
    }

    // What each field of a frame between two people tells the relay that carries it.
    private fun routingFields(wire: WireEnvelope): Int {
        val seen = relayView(wire)
        return listOf(seen.senderId == nodeId, seen.recipientId == OTHER, seen.type == FrameType.CHAT, seen.sentAt == SENT_AT).count { it }
    }

    // The frame types the fast path broadcasts (a side-channel page, a Wi-Fi Aware message) to anyone in range, whose page
    // decodes to its author with no key.
    private fun broadcastTypes(): List<String> =
        TYPES.filter { type ->
            val wire = frame(type)
            val page = checkNotNull(FastFrameCodec.encodeCompact(wire))
            shouldFastFanout(relayView(wire)) && FastFrameCodec.decodeCompact(page)?.let(::relayView)?.senderId == nodeId
        }

    private fun relayView(wire: WireEnvelope): RelayEnvelope = checkNotNull(WireCodec.decodeEnvelope(wire.signed))

    private fun frame(
        type: String,
        recipient: String? = null,
        group: GroupInfo? = null,
        payload: ByteArray = ByteArray(8),
    ): WireEnvelope {
        val env = RelayEnvelope(type, "frame-1", nodeId, SENT_AT, recipient, group, payload)
        return WireEnvelope(sig = ByteArray(FastFrameCodec.SIG_BYTES), signed = WireCodec.encodeEnvelope(env))
    }

    // One advert per slot of a day, its tag from the schedule the transport uses, its other fields as busy as they get.
    private fun blindedDay(): List<ByteArray> {
        val marks = HashMap<Long, TagSchedule.Mark>()
        val store =
            object : TagSchedule.MarkStore {
                override fun read(generation: Long): TagSchedule.Mark? = marks[generation]

                override fun write(
                    generation: Long,
                    mark: TagSchedule.Mark,
                ) {
                    marks[generation] = mark
                }
            }
        val schedule = TagSchedule(store) { nodeId }
        val key = BlindTag.newKey()
        return List(SLOTS_PER_DAY) { slot ->
            val next = schedule.next(key, generation = 1, wallMs = START_MS + slot * BlindTag.SLOT_MS)
            check(next.resolvable) { "slot $slot fell back to a random tag" }
            advert(NodeId.fromBytes(next.tag), blinded = true)
        }
    }

    private fun advert(
        form: String,
        blinded: Boolean,
    ): ByteArray =
        BleAdvertPayload.advert(
            nodeId = form,
            capabilities = Protocol.LOCAL_CAPABILITIES,
            digestVersion = DIGEST,
            psm = 0x81,
            sideLive = true,
            gattPeers = true,
            aware = true,
            blinded = blinded,
        )

    private operator fun ByteArray.contains(part: ByteArray): Boolean =
        (0..size - part.size).any { at -> part.indices.all { this[at + it] == part[it] } }

    private fun Map<String, Int>.lines(): String = entries.joinToString("\n") { "${it.key}: ${it.value}" }

    private companion object {
        const val SEED = 7
        const val START_MS = 1_760_000_000_000L
        const val SLOTS_PER_DAY = 96
        const val DIGEST = 0x0102030405060708L
        const val SENT_AT = 1_760_000_000_123L
        const val NAME = "Ada Lovelace"
        val OTHER: String = NodeId.fromBytes(ByteArray(NodeId.BYTES) { 0x55 })

        // The advert's offsets (BleAdvertPayload): the id or tag, the digest cue after it, then the PSM.
        const val ID_START = 1
        const val ID_END = 17
        const val PSM_START = 21

        val TYPES =
            listOf(
                FrameType.CHAT,
                FrameType.PROFILE,
                FrameType.REACTION,
                FrameType.RECEIPT,
                FrameType.GROUP_UPDATE,
                FrameType.GROUP_LEAVE,
            )

        /** The leaks of 2026-12-24, after the Knit 2.15.0 merge. A phase lowers its own lines; none may rise. */
        val KNOWN: SortedMap<String, Int> =
            sortedMapOf(
                "F1 blinded adverts naming the phone, in a day" to 0,
                "F1 clear adverts naming the phone (no extended advertising)" to 1,
                "F2 Wi-Fi Aware publish names the phone" to 1,
                "F2 Wi-Fi Aware cue names the phone" to 1,
                "F3 blinded adverts carrying the store digest" to 0,
                "F3 Wi-Fi Aware publish carries the store digest" to 1,
                "F8 routing fields a relay reads" to 5,
                "F9 a frame's first hop is marked" to 1,
                "F10 a frame's id is the same at every hop" to 1,
                "F12 a relay reads the name in a profile" to 1,
                "F16 frame types broadcast beside the links, author in clear" to 6,
            )
    }
}
