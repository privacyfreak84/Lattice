package org.lattice.ui.call

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import org.lattice.call.GroupCallAlerts
import org.lattice.call.GroupCallManager
import org.lattice.data.BlobRepository
import org.lattice.data.GroupRepository
import org.lattice.data.PeerRepository
import org.lattice.data.message.ConversationKind
import org.lattice.data.settings.SettingsStore
import org.lattice.identity.Identity
import org.lattice.notifications.ChatMute
import org.lattice.notifications.Notifier

/**
 * The group mesh call's heads-up (ADR 2026-11.ry36, docs/VOICE_CALLS.md C-3.15-8): follows [calls]' offers, the session
 * this phone is in and the per-chat mutes, and posts what [GroupCallAlerts] decides through [notifier]. The title is
 * the group's as the call screen names it ([groupCallTitle]), the speaker the chat's label for the member, and the face
 * the group's stored photo, never anything a beacon carried. Only where the group walkie is wired (`GROUP_WALKIE_WIRED`).
 */
class GroupCallNotices(
    private val context: Context,
    private val calls: GroupCallManager,
    private val notifier: Notifier,
    private val groups: GroupRepository,
    private val peers: PeerRepository,
    private val blobs: () -> BlobRepository,
    private val settings: SettingsStore,
    private val identity: Identity,
    private val scope: CoroutineScope,
    private val clock: () -> Long = { System.currentTimeMillis() },
) {
    private val alerts = GroupCallAlerts()

    fun start(): Job =
        scope.launch {
            combine(calls.offers, calls.state, settings.chatMutedUntil) { offers, session, mutes -> Triple(offers, session, mutes) }
                // Every emission handled to its end: a notice the table took is one the shade must get.
                .collect { (offers, session, mutes) ->
                    val now = clock()
                    val silenced = { group: String ->
                        ChatMute.silences(mutes[group], now, personalMention = false, kind = ConversationKind.GROUP)
                    }
                    for (notice in alerts.update(offers, session, silenced, now)) {
                        when (notice) {
                            is GroupCallAlerts.Notice.Clear -> notifier.clearGroupCall(notice.groupId)
                            is GroupCallAlerts.Notice.Post -> post(notice)
                        }
                    }
                }
        }

    private suspend fun post(notice: GroupCallAlerts.Notice.Post) {
        val offer = notice.offer
        val group = groups.find(offer.groupId)?.takeIf { !it.left } ?: return
        val labels = peers.labelIndex()
        val names = offer.members.map { labels.labelFor(it).text }.sorted()
        val speaker = names.firstOrNull() ?: return
        val title = groupCallTitle(context, peers, groups, offer.groupId, identity.nodeId())
        val face = group.photoShownHash?.let { runCatching { blobs().bytes(it) }.getOrNull() }
        notifier.notifyGroupCall(offer.groupId, title, speaker, names.size - 1, face, notice.alert)
    }
}
