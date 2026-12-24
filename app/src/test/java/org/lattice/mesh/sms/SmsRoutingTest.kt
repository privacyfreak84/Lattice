package org.lattice.mesh.sms

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.lattice.mesh.protocol.FrameType
import org.lattice.mesh.protocol.GroupInfo
import org.lattice.mesh.protocol.RelayEnvelope

/** What may leave over the carrier: every text costs money and names both people to the phone company. */
class SmsRoutingTest {
    private fun frame(
        type: String = FrameType.CHAT,
        sender: String = ME,
        recipient: String? = ANN,
        group: GroupInfo? = null,
    ) = RelayEnvelope(type = type, id = "f1", senderId = sender, recipientId = recipient, group = group, payload = ByteArray(0))

    @Test
    fun `our own direct message goes to the person it names, flooded or handed over`() {
        assertEquals(ANN, smsRecipient(frame(), ME, to = null))
        assertEquals(ANN, smsRecipient(frame(), ME, to = ANN))
    }

    @Test
    fun `a direct message is never texted to another contact who would only relay it`() {
        assertNull(smsRecipient(frame(), ME, to = "bob"))
    }

    @Test
    fun `a frame relayed for someone else never costs us a text`() {
        assertNull(smsRecipient(frame(sender = "stranger"), ME, to = null))
        assertNull(smsRecipient(frame(sender = "stranger"), ME, to = ANN))
    }

    @Test
    fun `room posts, group messages and mesh housekeeping stay on the radios`() {
        val group = GroupInfo(id = "g-1", members = listOf(ME, ANN), createdBy = ME)
        assertNull(smsRecipient(frame(recipient = null), ME, to = ANN))
        assertNull(smsRecipient(frame(recipient = null, group = group), ME, to = ANN))
        listOf(FrameType.PROFILE, FrameType.KEY_REQ, FrameType.BLOB_REQ, FrameType.TYPING, FrameType.RECEIPT, FrameType.REACTION).forEach {
            assertNull(it, smsRecipient(frame(type = it), ME, to = ANN))
        }
    }

    private companion object {
        const val ME = "me"
        const val ANN = "ann"
    }
}
