package org.lattice.mesh.sms

import org.lattice.mesh.protocol.FrameType
import org.lattice.mesh.protocol.RelayEnvelope

/**
 * The node whose phone number [envelope] may be texted to, or null when it must not leave over the carrier. An SMS costs
 * money and tells the carrier who is talking to whom, so only our own direct message goes ([selfId] sent it), only to
 * the person it is addressed to, and only when the mesh is not handing it to someone else ([to], null for a flood).
 * Rooms, groups, profiles, requests and every frame relayed for another node stay on the radios.
 */
internal fun smsRecipient(
    envelope: RelayEnvelope,
    selfId: String,
    to: String?,
): String? {
    if (envelope.type != FrameType.CHAT || envelope.senderId != selfId) return null
    return envelope.recipientId?.takeIf { to == null || to == it }
}
