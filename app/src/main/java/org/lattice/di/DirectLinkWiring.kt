package org.lattice.di

import android.os.SystemClock
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.scope.Scope
import org.koin.dsl.module
import org.lattice.BuildConfig
import org.lattice.data.GroupRepository
import org.lattice.data.settings.SettingsStore
import org.lattice.fieldlog.FieldLog
import org.lattice.fieldlog.FieldRecorder
import org.lattice.identity.Identity
import org.lattice.mesh.MeshManager
import org.lattice.mesh.MeshPause
import org.lattice.mesh.MeshTransport
import org.lattice.mesh.SwitchableTransport
import org.lattice.mesh.inet.DirectLinkTransport
import org.lattice.mesh.inet.DirectLinks
import org.lattice.mesh.inet.LinkDatagrams
import org.lattice.mesh.inet.LinkDemand
import org.lattice.mesh.inet.LinkPeers
import org.lattice.mesh.inet.LinkSession
import org.lattice.mesh.inet.MeshLinkPending
import org.lattice.mesh.inet.MeshLinkScope
import org.lattice.mesh.power.LowPowerSource
import org.lattice.mesh.protocol.LinkSignal
import org.lattice.mesh.protocol.Protocol
import org.lattice.net.AndroidInternetGate
import org.lattice.net.AndroidLinkDatagrams
import org.lattice.net.InternetGate

/**
 * Direct Internet links between contacts (ADR 2026-10.a5yj): an on-demand UDP link to one contact whose offer and
 * answer ride a spool's sigs. The one read of `BuildConfig.DIRECT_LINKS` — on in debug, off in release,
 * `-PdirectLinks=` overrides. Off, no capability bit is advertised, no `link` signal is sent or answered and
 * [directLinkModule] is null, so nothing of the link is built.
 */
const val DIRECT_LINKS_WIRED: Boolean = BuildConfig.DIRECT_LINKS

/**
 * The capability bits links add to `Protocol.LOCAL_CAPABILITIES` where they are wired, `MeshManager` OR-ing them in: links
 * themselves, and their signal over a radio (L-2-8).
 */
val DIRECT_LINK_CAPABILITIES: Long = if (DIRECT_LINKS_WIRED) Protocol.CAP_INET_LINK or Protocol.CAP_LINK_SIG_RADIO else 0L

/** The direct links' graph, or null in a build without them ([DIRECT_LINKS_WIRED]). */
fun directLinkModule(): Module? = if (DIRECT_LINKS_WIRED) directLinkGraph() else null

/**
 * Hands one opened signal to the links (`MeshManager`'s `onLinkSignal`): resolved late, like the call hooks, and never
 * allowed to throw into the inbound path (rules/mesh.md). Nothing in a build without links.
 */
fun Scope.onLinkSignal(
    sender: String,
    signal: LinkSignal,
    sentAt: Long,
    viaRadio: Boolean,
) {
    if (DIRECT_LINKS_WIRED) {
        runCatching { getKoin().getOrNull<DirectLinks>()?.onSignal(sender, signal, sentAt, viaRadio) }
            .onFailure { Log.w(TAG, "link signal dropped: ${it.javaClass.simpleName}") }
    }
}

/**
 * The composite's child for the links (`MeshModule`'s last): [DirectLinkTransport] behind a switch that holds it off
 * while this phone's links are off or low-power mode is on. Only called where [DIRECT_LINKS_WIRED].
 */
fun Scope.directLinkPlane(): MeshTransport {
    val off = combine(get<SettingsStore>().directLinksEnabled, get<LowPowerSource>().posture) { on, posture -> !on || posture.active }
    // Built with the plane, so the demand runs from the mesh's first start: nothing else would build it before a signal.
    get<LinkDemand>()
    return SwitchableTransport(get<DirectLinkTransport>(), off, get(), { msg -> Log.i(TAG, msg) })
}

