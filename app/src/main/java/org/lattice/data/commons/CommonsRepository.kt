package org.lattice.data.commons

import androidx.room3.withWriteTransaction
import kotlinx.coroutines.flow.Flow
import org.lattice.data.LatticeDatabase
import org.lattice.data.MessageRepository
import org.lattice.data.message.Conversations
import org.lattice.data.message.MessageEntity
import org.lattice.mesh.CarriedFrame
import org.lattice.mesh.crypto.scope.ScopeCrypto
import org.lattice.mesh.protocol.WireCodec
import org.lattice.mesh.spool.CommonsMember
import org.lattice.mesh.spool.CommonsRoom
import org.lattice.mesh.spool.CommonsRoots
import org.lattice.mesh.spool.CommonsStore
import org.lattice.mesh.spool.ScopeAttachments
import org.lattice.mesh.spool.SpoolUrl
import org.lattice.mesh.spool.commonsReactionTarget
import org.lattice.mesh.spool.hex

/**
 * The joined commons, their outbox and their members, over the encrypted database — the app's
 * [CommonsStore]. Every multi-table write is one `db.withWriteTransaction` (`.agents/rules/coding.md`):
 * a room and its history are one thing to the user, so they appear and vanish together.
 */
class CommonsRepository(
    private val dao: CommonsDao,
    private val messages: MessageRepository,
    private val db: LatticeDatabase,
) : CommonsStore {
    fun observeAll(): Flow<List<CommonsEntity>> = dao.observeAll()

    fun observe(conversationId: String): Flow<CommonsEntity?> = dao.observe(conversationId)

    fun observeMemberIds(conversationId: String): Flow<List<String>> = dao.observeMemberIds(conversationId)

    override suspend fun find(conversationId: String): CommonsRoom? = dao.find(conversationId)?.toRoom()

    override suspend fun roots(): List<CommonsRoots> = dao.all().map { CommonsRoots(it.conversationId, it.spoolUrl, it.secret) }

    /**
     * Joins the room [secret] unlocks at [spoolUrl]. Idempotent on the secret: the conversation id is the
     * scope id, so pasting the same invite twice — or re-joining after a leave — lands in the one thread.
     * Returns the conversation id.
     */
    suspend fun join(
        spoolUrl: String,
        secret: ByteArray,
        name: String?,
        now: Long,
    ): String {
        val conversationId = conversationIdFor(secret)
        dao.upsert(CommonsEntity(conversationId = conversationId, spoolUrl = spoolUrl, secret = secret, name = name, joinedAt = now))
        return conversationId
    }

    /**
     * Leaves [conversationId]: the room, its outbox, its members and its messages go in one transaction,
     * so the chat list never shows a thread whose key is gone or a key whose thread is. The members stay
     * pinned peers and accepted contacts — being in the room is how they became contacts, and leaving it
     * is not a reason to unmake that.
     */
    suspend fun leave(conversationId: String) {
        db.withWriteTransaction { purge(conversationId) }
    }

    /** Leaves every room bound to [spoolUrl] — the relay row was removed, and a room without its relay is nothing. */
    suspend fun leaveBoundTo(spoolUrl: String) {
        db.withWriteTransaction { dao.idsBoundTo(spoolUrl).forEach { purge(it) } }
    }

    /**
     * Re-binds every room whose relay was renamed to the relay's current name ([SpoolUrl.canonical], ADR 2026-10.qpja),
     * as `SettingsStore.renameRelays` renames its row: a room is bound by exact URL, so one left on the former name
     * would lose its relay when that name is retired. Idempotent; run on every start.
     */
    suspend fun renameRelays() {
        val renamed =
            dao
                .all()
                .map { it.spoolUrl }
                .distinct()
                .filter { SpoolUrl.canonical(it) != it }
        if (renamed.isEmpty()) return
        db.withWriteTransaction { renamed.forEach { dao.rebind(it, SpoolUrl.canonical(it)) } }
    }

    override suspend fun post(
        row: MessageEntity,
        sig: ByteArray,
        signed: ByteArray,
    ) {
        db.withWriteTransaction {
            messages.save(row)
            dao.putOutbox(
                CommonsOutboxEntity(frameId = row.id, conversationId = row.conversationId, sig = sig, signed = signed, sentAt = row.sentAt),
            )
        }
    }

    override suspend fun postReaction(
        conversationId: String,
        messageId: String,
        frameId: String,
        sentAt: Long,
        sig: ByteArray,
        signed: ByteArray,
    ) {
        db.withWriteTransaction {
            val superseded = dao.outboxFor(conversationId).filter { commonsReactionTarget(it.signed) == messageId }.map { it.frameId }
            if (superseded.isNotEmpty()) dao.deleteOutbox(superseded)
            dao.putOutbox(
                CommonsOutboxEntity(frameId = frameId, conversationId = conversationId, sig = sig, signed = signed, sentAt = sentAt),
            )
        }
    }

    override suspend fun frames(conversationId: String): List<CarriedFrame> =
        dao.outboxFor(conversationId).mapNotNull { row ->
            WireCodec.decodeEnvelope(row.signed)?.let { CarriedFrame(envelope = it, sig = row.sig, signed = row.signed) }
        }

    override suspend fun attachmentRefs(
        conversationId: String,
        selfId: String,
        since: Long,
        skip: Set<String>,
        limit: Int,
    ): List<ScopeAttachments.Ref> =
        messages
            .commonsAttachmentsMissing(conversationId, selfId, since, skip.toList(), limit)
            .map { ScopeAttachments.Ref(it.hash, it.mime, it.sentAt) }

    override suspend fun recordMember(
        conversationId: String,
        nodeId: String,
        now: Long,
    ) {
        dao.upsertMember(CommonsMemberEntity(conversationId = conversationId, nodeId = nodeId, seenAt = now))
    }

    suspend fun members(conversationId: String): List<String> = dao.membersOf(conversationId).map { it.nodeId }

    override suspend fun allMembers(): List<CommonsMember> = dao.allMembers().map { CommonsMember(it.conversationId, it.nodeId, it.seenAt) }

    override suspend fun isMember(
        conversationId: String,
        nodeId: String,
    ): Boolean = dao.isMember(conversationId, nodeId)

    override suspend fun sweepOutbox(before: Long) = dao.sweepOutbox(before)

    private suspend fun purge(conversationId: String) {
        dao.delete(conversationId)
        dao.deleteOutboxFor(conversationId)
        dao.deleteMembersOf(conversationId)
        messages.deleteByConversation(conversationId)
    }

    private fun CommonsEntity.toRoom() = CommonsRoom(conversationId = conversationId, spoolUrl = spoolUrl, secret = secret, name = name)

    companion object {
        /** `c-` + the room's scope id — derived, so the same invite is always the same thread. */
        fun conversationIdFor(secret: ByteArray): String = Conversations.commonsIdFor(hex(ScopeCrypto.commonsScopeId(secret)))
    }
}
