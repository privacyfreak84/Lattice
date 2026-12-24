package org.lattice.di

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import org.lattice.BuildConfig
import org.lattice.badge.BadgeKeys
import org.lattice.call.CallManager
import org.lattice.call.CaptureHealth
import org.lattice.call.OwnIceServers
import org.lattice.call.VoiceNoteSpeech
import org.lattice.contacts.DirectContacts
import org.lattice.data.AttachmentIdentities
import org.lattice.data.AvatarStore
import org.lattice.data.LatticeDatabase
import org.lattice.data.LinkCardStore
import org.lattice.data.LocalMessageDelete
import org.lattice.data.MessageReceiptRepository
import org.lattice.data.PinRepository
import org.lattice.data.ReactionRepository
import org.lattice.data.StickerRepository
import org.lattice.data.commons.CommonsRepository
import org.lattice.data.crypto.IdentityKeyStore
import org.lattice.data.forward.ForwardRepository
import org.lattice.data.image.PreviewThumbs
import org.lattice.data.meshcore.MeshcoreSetupStore
import org.lattice.data.presencekey.PresenceKeyRepository
import org.lattice.data.relay.FreeUploads
import org.lattice.data.relay.RelayStatusRepository
import org.lattice.data.settings.AwareSwitch
import org.lattice.data.settings.BadgeStore
import org.lattice.data.settings.CallPreferenceStore
import org.lattice.data.settings.ChatMutes
import org.lattice.data.settings.HiddenKnownStore
import org.lattice.data.settings.IncomingCallStore
import org.lattice.data.settings.MeshcoreClaimStore
import org.lattice.data.settings.OwnIceStore
import org.lattice.data.settings.SettingsStore
import org.lattice.data.settings.TicketKeyStore
import org.lattice.data.sticker.StickerPackSource
import org.lattice.identity.Identity
import org.lattice.linkpreview.LinkPreviewService
import org.lattice.location.LocationSource
import org.lattice.mesh.MeshController
import org.lattice.mesh.RadioSupport
import org.lattice.mesh.lora.BoardKind
import org.lattice.mesh.lora.LoraPlaneStatus
import org.lattice.mesh.lora.LoraStatusRepository
import org.lattice.mesh.lora.meshcore.MeshcoreForget
import org.lattice.mesh.power.LowPowerSource
import org.lattice.moderation.ImageScreeningService
import org.lattice.redact.FaceDetector
import org.lattice.transfer.TransferManager
import org.lattice.translate.ChatTranslation
import org.lattice.translate.ReaderLanguage
import org.lattice.ui.StorageGate
import org.lattice.ui.addcontact.AddContactViewModel
import org.lattice.ui.backup.BackupViewModel
import org.lattice.ui.blocked.BlockedUsersViewModel
import org.lattice.ui.call.GroupWalkieEntry
import org.lattice.ui.chat.ChatViewModel
import org.lattice.ui.chat.MeshcoreNaming
import org.lattice.ui.chat.MessageDetailsViewModel
import org.lattice.ui.chatlist.ChatListViewModel
import org.lattice.ui.commons.CommonsDetailsViewModel
import org.lattice.ui.contacts.ContactsViewModel
import org.lattice.ui.diagnostics.CrashLogViewModel
import org.lattice.ui.diagnostics.DiagnosticsViewModel
import org.lattice.ui.diagnostics.FieldLogViewModel
import org.lattice.ui.group.GroupDetailsViewModel
import org.lattice.ui.lora.LoraRadioViewModel
import org.lattice.ui.media.ChatMediaViewModel
import org.lattice.ui.onboarding.OnboardingViewModel
import org.lattice.ui.preset.StartingPointViewModel
import org.lattice.ui.profile.ProfileDetailsViewModel
import org.lattice.ui.profile.ProfileViewModel
import org.lattice.ui.relay.InternetRelayViewModel
import org.lattice.ui.requests.MessageRequestsViewModel
import org.lattice.ui.smsrequests.SmsRequestsViewModel
import org.lattice.ui.search.SearchViewModel
import org.lattice.ui.settings.AppearanceViewModel
import org.lattice.ui.settings.ChatSettingsViewModel
import org.lattice.ui.settings.SettingsViewModel
import org.lattice.ui.share.OutsideUris
import org.lattice.ui.update.PeerUpdateViewModel
import org.lattice.ui.yourmesh.YourMeshViewModel
import org.lattice.update.AndroidAppBuild
import org.lattice.update.PeerUpdates
import org.lattice.update.UpdateInstaller