private fun directLinkGraph(): Module =
    module {
        single<LinkDatagrams> { AndroidLinkDatagrams(get<AndroidInternetGate>()) }
        // The links' transport: each up link's stream, framed. Its use goes back to the links, resolved late.
        single {
            val identity = get<Identity>()
            DirectLinkTransport(
                selfId = { identity.nodeId() },
                linkScope =
                    MeshLinkScope(
                        groups = get(),
                        // The mesh resolved late, like [MeshLinkPeers]: its graph reaches the links through its hook.
                        addressees = { hash -> getKoin().get<MeshManager>().blobAddressees(hash) },
                        namedAt = { hash, peer -> getKoin().get<MeshManager>().blobNamedAt(hash, peer) },
                        ownAvatar = { get<SettingsStore>().ownAvatarHash.first() },
                        custody = get(),
                        clock = System::currentTimeMillis,
                    ),
                scope = get(),
                cacheDir = androidContext().cacheDir,
                partials = get(),
                metrics = get(),
                now = SystemClock::elapsedRealtime,
                onUse = { peer -> getKoin().getOrNull<DirectLinks>()?.noteUse(peer) },
                // The mesh resolved late as above: a link adopted resets custody's push memo for its peer.
                onLinkUp = { peer -> getKoin().getOrNull<MeshManager>()?.onDirectLinkUp(peer) },
                // A walkie's hold (C-3.11-8), resolved late like the rest: a link only for a peer the radios have no path to.
                onHold = { peer -> walkieHold(peer) },
                // Free links beside a radio (L-7-11), the links resolved late like the rest.
                freeLink = { peer -> getKoin().getOrNull<DirectLinks>()?.freeLinkTo(peer) ?: false },
                onBulk = { peer, namedAt -> getKoin().getOrNull<DirectLinks>()?.raiseBulk(peer, namedAt) ?: false },
                bulkMay = { peer -> getKoin().getOrNull<DirectLinks>()?.mayRaiseBulk(peer) ?: false },
                bulkRaising = { peer -> getKoin().getOrNull<DirectLinks>()?.bulkUnderWay(peer) ?: false },
                log = { line -> Log.d(TAG, line) },
                // Each link up is proven by its lane: the radios close an unproven link claiming the same peer (R3).
                claims = get(),
            )
        }
        directLinks()
        linkDemand()
    }

// The links themselves: on while the person's switch is, and neither low-power mode nor a pause holds them off.
@OptIn(ExperimentalCoroutinesApi::class) // flatMapLatest
private fun Module.directLinks() =
    single {
        val settings = get<SettingsStore>()
        val scope = get<CoroutineScope>()
        val identity = get<Identity>()
        val on = settings.directLinksEnabled.stateIn(scope, SharingStarted.Eagerly, false)
        val pausedUntil = settings.meshPausedUntil.stateIn(scope, SharingStarted.Eagerly, null)
        val lowPower = get<LowPowerSource>().posture.map { posture -> posture.active }.stateIn(scope, SharingStarted.Eagerly, false)
        val links =
            DirectLinks(
                selfId = { identity.nodeId() },
                datagrams = get(),
                peers = MeshLinkPeers(this),
                // Low-power mode opens and answers none (ADR 2026-10.a5yj), as it holds the link plane off.
                enabled = {
                    on.value && !lowPower.value && MeshPause.activeDeadline(pausedUntil.value, System.currentTimeMillis()) == null
                },
                scope = scope,
                // The person's switch off: a contact's offer gets a DECLINE (L-2-6); low-power and a pause say nothing.
                declining = { !on.value },
                // Each signal's `m` and each link's free stamp (L-2-7, L-7-11), read off the network the link would ride
                // (a link beside a radio's Wi-Fi, L-4-4), and the radios a link beside is made free for: the composite
                // resolved late, as the demand does.
                metered = get<LinkDatagrams>()::metered,
                radioLinked = { peer -> getKoin().get<MeshTransport>().radioLinked(peer) },
                clock = System::currentTimeMillis,
                // Each up link's stream goes to the transport, the offerer writing the first HELLO.
                onStream = { peer, socket, offerer -> get<DirectLinkTransport>().adopt(peer, socket, offerer) },
                linkBusy = { peer -> get<DirectLinkTransport>().busy(peer) },
                fieldLog = FieldRecorder { event -> get<FieldLog>().record(event) },
                log = { line -> Log.d(TAG, line) },
            )
        // Switched off or paused: every link closes and every pending attempt ends. A new default network: every
        // backoff starts over — collected only while the switch is on, so an off phone registers no callback.
        scope.launch { on.collect { if (!it) links.stop() } }
        scope.launch {
            pausedUntil.collect { if (MeshPause.activeDeadline(it, System.currentTimeMillis()) != null) links.stop() }
        }
        scope.launch { lowPower.collect { if (it) links.stop() } }
        // A Wi-Fi the phone joined or left counts too: a link beside a radio rides one, default or not (L-4-4), and the
        // watch behind it stays registered only while this collects, so an off phone registers none.
        val routeChanges = merge(get<InternetGate>().routeChanges, get<AndroidInternetGate>().lanChanges)
        scope.launch {
            on.flatMapLatest { if (it) routeChanges else emptyFlow() }.collect { links.onRouteChanged() }
        }
        links
    }

