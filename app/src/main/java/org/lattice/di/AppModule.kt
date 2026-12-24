package org.lattice.di

import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room3.withWriteTransaction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import org.lattice.BuildConfig
import org.lattice.R
import org.lattice.badge.BadgeKeys
import org.lattice.badge.PeerBadges
import org.lattice.contacts.ContactCards
import org.lattice.contacts.ContactImporter
import org.lattice.contacts.ContactRemovals
import org.lattice.contacts.ContactRemover
import org.lattice.contacts.DirectContacts
import org.lattice.crash.CrashReports
import org.lattice.crash.ProcessExitReasons
import org.lattice.crash.crashStore
import org.lattice.data.AttachmentIdentities
import org.lattice.data.AttachmentStore
import org.lattice.data.AvatarStore
import org.lattice.data.BlobRepository
import org.lattice.data.GallerySaver
import org.lattice.data.GroupRepository
import org.lattice.data.LabelAnchors
import org.lattice.data.LabelFade
import org.lattice.data.LatticeDatabase
import org.lattice.data.LinkCardStore
import org.lattice.data.LocalMessageDelete
import org.lattice.data.MessageReceiptRepository
import org.lattice.data.MessageRepository
import org.lattice.data.PeerRepository
import org.lattice.data.PinRepository
import org.lattice.data.QuoteVerifier
import org.lattice.data.ReactionRepository
import org.lattice.data.StickerRepository
import org.lattice.data.ThreadMediaRepository
import org.lattice.data.backup.BackupWriter
import org.lattice.data.backup.RestoreStager
import org.lattice.data.changes.DataChangeSink
import org.lattice.data.commons.CommonsRepository
import org.lattice.data.crypto.AndroidDeviceKeystore
import org.lattice.data.crypto.DatabaseKey
import org.lattice.data.crypto.IdentityKeyStore
import org.lattice.data.crypto.KeystoreCipher
import org.lattice.data.crypto.KeystoreSecret
import org.lattice.data.draft.DraftRepository
import org.lattice.data.emoji.AndroidGlyphCheck
import org.lattice.data.emoji.EmojiCatalogLoader
import org.lattice.data.emoji.EmojiLocales
import org.lattice.data.forward.ForwardRepository
import org.lattice.data.image.PreviewThumbs
import org.lattice.data.message.PendingEditRepository
import org.lattice.data.peer.MetPeerRepository
import org.lattice.data.presencekey.PresenceKeyRepository
import org.lattice.data.ratchet.GroupRatchetRepository
import org.lattice.data.ratchet.GroupRootRepository
import org.lattice.data.ratchet.RatchetRepository
import org.lattice.data.receipt.ReadMarkRepository
import org.lattice.data.relay.RelayInviteApplier
import org.lattice.data.settings.BadgeStore
import org.lattice.data.settings.CallPreferenceStore
import org.lattice.data.settings.ChatMutes
import org.lattice.data.settings.HiddenKnownStore
import org.lattice.data.settings.HomeStore
import org.lattice.data.settings.IncomingCallStore
import org.lattice.data.settings.MeshcoreClaimStore
import org.lattice.data.settings.OwnIceStore
import org.lattice.data.settings.PresetStore
import org.lattice.data.settings.ReviewPromptStore
import org.lattice.data.settings.SettingsKeys
import org.lattice.data.settings.SettingsStore
import org.lattice.data.settings.TicketKeyStore
import org.lattice.demo.DemoComposer
import org.lattice.device.DeviceImage
import org.lattice.identity.AndroidDeviceIdSource
import org.lattice.identity.DeviceIdSource
import org.lattice.identity.Identity
import org.lattice.linkpreview.LinkPreviewService
import org.lattice.linkpreview.OkHttpPreviewFetcher
import org.lattice.linkpreview.PreviewFetcher
import org.lattice.linkpreview.PreviewImage
import org.lattice.location.AndroidLocationSource
import org.lattice.location.LocationSource
import org.lattice.mesh.CarryLedger
import org.lattice.mesh.ForwardStore
import org.lattice.mesh.crypto.MessageCrypto
import org.lattice.mesh.crypto.pq.PostQuantumSwitch
import org.lattice.mesh.crypto.ratchet.GroupRatchetStore
import org.lattice.mesh.crypto.ratchet.RatchetStore
import org.lattice.mesh.lora.LoraStatusRepository
import org.lattice.mesh.spool.CommonsStore
import org.lattice.mesh.spool.FreeIssuers
import org.lattice.mesh.spool.GroupRootStore
import org.lattice.moderation.ImageScreeningService
import org.lattice.moderation.ScopedTextModerator
import org.lattice.net.AndroidInternetGate
import org.lattice.net.InternetGate
import org.lattice.notifications.ConversationFaces
import org.lattice.notifications.ConversationGate
import org.lattice.notifications.ConversationShortcutSync
import org.lattice.notifications.ConversationShortcuts
import org.lattice.notifications.MessageNotifier
import org.lattice.notifications.Notifier
import org.lattice.review.ReviewPrompter
import org.lattice.ui.OfferedConversations
import org.lattice.ui.RouteInbox
import org.lattice.ui.addcontact.ContactCardInbox
import org.lattice.ui.chat.AttachmentExport
import org.lattice.ui.chat.quoteLabels
import org.lattice.ui.relay.RelayInviteInbox
import org.lattice.ui.review.ReviewPromptInbox
import org.lattice.ui.share.OutsideUris
import org.lattice.ui.share.ShareInbox
import org.lattice.ui.theme.AndroidNightMode
import org.lattice.ui.theme.NightMode
import org.lattice.ui.theme.ThemePreferences
import org.lattice.ui.voice.VoicePlayer
import org.lattice.update.PeerUpdates