val uiModule =
    module {
        // A DM's half of a peer update (ADR 2026-11.29m7), beside ChatViewModel and keyed the same way. Its seams are
        // absent in a build without peer updates, so it shows nothing there.
        viewModel { params ->
            PeerUpdateViewModel(
                conversationId = params.get(),
                updates = if (BuildConfig.PEER_UPDATE) get<PeerUpdates>() else null,
                installer = if (BuildConfig.PEER_UPDATE) get<UpdateInstaller>() else null,
                build = if (BuildConfig.PEER_UPDATE) get<AndroidAppBuild>() else null,
                staging = get(),
                transfers = get(),
                settings = get(),
            )
        }
        // ChatViewModel takes the conversationId (the Nearby room, a peer's node id, or a group id) as a
        // runtime param; the rest (incl. GroupRepository) are resolved by type.
        viewModel { params ->
            ChatViewModel(
                params.get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get<LinkCardStore>(),
                get<LinkPreviewService>(),
                get<LocationSource>(),
                get<RelayStatusRepository>().facts,
                get<LoraStatusRepository>().facts,
                androidContext(),
                get<TransferManager>(),
                get<CommonsRepository>(),
                get<AttachmentIdentities>(),
                if (CALLS_WIRED) get<CallManager>() else null,
                freeUploads = if (ANYWHERE_WIRED) get<FreeUploads>() else null,
                preferMeshCalls = if (LIVE_CALLS_WIRED && WALKIE_WIRED) get<CallPreferenceStore>().preferMesh else flowOf(false),
                // The group chat's Mesh call button (`GROUP_WALKIE_WIRED`).
                groupWalkie = if (GROUP_WALKIE_WIRED) get<GroupWalkieEntry>() else null,
                directLinksOn = if (DIRECT_LINKS_WIRED) get<SettingsStore>().directLinksEnabled else flowOf(false),
                noteSpeech = if (STT_WIRED) get<VoiceNoteSpeech>() else null,
                translation = if (TRANSLATE_WIRED) get<ChatTranslation>() else null,
                pins = get<PinRepository>(),
                localDelete = get<LocalMessageDelete>(),
                outsideUris = get<OutsideUris>(),
                // Each bridged room by its own kind's facts, and the MeshCore board's own name (ADR 2026-11.gsqu, Stage 6).
                loraRooms = get<LoraStatusRepository>().perKind,
                meshcoreBoardName = get<MeshcoreClaimStore>().boardKey.map(::meshcoreBoardName),
                // The board's live name, its owner's handle, off its plane's face (ADR 2026-11.f4d3), where the build carries it.
                meshcoreNaming =
                    if (BuildConfig.MESHCORE_PLANE) {
                        getOrNull<LoraPlaneStatus>(loraPlane(BoardKind.MESHCORE))
                            ?.status
                            ?.map { status ->
                                status.meshcore?.let { face ->
                                    face.handle?.let { MeshcoreNaming(it, face.namedDefault, face.handleUnpostable) }
                                }
                            }?.distinctUntilChanged()
                            ?: flowOf(null)
                    } else {
                        flowOf(null)
                    },
                // Whether the bound MeshCore board may share where it is, off its plane's status, where the build carries it.
                meshcoreSharesPosition =
                    if (BuildConfig.MESHCORE_PLANE) {
                        getOrNull<LoraPlaneStatus>(loraPlane(BoardKind.MESHCORE))
                            ?.status
                            ?.map { it.meshcore?.sharesPosition }
                            ?.distinctUntilChanged()
                            ?: flowOf(null)
                    } else {
                        flowOf(null)
                    },
                faces = if (FACE_REDACTION_WIRED) get<FaceDetector>() else null,
                mutes = get<ChatMutes>(),
                stickers = get<StickerRepository>(),
                stickerPacks = if (STICKER_PACKS_WIRED) get<StickerPackSource>() else null,
                previewThumbs = get<PreviewThumbs>(),
                // An album's pictures and a delete outlive the chat screen (ADR 2026-12.tpnz).
                appScope = get<CoroutineScope>(),
            )
        }
        viewModel {
            ChatListViewModel(
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get<TransferManager>(),
                get<RelayStatusRepository>().facts,
                get<LoraStatusRepository>().facts,
                androidContext(),
                get<CommonsRepository>(),
                get<ReactionRepository>(),
                receipts = get<MessageReceiptRepository>(),
                loraRooms = get<LoraStatusRepository>().perKind,
                mutes = get<ChatMutes>(),
                contactRequests = get<SettingsStore>().contactRequests,
            )
        }
        viewModel { ContactsViewModel(get(), get(), get(), get(), get(), get()) }
        // The scoped thread is an optional runtime param — "Search" in a chat's overflow; none is app-wide search.
        viewModel { params ->
            SearchViewModel(
                get(),
                get(),
                get(),
                get(),
                get(),
                get<LoraStatusRepository>().facts,
                androidContext(),
                get<CommonsRepository>(),
                inConversation = params.getOrNull(),
                loraRooms = get<LoraStatusRepository>().perKind,
            )
        }
        viewModel {
            DiagnosticsViewModel(
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                radios = RadioSupport.probe(androidContext()),
                loraFacts = get<LoraStatusRepository>().facts,
                hostGuard = get(),
                captureHealth = if (LIVE_CALLS_WIRED) get<CaptureHealth>() else null,
                awareSwitchOn = get<AwareSwitch>().on,
                hiddenKnown = get<HiddenKnownStore>(),
                presenceKeyHolders = get<PresenceKeyRepository>().observePeersWithKeys(),
                directContacts = get<DirectContacts>().observe(),
            )
        }
        viewModel { CrashLogViewModel(get(), get()) }
        viewModel { FieldLogViewModel(get(), get(), get(), get()) }
        // Your mesh: the plain-words companion to Diagnostics. Reads the concrete ForwardRepository for its
        // "carrying now" count — a UI projection deliberately kept off the ForwardStore seam.
        viewModel { YourMeshViewModel(get(), get(), get(), get<ForwardRepository>(), get()) }
        viewModel {
            ProfileViewModel(
                get(),
                get(),
                get(),
                get(),
                get<CoroutineScope>(),
                // The own badge's switch, only where Knit Anywhere is wired: elsewhere no key or badge is ever held.
                badges = if (ANYWHERE_WIRED) get<BadgeStore>() else null,
                ticketKeys = get<TicketKeyStore>(),
                pins = BadgeKeys.forBuild(BuildConfig.DEBUG),
                names = get(),
            )
        }
        viewModel { OnboardingViewModel(get(), get(), names = get(), presets = get()) }
        viewModel { AppearanceViewModel(get()) }
        viewModel { ChatSettingsViewModel(get(), reader = if (TRANSLATE_WIRED) get<ReaderLanguage>() else null) }
        viewModel {
            SettingsViewModel(
                get(),
                get(),
                get<RelayStatusRepository>().facts,
                get<LoraStatusRepository>().facts,
                // A build without own servers (OWN_ICE_WIRED off) never names one, whatever the store holds.
                if (OWN_ICE_WIRED) get<OwnIceStore>().ownIce else flowOf(OwnIceServers()),
                get(),
                get<LowPowerSource>().posture,
                intake = get<IncomingCallStore>().intake,
                liveCalls = LIVE_CALLS_WIRED,
                meshCalls = WALKIE_WIRED,
                awareSwitch = get(),
                presets = get(),
                // Settings › Connections draws the direct links switch only in a build that wires links.
                directLinksWired = DIRECT_LINKS_WIRED,
            )
        }
        viewModel { StartingPointViewModel(get(), get<SettingsStore>().spoolConsented) }
        viewModel {
            BackupViewModel(
                androidContext(),
                get(),
                get(),
                // A restore loses this phone's MeshCore setup records: the dialog warns, where the build carries the plane.
                meshcoreSetupOnPhone =
                    if (BuildConfig.MESHCORE_PLANE) {
                        getOrNull<MeshcoreSetupStore>()?.let { store -> suspend { store.anyRecord() } }
                    } else {
                        null
                    },
            )
        }
        // ProfileDetailsViewModel takes the tapped peer's node id as a runtime param.
        viewModel { params ->
            ProfileDetailsViewModel(
                params.get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get<CoroutineScope>(),
                get<RelayStatusRepository>().statuses,
                androidContext(),
                calls = if (CALLS_WIRED) get<CallManager>() else null,
                pins = get<PinRepository>(),
                mutes = get<ChatMutes>(),
                avatars = get<AvatarStore>(),
            )
        }
        // MessageDetailsViewModel takes the long-pressed message's id as a runtime param.
        viewModel { params ->
            MessageDetailsViewModel(
                params.get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get<MeshController>().loraRadioReached,
                blobs = get(),
                context = androidContext(),
            )
        }
        // ChatMediaViewModel takes the thread's conversation id as a runtime param (ADR 2026-11.dgvf).
        viewModel { params ->
            ChatMediaViewModel(
                conversationId = params.get(),
                media = get(),
                blobs = get(),
                peers = get(),
                settings = get(),
                identity = get<Identity>(),
                flaggedHashes = get<ImageScreeningService>().observeFlaggedHashes(),
                linkCards = get<LinkCardStore>(),
                export = get(),
                context = androidContext(),
            )
        }
        // GroupDetailsViewModel takes the group id as a runtime param; the rest are resolved by type.
        viewModel { params ->
            GroupDetailsViewModel(
                params.get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                androidContext(),
                mutes = get<ChatMutes>(),
                groupWalkie = if (GROUP_WALKIE_WIRED) get<GroupWalkieEntry>() else null,
            )
        }
        // A commons' room details, keyed by its conversation id; no store while the commons is hidden.
        viewModel { params ->
            CommonsDetailsViewModel(
                params.get(),
                if (BuildConfig.COMMONS) get<CommonsRepository>() else null,
                get(),
                get<MeshController>(),
                get<RelayStatusRepository>().facts,
                get(),
                androidContext(),
                mutes = get<ChatMutes>(),
            )
        }
        viewModel { BlockedUsersViewModel(get(), get()) }
        if (BuildConfig.SMS_PLANE) {
            viewModel { SmsRequestsViewModel(get(), get(), get()) }
        }
        viewModel {
            MessageRequestsViewModel(get(), get(), get(), get(), get(), get(), androidContext(), get<SettingsStore>().contactRequests)
        }
        viewModel { AddContactViewModel(get(), get(), get(), get(), get(), relays = get()) }
        // Same seam as the mesh's: no store while the commons is hidden, so the relay editor draws no room.
        viewModel {
            InternetRelayViewModel(
                get(),
                get(),
                if (BuildConfig.COMMONS) get<CommonsRepository>() else null,
                get<MeshController>(),
                inbox = get(),
                applier = get(),
                gate = get(),
                // In every build: removing a relay forgets a ticket the debug bridge imported even where no key exists.
                ticketKeys = get<TicketKeyStore>(),
                // A row's call details (TURN, STUN, casts, the ticket and its key) only where calls or Knit Anywhere are
                // wired, and its free tickets' switch only where Knit Anywhere is.
                spoolTickets = if (CALLS_WIRED || ANYWHERE_WIRED) get<SettingsStore>() else null,
                freeUploads = if (ANYWHERE_WIRED) get<FreeUploads>() else null,
            )
        }
        // The radio screen drives the bound board: Meshtastic's plane, and MeshCore's with its Forget only where the build
        // carries that plane (ADR 2026-11.gsqu's Stage 7 amendment); a release build resolves neither and reads as before.
        viewModel {
            LoraRadioViewModel(
                settings = get(),
                lora = get(loraPlane(BoardKind.MESHTASTIC)),
                boards = get(),
                notifier = get(),
                meshcore = if (BuildConfig.MESHCORE_PLANE) getOrNull<LoraPlaneStatus>(loraPlane(BoardKind.MESHCORE)) else null,
                forget = if (BuildConfig.MESHCORE_PLANE) getOrNull<MeshcoreForget>() else null,
                names = if (BuildConfig.MESHCORE_PLANE) get() else null,
            )
        }
        // What MainActivity opens on a worker before KnitApp composes — exactly what KnitApp's first composition
        // reads (ReviewPrompter → the database, MeshController → the identity keys), so those become cache hits —
        // and the Try again screen when the Keystore refuses (ADR 2026-10.47rw). SEED_DEMO builds skip the
        // controller, as KnitApp does.
        single {
            val koin = getKoin()
            StorageGate(
                scope = get(),
                openStorage = {
                    koin.get<LatticeDatabase>()
                    koin.get<IdentityKeyStore>().keys()
                    if (!BuildConfig.SEED_DEMO) koin.get<MeshController>()
                },
            )
        }
    }