// The spool first, a link as the last resort (L-7-7, L-7-9): offers a contact a link when something of ours to them has
// gone unticked, or a file either way has no other way across, while the link plane runs. The composite is resolved
// late, as everywhere here.
private fun Module.linkDemand() =
    single {
        val links = get<DirectLinks>()
        val transport = get<DirectLinkTransport>()
        val identity = get<Identity>()
        val groups = get<GroupRepository>()
        val pending =
            MeshLinkPending(
                get(),
                get(),
                groups::find,
                stuck = { peer, hash -> getKoin().get<MeshManager>().attachmentStuck(peer, hash) },
                wantedSince = { _, hash -> getKoin().get<MeshManager>().attachmentWantedSince(hash) },
                // A want held for a fast route may call for a link beside a radio (L-7-11); a plain one never does.
                fastHeld = { hash -> getKoin().get<MeshManager>().attachmentFastHeld(hash) },
            )
        LinkDemand(
            pending = { since, until -> pending.between(identity.nodeId(), since, until) },
            offer = { peer, why -> links.offer(peer, why = why) },
            up = { links.links.value.keys },
            lastUpAt = links::lastUpAt,
            radioLinked = { peer -> getKoin().get<MeshTransport>().radioLinked(peer) },
            active = { transport.running },
            scope = get(),
            clock = System::currentTimeMillis,
            log = { line -> Log.d(TAG, line) },
            // The sender's proof of a photo the link carried because no spool would take it (L-7-7, ADR 2026-10.vy27).
            prove = { peers -> getKoin().getOrNull<MeshManager>()?.proveStuckOverLinks(peers) },
            declinedAt = links::declinedAt,
            meteredAt = links::meteredAt,
            idleSince = links::idleSince,
            yieldLink = { peer -> links.close(peer, LinkSession.EndReason.YIELDED) },
        ).also { demand -> demand.start() }
    }

// A walkie call's hold on its link to [peerId] (docs/VOICE_CALLS.md C-3.11-8, ADR 2026-10.a5yj's walkie amendment): held
// or raised only while the radios have no path to the peer (`MeshManager.talkRadioPath`), so a link never stands in for a
// radio, and a hold the radios make needless is not renewed and lapses.
private fun Scope.walkieHold(peerId: String): Boolean {
    val mesh = getKoin().getOrNull<MeshManager>() ?: return false
    return !mesh.talkRadioPath(peerId) && (getKoin().getOrNull<DirectLinks>()?.raise(peerId) ?: false)
}

// The mesh's half of [LinkPeers], resolved late: the mesh graph builds MeshManager, whose inbound hook reaches the
// links, so neither may need the other to be built first.
private class MeshLinkPeers(
    private val koin: Scope,
) : LinkPeers {
    private val mesh: MeshManager get() = koin.get()

    override suspend fun mayOffer(peerId: String) = mesh.mayOfferLink(peerId)

    override suspend fun canSignal(peerId: String) = mesh.canSignalLink(peerId)

    override fun queuedAhead(peerId: String) = mesh.linkSignalQueued(peerId)

    override fun stunUrls() = mesh.stunUrls()

    override suspend fun send(
        peerId: String,
        signal: LinkSignal,
    ) = mesh.sendLinkSignal(peerId, signal)
}

private const val TAG = "KnitLink"
