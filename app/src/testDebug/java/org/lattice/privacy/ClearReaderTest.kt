@file:Suppress("MagicNumber") // sizes are the test's subject

package org.lattice.privacy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.lattice.data.forward.ForwardIndexRow
import org.lattice.identity.NodeId
import org.lattice.mesh.bluetooth.BleAdvertPayload
import org.lattice.mesh.crypto.BlindTag
import org.lattice.mesh.link.FastFrameCodec
import org.lattice.mesh.protocol.FrameType
import org.lattice.mesh.protocol.Protocol
import org.lattice.mesh.protocol.RelayEnvelope
import org.lattice.mesh.protocol.WireCodec
import org.lattice.mesh.protocol.WireEnvelope
import org.lattice.mesh.wifiaware.NanCueCodec
import org.robolectric.RobolectricTestRunner
import java.io.File
import kotlin.random.Random

/** What a stranger reads in each discovery payload, over bytes the app's own encoders made. */
@RunWith(RobolectricTestRunner::class) // the census answers in org.json, which the JVM only has through Robolectric
class ClearReaderTest {
    private val nodeId = NodeId.fromBytes(ByteArray(NodeId.BYTES) { it.toByte() })
    private val reader = ClearReader(now = { 0L })

    @Test
    fun aClearAdvertNamesItsPhoneAndABlindedOneDoesNot() {
        assertEquals(ClearReader.Reading("id", nodeId), reader.advert(BleAdvertPayload.encode(nodeId, 1, 7, 0x81)))
        val tag = NodeId.fromBytes(BlindTag.tag(ByteArray(BlindTag.KEY_BYTES), ByteArray(NodeId.BYTES), slot = 1, restart = 0))
        val blinded = BleAdvertPayload.encode(tag, 1, 0, 0x81, flags = BleAdvertPayload.FLAG_BLINDED)
        assertEquals(ClearReader.Reading("tag", null), reader.advert(blinded))
    }

    @Test
    fun aWifiAwarePublishNamesItsPhone() {
        val info = (Protocol.advertise(nodeId) + NanCueCodec.encodeSsiDigest(12)).encodeToByteArray()
        assertEquals(ClearReader.Reading("ssi", nodeId), reader.serviceInfo(info))
    }

    @Test
    fun aPageNamesTheAuthorOfItsFrameWholeOrInParts() {
        val whole = checkNotNull(FastFrameCodec.encodeCompact(frame(payloadBytes = 40)))
        assertEquals(ClearReader.Reading("ownpage-chat", nodeId), reader.page(whole))
        val relayed = checkNotNull(FastFrameCodec.encodeCompact(frame(payloadBytes = 40).relayed()))
        assertEquals("a relay's copy is not the author's phone", ClearReader.Reading("page-chat", nodeId), reader.page(relayed))
        val long = checkNotNull(FastFrameCodec.encodeCompact(frame(payloadBytes = 300)))
        val (first, second) = checkNotNull(FastFrameCodec.fragment(long, maxMessage = 236, fragId = 9))
        assertEquals("part", reader.page(first).what)
        assertEquals(ClearReader.Reading("ownpage-chat", nodeId), reader.page(second))
    }

    @Test
    fun rubbishNamesNobodyAndThrowsNothing() {
        val random = Random(1)
        repeat(500) {
            val bytes = random.nextBytes(random.nextInt(0, 60))
            assertNull(reader.serviceInfo(bytes).nodeId)
            assertNull(reader.page(bytes).nodeId)
            reader.advert(bytes)
        }
    }

    @Test
    fun aLogKeepsItsFirstSightingsAndCountsWhatItRefuses() {
        val file = File.createTempFile("sightings", ".csv")
        val log = SightingLog(file, maxBytes = 200)
        log.begin()
        repeat(5) { log.add(Sighting(1, 2, Sighting.Radio.BLE, "AA:BB", -50, byteArrayOf(1, 0x7f), ClearReader.Reading("id", nodeId))) }
        val lines = file.readLines()
        assertEquals(Sighting.HEADER, lines.first())
        assertEquals("1,2,ble,AA:BB,-50,017f,id,$nodeId", lines[1])
        assertEquals(5, log.kept.getValue("ble") + log.refused)
        assertEquals(lines.size - 1, log.kept.getValue("ble"))
        file.delete()
    }

    @Test
    fun theCensusCountsCellsPerType() {
        assertEquals(1, SizeCensus.cellsFor(bytes = 404, cell = 512))
        assertEquals(2, SizeCensus.cellsFor(bytes = 405, cell = 512))
        val census = SizeCensus.of(listOf(row("chat", 340), row("chat", 341), row("profile", 1000)))
        val chat = census.getJSONObject("types").getJSONObject("chat")
        assertEquals(2, chat.getInt("frames"))
        assertEquals(405, chat.getInt("p100"))
        assertEquals(3, chat.getJSONArray("padded").getJSONObject(0).getInt("cells"))
        assertEquals(3, census.getJSONObject("all").getInt("frames"))
        assertEquals(0, SizeCensus.of(emptyList()).getJSONObject("all").getInt("frames"))
    }

    private fun row(
        type: String,
        signed: Int,
    ) = ForwardIndexRow("id", type, nodeId, null, null, sentAt = 0, receivedAt = 0, sigBytes = 64, signedBytes = signed)

    private fun frame(payloadBytes: Int): WireEnvelope {
        val env = RelayEnvelope(FrameType.CHAT, "f1", nodeId, sentAt = 1, payload = Random(2).nextBytes(payloadBytes))
        return WireEnvelope(sig = ByteArray(FastFrameCodec.SIG_BYTES), signed = WireCodec.encodeEnvelope(env))
    }
}