val appModule =
    module {
        single<DataStore<Preferences>> {
            PreferenceDataStoreFactory.create {
                androidContext().preferencesDataStoreFile(SettingsKeys.DATASTORE_NAME)
            }
        }
        single { SettingsStore(get()) }
        // The starting point the person picked (Everyday, Privacy-first, Battery saver), which supplies the defaults.
        single { PresetStore(get()) }
        // §3.14: the person's own call servers, beside the settings; read by the Settings row in every build.
        single { OwnIceStore(get()) }
        // C-3.3-7: which incoming calls this phone takes; read by the Settings row in every build, as the servers are.
        single { IncomingCallStore(get()) }
        // C-3.11-3: whether the chat always puts the mesh call first; read by the Settings row in every build.
        single { CallPreferenceStore(get()) }
        // The platform's per-app night mode (API 31+), the one UiModeManager user in the app.
        single<NightMode> { AndroidNightMode(androidContext()) }
        // Warmed at process start by KnitApplication so the first composition can read the Appearance choices
        // synchronously, and the one place the stored light/dark choice reaches the platform; see
        // ThemePreferences for why only one of the two needs warming.
        single {
            ThemePreferences(
                get<SettingsStore>().appearance,
                get<SettingsStore>().themeMode,
                get(),
                get<CoroutineScope>(),
            )
        }
        // Emoji catalog for the reaction picker: parsed once per process, off the main thread, the first time the
        // sheet opens; emoji this device's fonts cannot draw are dropped at load (Paint.hasGlyph). The overlay is the
        // app's own language (the configuration its strings resolve against, per-app choice included).
        single {
            val context = androidContext()
            val overlays by lazy {
                EmojiLocales.tagsIn(
                    context.assets
                        .list("emoji")
                        .orEmpty()
                        .toList(),
                )
            }
            EmojiCatalogLoader(
                open = { context.assets.open(EmojiCatalogLoader.ASSET) },
                canRender = AndroidGlyphCheck(),
                openOverlay = { tag -> context.assets.open(EmojiLocales.asset(tag)) },
                overlayTag = {
                    val locales = context.resources.configuration.locales
                    EmojiLocales.overlayFor((0 until locales.size()).map { locales[it].toLanguageTag() }, overlays)
                },
            )
        }
        // Stable per-device id (ANDROID_ID) — seeds the soft block-continuity DeviceTag, not the nodeId.
        single<DeviceIdSource> { AndroidDeviceIdSource(androidContext()) }
        // The AndroidKeyStore, behind the seam KeystoreSecret's verdicts are tested through; the debug variant can
        // make it refuse on cue for a device trial (di/KeystoreWiring, ADR 2026-10.47rw).
        single<KeystoreCipher> { keystoreCipher(androidContext()) }
        // E2E identity keypair, wrapped under a hardware AndroidKeyStore key in filesDir (outside the DB).
        single {
            IdentityKeyStore(
                KeystoreSecret(androidContext(), IdentityKeyStore.KEYSTORE_ALIAS, IdentityKeyStore.FILE_NAME, cipher = get()),
                // Nothing post-quantum is minted while the switch is off (ADR 2026-11.d97g); read at each call.
                pqOn = { get<PostQuantumSwitch>().isOn() },
            )
        }
        // The post-quantum switch (ADR 2026-11.d97g, the pqxdh contract §2): the build's default, a debug build's bridge
        // override (collected below), and on for good once this identity published or pinned. One instance, read by
        // the key store above, MeshManager, the pipeline and KeyExchange alike.
        single {
            PostQuantumSwitch(
                buildDefault = BuildConfig.POST_QUANTUM,
                published = { get<IdentityKeyStore>().lastPublishedPqKeys() != null },
                log = { line -> Log.i("PostQuantum", line) },
            ).also { switch ->
                // A debug build's persisted override, live (a release build's flow is always null).
                if (BuildConfig.DEBUG) {
                    val settings = get<SettingsStore>()
                    get<CoroutineScope>().launch { settings.debugPostQuantum.collect { stored -> switch.override = stored } }
                }
            }
        }
        // nodeId is derived from the keypair's public bundle; the device id only feeds the block tag.
        single { Identity(get(), get()) }
        single { AvatarStore(androidContext(), get(), get()) }
        // One plaintext, one identity (ADR 2026-10.mptm): what a pick goes out as when the phone already holds it,
        // and the room copy a want takes from a sealed one instead of the mesh.
        single { AttachmentIdentities(get(), get()) }
        // The ThumbHashes messages carried (exp/super-upscaler): in memory only, keyed by sender and id.
        single { PreviewThumbs() }
        single { AttachmentStore(androidContext(), get(), get(), get()) }
        // Link previews (sender-fetched cards, off by default). The decoded-card store is app-scoped like the
        // blobs it opens; the gate is the one ConnectivityManager user outside the NAN data path; the fetcher
        // is the one place besides the spool dialer that speaks OkHttp, bound to the gate's validated network.
        single { LinkCardStore(get()) }
        single { AndroidInternetGate(androidContext(), get<CoroutineScope>()) }
        single<InternetGate> { get<AndroidInternetGate>() }
        single<PreviewFetcher> {
            val gate = get<AndroidInternetGate>()
            val base = OkHttpPreviewFetcher.baseClient()
            OkHttpPreviewFetcher(clientFor = { gate.currentNetwork()?.let { OkHttpPreviewFetcher.bound(base, it) } })
        }
        single {
            LinkPreviewService(
                gate = get(),
                fetcher = get(),
                screenImage = get<ImageScreeningService>()::isImageExplicit,
                textFlagged = { text, isRoom -> get<ScopedTextModerator>().classify(text, isRoom).flagged },
                shrink = PreviewImage::shrink,
                log = { line -> Log.i(OkHttpPreviewFetcher.TAG, line) },
            )
        }
        // Where the composer's "Send location" reads the device's position: the one android.location importer,
        // behind a seam so the ViewModel is tested against a fake. Nothing collects it but the staged tile.
        single<LocationSource> { AndroidLocationSource(androidContext()) }
        single { GallerySaver(androidContext()) }
        // Every door a held attachment's bytes leave by, for the chat and "Media, links and files" (ADR 2026-11.dgvf).
        single { AttachmentExport(get(), get(), get(), androidContext()) }
        // One voice player for the whole app: any number of voice-note bubbles can be on screen, and
        // starting one note has to stop whichever was playing. Owns its own scope (see VoicePlayer).
        single { VoicePlayer(androidContext(), get()) }
        // The conversation shortcuts every message notification names, kept inside the chat list's universe by
        // one sync (ADR 2026-10.jbsa). The sync's inputs are lazy: a phone with no shortcut never opens the
        // database for it, and MainActivity resolves the sync on the main thread.
        single { ConversationShortcuts(androidContext(), get()) }
        single<Notifier> { MessageNotifier(androidContext(), get()) }
        single { ConversationFaces(get(), get(), get(), commonsTitle = { id -> get<CommonsRepository>().find(id)?.name }) }
        single {
            OfferedConversations(
                androidContext(),
                get(),
                get(),
                get(),
                get(),
                get<Identity>(),
                get<LoraStatusRepository>().facts,
                get<CommonsRepository>(),
                loraRooms = get<LoraStatusRepository>().perKind,
            )
        }
        single {
            ConversationShortcutSync(
                shortcuts = get(),
                notifier = get(),
                scope = get(),
                offered = lazy { get<OfferedConversations>() },
                faces = lazy { get<ConversationFaces>() },
            )
        }
        single<ConversationGate> { get<ConversationShortcutSync>() }
        // Single-shot handoff for content arriving via the system share sheet (ACTION_SEND).
        single { ShareInbox() }
        // Which URIs another app hands the composer may be read with Knit's permissions (#284, ADR 2026-11.vdx4).
        single { OutsideUris.of(androidContext()) }
        // Debug trailer seam driving the real Nearby composer (see DemoComposer). Inert in every build
        // unless the debug DemoDirector emits into it; R8 strips it from release.
        single { DemoComposer() }
        // Single-shot handoff for a notification-tap deep-link route (drained by KnitApp).
        single { RouteInbox() }
        // Contact cards (docs/CONTACT_CARD.md): the minter, the importer, and the link handoff inbox.
        single { ContactCardInbox() }
        single { ContactCards(get(), get(), get<MessageCrypto>()::signRaw, home = get<HomeStore>().home) }
        single { ContactImporter(get(), get(), get(), get(), BuildConfig.INTERNET_PLANE) }
        // Its inverse: clears our own contact signals locally, tells no one (ADR 2026-09.adgd).
        single { ContactRemovals() }
        single {
            ContactRemover(
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                forgetUpdates = { id -> if (BuildConfig.PEER_UPDATE) get<PeerUpdates>().forget(id) },
                removals = get(),
            )
        }
        // Relay invites (docs/RELAY_INVITE.md): the link handoff inbox and the one apply sequence both doors
        // share. The commons store rides only while `BuildConfig.COMMONS` is on — null is the wx8e seam.
        single { RelayInviteInbox() }
        // The customer keys an invite hands this phone (ADR 2026-10.3sk7), beside the relay list in the settings DataStore.
        // The free issuers this build ships (C-7.6-33) seed its free half; a debug build's bridge may add its own.
        // This phone's home relay and the directory it is picked from (ADR 2026-10.8kfx), beside the relay list.
        single { HomeStore(get()) }
        // With Knit Anywhere, each customer key's device key (C-7.6-39, ADR 2026-10.wk3m) in the Keystore beside it.
        single {
            TicketKeyStore(
                get(),
                FreeIssuers.parse(androidContext().resources.getStringArray(R.array.free_issuers)),
                keystore = if (ANYWHERE_WIRED) AndroidDeviceKeystore(androidContext().packageManager) else null,
                // Counts deep sleep, so "refused for an hour" means an hour on a dozing phone too.
                elapsed = SystemClock::elapsedRealtime,
            )
        }
        // The supporter badge (docs/SUPPORTER_BADGE.md, ADR 2026-10.r99s): the holder's toggle and held badges beside the
        // customer keys, and every peer's received badges verified at display time against this build's pinned keys.
        single { BadgeStore(get()) }
        // The sealed profile's MeshCore claim (ADR 2026-11.gsqu, Stage 4): the bound board's key and its sealed-only version.
        single { MeshcoreClaimStore(get()) }
        single { HiddenKnownStore(get()) }
        // The chats the user muted (ADR 2026-11.sp7k): SettingsStore's own, the one the notification gate reads.
        single<ChatMutes> { get<SettingsStore>().chatMutes }
        single { PeerBadges(get<PeerRepository>().observeBadges(), get<CoroutineScope>(), BadgeKeys.forBuild(BuildConfig.DEBUG)) }
        // A build without Knit Anywhere (release: ANYWHERE_WIRED off) hands the applier no key store, so an invite's
        // issuer and key are ignored without a word, as the room half is with the commons dark.
        single {
            RelayInviteApplier(
                get(),
                if (BuildConfig.COMMONS) get<CommonsRepository>() else null,
                get(),
                keys = if (ANYWHERE_WIRED) get<TicketKeyStore>() else null,
            )
        }
        // Single-shot signal that the rate/review prompt should show (drained by KnitApp).
        single { ReviewPromptInbox() }
        // Decides when to ask for an app rating and where to route it (installer-aware); no-op in demo builds.
        single { ReviewPromptStore(get()) }
        single { ReviewPrompter(androidContext(), get(), get(), get(), get()) }

        single {
            DatabaseKey(
                androidContext(),
                KeystoreSecret(androidContext(), DatabaseKey.KEY_ALIAS, DatabaseKey.KEY_FILE, cipher = get()),
            )
        }
        // Throws KeystoreUnavailableException, with every file left as it was, when the Keystore refuses the unwrap:
        // MeshService stands down and ui/StorageGate offers Try again (ADR 2026-10.47rw).
        single { LatticeDatabase.build(androidContext(), get<DatabaseKey>().getOrCreate()) }
        // Backup and restore (docs/BACKUP_FORMAT.md). The writer reads the identity file through its own
        // KeystoreSecret over the same alias and file IdentityKeyStore uses; the stager verifies a staged
        // database by opening it with the SQLCipher driver alone. Neither touches the live database's
        // write lock; the apply itself runs pre-Koin in KnitApplication (data/backup/RestoreApplier).
        single { BackupWriter(androidContext(), get(), BackupWriter.identitySecret(androidContext(), get()), get(), get(), get()) }
        single { RestoreStager(androidContext(), BackupWriter::openSqlCipher) }
        single { get<LatticeDatabase>().messageDao() }
        single { get<LatticeDatabase>().peerDao() }
        single { get<LatticeDatabase>().peerNicknameDao() }
        single { get<LatticeDatabase>().peerLocalPhotoDao() }
        single { get<LatticeDatabase>().reactionDao() }
        single { get<LatticeDatabase>().pinDao() }
        single { get<LatticeDatabase>().blobDao() }
        single { get<LatticeDatabase>().groupDao() }
        single { get<LatticeDatabase>().blobVerdictDao() }
        single { get<LatticeDatabase>().forwardDao() }
        single { get<LatticeDatabase>().ratchetDao() }
        single { get<LatticeDatabase>().groupRatchetDao() }
        single { get<LatticeDatabase>().groupRootDao() }
        single { get<LatticeDatabase>().messageReceiptDao() }
        single { get<LatticeDatabase>().readMarkDao() }
        single { get<LatticeDatabase>().draftDao() }
        single { get<LatticeDatabase>().commonsDao() }
        single { get<LatticeDatabase>().metPeerDao() }
        single { get<LatticeDatabase>().savedFileDao() }
        single { get<LatticeDatabase>().attachmentHolderDao() }
        // Where the repositories below report what they wrote (data/changes): the debug build's USB control change log,
        // nothing in release (di/DataChangeWiring in each variant).
        single<DataChangeSink> { dataChangeSink(androidContext()) }
        single { MessageRepository(get(), changes = get()) }
        single { ThreadMediaRepository(get()) }
        // Judges an inbound reply's quote against the original it names (ADR 2026-10.gpa3), labelling a rebuilt
        // quote in the reader's own strings; one backlog batch is one write transaction.
        single {
            val db = get<LatticeDatabase>()
            QuoteVerifier(
                messages = get(),
                labels = { quoteLabels(androidContext()) },
                transact = { block -> db.withWriteTransaction { block() } },
            )
        }
        // The name-clash fade (ADR 2026-10.k8ge): the never-stale anchors, shared on the app scope so every screen's
        // directory reads one authored-in query; the stamps bank in one write transaction on the metrics tick.
        single { LabelAnchors.from(get(), get(), get<SettingsStore>(), get<Identity>(), get<CoroutineScope>()) }
        single {
            val db = get<LatticeDatabase>()
            val fade =
                LabelFade(
                    anchors = get(),
                    clock = System::currentTimeMillis,
                    ticks = LabelFade.hourly(),
                    transact = { block -> db.withWriteTransaction { block() } },
                )
            PeerRepository(
                get(),
                get<SettingsStore>(),
                get<Identity>(),
                fade = fade,
                changes = get(),
                shown = get(),
                nicknames = get(),
                localPhotos = get(),
            )
        }
        // Crash reports. The capture-side CrashStore is built by hand in KnitApplication.onCreate BEFORE
        // startKoin, so a crash inside startup itself is still captured; this is the reader side over the
        // same fixed directory (crashStore() is the single definition of the path, so the two can't drift).
        // Two instances is deliberate and harmless — CrashStore holds no state beyond that File.
        single { crashStore(androidContext()) }
        // Applies the known-contact-name redaction pass the dying handler couldn't run (the names live in
        // the encrypted DB and DataStore) and stages the share copy under cacheDir/crash.
        single { CrashReports(androidContext(), get(), get(), get(), get()) }
        // The one thing CrashHandler structurally cannot see — a native crash — read back from the
        // platform's own exit records. ADR 028 named this as the follow-on; ModelLoadGuard consumes it.
        single { ProcessExitReasons(androidContext()) }
        // Whether this phone is a generic system image over an older vendor, read once from its build fingerprints:
        // hosting a Wi-Fi Direct group (ADR 2026-10.w3dw) and a call's microphone (ADR 2026-10.kw29) work around it.
        single {
            DeviceImage.read(
                fingerprint = Build.FINGERPRINT,
                partitions =
                    runCatching { Build.getFingerprintedPartitions().associate { it.name to it.fingerprint } }.getOrDefault(
                        emptyMap(),
                    ),
            )
        }
        single { ReactionRepository(get(), get(), changes = get()) }
        single { PinRepository(get(), get()) }
        // Delete-for-me: one message's row, reactions, pin, receipt rows and unreferenced blob. The chat and the debug
        // bridge's PURGE share it, so what a deleted message leaves behind cannot differ between them.
        single { LocalMessageDelete(get(), get(), get(), get(), get(), get(), PendingEditRepository(get())) }
        // Who has acked each message — the message-details screen's per-recipient delivery split. Owns the
        // delivery write (tick + acker row in one transaction), so it wraps MessageRepository.
        single { MessageReceiptRepository(get(), get(), get()) }
        // The reader's durable outbox of read receipts (ADR 2026-11.z6jw); written by the mesh only.
        single { ReadMarkRepository(get(), get()) }
        // BlobRepository: blobDao, messageDao, peerDao, settings, blobVerdictDao, groupDao, forwardDao, db,
        // savedFileDao.
        single { BlobRepository(get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), changes = get()) }
        // The composer's sticker tray (ADR 2026-11.rk6d): saved stickers name blobs, and BlobRepository lets them go.
        single { get<LatticeDatabase>().stickerDao() }
        single { StickerRepository(get(), get(), get()) }
        // The sticker packs other apps handed Knit (ADR 2026-12.xhy9), kept in their own rows. The DAO is in every build,
        // as the tables are; the import and what reads the packs are `di/StickerPackWiring`'s.
        single { get<LatticeDatabase>().stickerPackDao() }
        single { GroupRepository(get(), get(), get(), get(), get(), changes = get()) }
        // Store-and-forward custody for DMs, backed by the encrypted forward_store table. Takes the shared
        // StoreDigest (from meshModule) so every carry-store mutation keeps the cue-plane content digest in sync, and the
        // MeshMetrics (from meshModule too) its group gate counts refusals on (ADR 2026-10.7mqm),
        // plus the LatticeDatabase so store/remove/sweep run their DB writes in a transaction under the repo mutex.
        // The concrete class is registered too: YourMeshViewModel reads its "carrying for others" projection,
        // which is a UI read and deliberately not on the seam (the seam's fakes model custody, not counts).
        single { ForwardRepository(get(), get(), get(), metrics = get(), carry = get<CarryLedger>()) }
        single<ForwardStore> { get<ForwardRepository>() }
        // DM epoch-ratchet session state (docs/FORWARD_SECRECY_RATCHET.md), in the encrypted DB so the
        // ratchet advance commits in the same transaction as the message row it decrypted/sealed.
        single<RatchetStore> { RatchetRepository(get()) }
        // Group sender-key ratchet state (docs/GROUP_FORWARD_SECRECY.md), same transactional posture.
        single<GroupRatchetStore> { GroupRatchetRepository(get()) }
        // The spool plane's shared group roots (docs/SPOOL_PROTOCOL.md §3.2). Deliberately NOT scoped to the
        // Internet plane's own lifetime: a device with the plane off still adopts and re-gossips roots, which
        // is what carries one across a plane-off member sitting between two plane-on ones.
        single<GroupRootStore> { GroupRootRepository(get()) }
        // Unsent composer text, one row per thread. App-scoped on purpose: the write that keeps a draft is
        // started as the user leaves the chat, so it cannot run on the screen's own scope.
        single { DraftRepository(get(), get<CoroutineScope>()) }
        single { CommonsRepository(get(), get(), get()) }
        // The phones this one has met — the lifetime union of the nearby set, for the Your mesh screen.
        single { MetPeerRepository(get(), get()) }
        single<CommonsStore> { get<CommonsRepository>() }
        // The presence keys (ADR 2026-11.xp6d): who this phone hands its key to, and the rows the key engine and the
        // Bluetooth plane's resolver read. The commons store is always bound, so the commons-accept backfill reads it.
        single { DirectContacts(get(), get(), get(), get<CommonsStore>(), get<Identity>()) }
        single { PresenceKeyRepository(get()) }
    }
