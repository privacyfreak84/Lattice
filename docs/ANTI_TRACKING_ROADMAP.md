# Lattice Anti-Tracking Program (codename VEIL)

| | |
| --- | --- |
| Status | Planned. Nothing in this document is implemented yet. |
| Written | 2026-12-14 |
| Code baseline | `98b2dae` (`main`, 2026-08-17). Every audit finding below was read from this commit. |
| Owner | F |
| Supersedes | SMS transport work as the active priority (see section 1.2) |

This is the source of truth for making Lattice resistant to physical tracking and metadata
analysis. `AGENTS.md` routes here before any change to discovery adverts, the link handshake, the wire
envelopes, relay timing, or custody keying. Durable decisions made while executing this plan go to
`.agents/memory/decisions.md`; the one-paragraph summary lives in `.agents/memory/roadmap.md`.

## 0. How to use this document

**Conventions.** Findings are `F#`, adversaries `A#`, goals `G#`, non-goals `N#`, principles `P#`,
decisions `D#`, risks `R#`, KPIs `K#`. A number tagged **(H)** is a hypothesis: a starting value to be
calibrated by measurement in Phase 0 or 1, not a requirement. Effort sizes are in focused work sessions:
S = 1-2, M = 3-6, L = 7-15, XL = 15+.

**Working rules.**

1. Bottom-up. Mechanism first, then a test that proves it, then a measurement on real radios, then
   (last) any UI. No UI work starts for a feature until its mechanism has passed its gate.
2. Measure before and after. Phase 0 builds the instruments. A phase is not done until its KPIs are
   re-measured and recorded in the phase's exit note.
3. Small, atomic commits. Each deliverable below is written to fit one or a few commits.
4. One coordinated wire break (section 7), not many. Anything that changes bytes on the air or the wire
   waits for it. Everything else lands on `main` as it is finished.
5. Honest limits stay in the document. If a goal can only be bounded and not achieved, it says so.

## 1. Mission and scope

### 1.1 Mission

Make it expensive for an observer to answer three questions about a Lattice user:

1. **Where have they been?** (physical tracking by emissions)
2. **Who do they talk to, and when?** (social graph and timing)
3. **Are they a Lattice user at all?** (participation)

Message content is already end-to-end encrypted and is out of scope here except where its metadata leaks.

**In scope:** Android phones only, BLE and Wi-Fi Aware, no Google Play Services, no companion hardware.
The companion-radio option (a dedicated device that randomizes its RF fingerprint) was considered on
2026-12-14 and deferred; see Track R3.

### 1.2 Parked work: SMS transport

SMS bootstrapping (batch 5) is parked because it stalled the project. State at parking:

- Built: `SmsTransport` receive-side rewrite, `OwnProfileEnvelope`, `SmsBootstrap` (explicit-accept
  gate), `SmsRequestsViewModel`/`SmsRequestsScreen`, nav wiring, v2 to v3 migration.
- Open: the pending-requests screen was observed empty on a real device after first contact. Debug
  logging for the whole receive chain landed in `98b2dae`; root cause is unconfirmed.
- `.agents/context/sms-transport.md` still describes parts of batch 5 as "not yet built". Those parts
  are built; the doc carries a status banner.

SMS may return only if all of these hold:

1. Its threat model is written first. SMS is an exit to the carrier network: the carrier sees both phone
   numbers, timing and size. It can only return as a labelled, non-anonymous "reach" lane, never as part
   of the anonymity story.
2. The empty-screen defect is root-caused with the existing logging.
3. It does not delay any phase gate in this document.
4. An ADR records the decision.

## 2. Threat model

### 2.1 Assets

| Asset | Meaning |
| --- | --- |
| Presence and movement | Where and when a device was observed |
| Identity binding | Which `nodeId` (and so which person) a transmission belongs to |
| Social graph | Who communicates with whom; group membership |
| Timing and volume | When messages are sent, how many, how large |
| Participation | The fact that someone runs Lattice |
| Content | Message bodies (already protected end to end) |

### 2.2 Adversaries

| ID | Adversary | Capabilities | In scope |
| --- | --- | --- | --- |
| A1 | Casual local scanner | A phone or microcontroller in one place; reads adverts and discovery frames; may connect | Yes |
| A2 | Persistent multi-site observer | Several fixed scanners over days; logs everything; correlates sightings across places and time | Yes |
| A3 | Link-level attacker | Follows connections with a BLE or Wi-Fi sniffer; may actively probe (connect to advertisers) or sit in the middle within radio range | Yes |
| A4 | Malicious mesh participants | Protocol-compliant nodes, many identities (Sybil), colluding, relaying and storing everything they see | Yes |
| A5 | RF forensics | SDR that fingerprints the transmitter hardware (frequency offset, I/Q imperfections, clock skew) | Bounded: see 2.4 |
| A6 | Global or state-level | Carrier and ISP visibility, seized or compromised devices, OS-level compromise | No |

Capabilities by adversary:

| | Hears adverts | Sniffs links | Injects/probes | Runs relays | SDR | Persistent |
| --- | --- | --- | --- | --- | --- | --- |
| A1 | yes | no | maybe | no | no | no |
| A2 | yes | maybe | no | no | no | yes |
| A3 | yes | yes | yes | no | no | no |
| A4 | yes | yes (as peer) | yes | yes | no | yes |
| A5 | yes | no | no | no | yes | yes |

### 2.3 Goals and non-goals

| ID | Goal |
| --- | --- |
| G1 | Adverts and discovery frames are unlinkable across rotation epochs and to any `nodeId` |
| G2 | Links are confidential and hide identity from passive observers, and from active probers that do not already know the node's key |
| G3 | No relay or observer learns the sender or recipient of a cell (honest-but-curious model) |
| G4 | Matching footprints: within one protocol version, every node's externally visible shape (sizes, cadence, session structure) is the same, so shape is not a fingerprint |
| G5 | Entry exposure is bounded: the first node a message touches cannot tell it originated there beyond the anonymity set |
| G6 | Delay tolerance and custody convergence are preserved (delivery in hours to days, no regression of the convergence rule) |
| G7 | Forward secrecy and deniable authentication for messages |
| G8 | Bounded cost: battery and storage stay in budget; when power is short the system goes quiet instead of changing shape |

| ID | Non-goal |
| --- | --- |
| N1 | Hiding the existence of an RF emission from an SDR (A5); see 2.4 |
| N2 | Protecting against an adversary who is a legitimate contact |
| N3 | Protecting against a compromised OS or a seized, unlocked device |
| N4 | Defeating a global passive adversary correlating whole-mesh timing |
| N5 | Creating a crowd. Blending needs other users; we can bound what a small crowd leaks, not remove it |
| N6 | Internet-scale anonymity. This is a local mesh, not a Tor replacement |

### 2.4 Honest limits

- **RF fingerprinting (A5).** Published work shows phones can be re-identified from hardware
  imperfections in under a minute, bypassing MAC randomization. The one demonstrated defense (randomizing
  the carrier frequency offset) is implemented in chipset firmware, which an Android app cannot reach.
  Our software goal is therefore unlinkability between the RF identity and the Lattice identity, plus
  reduced exposure time. The phone remains fingerprintable through its own other beacons whether or not
  Lattice runs.
- **The service marker.** A fixed BLE service UUID and Wi-Fi Aware service name tell a scanner "this is
  Lattice". Background scanning on Android needs such a filter, so this is only partly removable.
- **Crowd size.** Matching footprints and cover traffic scale with the number of users nearby.
- **Sybil and flooding abuse.** Removing sender authentication from relays (G3) makes spam control
  harder. Section 6, Phase 4.7 addresses it; it remains the weakest part of the design.

## 3. Ground-truth audit (as of `98b2dae`)

Severity is against the in-scope adversaries. "Closed by" names the phase that fixes it.

| ID | Finding | Evidence | Exposes | Adv. | Sev. | Closed by |
| --- | --- | --- | --- | --- | --- | --- |
| F1 | Every BLE advert carries the stable 16-byte `nodeId` in clear | `mesh/bluetooth/BleAdvertPayload.kt` | Identity, presence | A1 A2 | Critical | 3 |
| F2 | Wi-Fi Aware publish and cue payload is the text `nodeId\|version\|d<digest>` | `mesh/wifiaware/NanCueCodec.kt` | Identity, presence | A1 A2 | Critical | 3 |
| F3 | The advert's digest cue (low 32 bits of the store version) changes out of step with address rotation, so it links rotations | `BleAdvertPayload.kt`, `StoreDigest.kt` | Linkage across epochs | A1 A2 | High | 3 |
| F4 | Fixed service UUID and NAN service name act as a "Lattice user" flag | `BleConstants.kt`, `WifiAwareTransport.kt` | Participation | A1 A2 | Medium (partly inherent) | accept; 5 reduces exposure |
| F5 | Always-on connectable, scannable adverts about once a second at medium TX power | `BleAdvertiser.kt` (`start`) | Exposure time and range; RF fingerprint samples | A1 A2 A5 | High | 1 |
| F6 | Links are not confidential: BLE uses insecure L2CAP channels; the NDP uses one app-wide PMK that ships in the source | `BluetoothMeshTransport.kt` (`listenUsingInsecureL2capChannel`, `createInsecureL2capChannel`); `WifiAwareTransport.kt` (`setPmk(PMK)`) | Every link byte, including metadata | A3 | Critical | 2 |
| F7 | `HELLO` sends the `nodeId` in plaintext and unauthenticated; the accept-any responder reveals it to anyone who connects | `mesh/link/LinkHandshake.kt` | Identity | A3 | Critical | 2 |
| F8 | Routing metadata in clear: `type`, `id`, `senderId`, `sentAt`, `recipientId`, group roster. The Ed25519 signature is verifiable by anyone, so authorship is non-deniable | `mesh/protocol/Wire.kt` (`RelayEnvelope`) | Social graph, timing, authorship | A3 A4 | Critical | 4 |
| F9 | `ttl`/`hops` are in clear and unsigned; `hops == 0` marks the originator at the first hop. `senderId` equal to the link peer's `nodeId` proves origin outright | `Wire.kt` (`WireEnvelope`, `relayed()`) | Entry point | A3 A4 | High | 4, 5 |
| F10 | The frame `id` is identical at every hop and every site, so one flood can be traced end to end | `Wire.kt`, `SeenSet.kt` | Flood tracing, multi-site correlation | A2 A4 | High | 4, 5 |
| F11 | Relay timing is a 150 ms jitter window and nothing else: no batching, no reordering, send order follows store order | `MeshRouter.kt` | Timing correlation | A2 A4 | Medium | 1, 5 |
| F12 | `PROFILE` frames (display name, status, avatar hash bound to `nodeId`) flood and are custodied in clear | `InboundPipeline.kt`, `Wire.kt` | Identity binding for anyone relaying | A3 A4 | High | 4 |
| F13 | Per-peer state is keyed by `nodeId` throughout (presence, backoff, promotion, NAN rotation) | `BlePresenceTracker.kt`, `ConnectBackoffPolicy.kt`, `PromotionPolicy.kt`, `WifiAwareTransport.kt` | Structural: blocks identity-free peering | n/a | Structural | 2 |
| F14 | Static keys with no forward secrecy; receipts, reactions and typing cues are signed but clear metadata | `.agents/memory/roadmap.md`, `e2e-encryption.md` | Retroactive decryption, behaviour metadata | A4 | High | 5, 7 |
| F15 | Blob requests relay hop by hop by content hash | `Wire.kt` (`BLOB_REQ`) | What a user fetches | A4 | Medium | 4 |

**What is already good and must be preserved:** flooding with no routing table (a routing table would be
a tracking oracle); end-to-end encrypted content; identity independent of any radio address
(`BlePresenceTracker`); signature and verbatim-forwarding discipline (`signed`/`sig` pass through relays
byte for byte); the convergent custody rule; injectable jitter and fakes that make `MeshRouter` testable
off-device.

## 4. Design doctrine

These are the rules every phase is checked against. A change that violates one needs an ADR first.

| ID | Principle |
| --- | --- |
| P1 | No identity is ever sent in clear on the air, and none is sent at all before an encrypted channel exists. |
| P2 | Every on-air identifier rotates each epoch and cannot be linked to the previous epoch's. Rotation covers all fields together (token, cue, PSM, counters). No field may be monotonic or slow-changing. |
| P3 | Relays see only what forwarding needs: a dedup key, a coarse expiry, a hop budget, a purge commitment. Sender, recipient, type and time live in the recipient-only layer. |
| P4 | Flooding stays the distribution primitive, store-and-forward custody stays, and the convergence rule stays (every bound is an identical global constant on every node). |
| P5 | One footprint. A single versioned `FootprintProfile` defines every externally visible size and cadence. Nothing user-tunable may change shape; low battery, load and idleness change participation, never shape. |
| P6 | Spend cost where the threat is. Link-level cover (cheap, defends A1-A3) before store-level cover (expensive, defends A4). |
| P7 | Prefer silence to shape-shifting. A node that cannot afford the footprint goes quiet. |
| P8 | Identity-free peers. The engine works on link sessions. An authenticated `nodeId` is an optional attribute a session earns through its handshake. |
| P9 | Vetted primitives only. Compose standard constructions; do not invent. Every construction has published test vectors and an external review before release. |
| P10 | Treat all input as hostile and never throw out of an inbound handler (existing mesh invariant); parsers fail closed. |
| P11 | One wire break. All wire-affecting work stays behind a gate until Epoch Zero (section 7). |

## 5. Target architecture

### 5.1 Layers

```text
L8  End-to-end     ratchet sessions, sealed sender, deniable MAC                   Phase 7
L7  Roles          entry discipline, guards, per-epoch roles, exit rule            Phase 6
L6  Shaping        FootprintProfile, session quantum, hold + shuffle, link cover   Phase 5
L5  Distribution   flood + DTN custody keyed by cell id, purge commitments         Phase 4
L4  Cells          fixed-size cells, blinded mailbox tags, fragmentation           Phase 4
L3  Link           Noise NN (anonymous) and IK (contact), fixed-size records       Phase 2
L2  Discovery      rolling rendezvous tokens, salted cue, constant-shape adverts   Phase 3
L1  Exposure       advert schedule, TX power, Beacon/Seeker role per epoch         Phase 1
L0  Radio          BLE advert + L2CAP, Wi-Fi Aware discovery + NDP   (OS owns MAC, IP, PHY)
```

L0 is not ours. Android picks the radio addresses, the NDP link-local address and the physical-layer
behaviour. Our job is to make sure nothing above L0 gives an observer what L0 hides.

### 5.2 How the requested concepts map onto Lattice

Some concepts transfer directly, some transfer in a reduced form, and two do not apply to a local mesh.

| Concept | Meaning here | Verdict | Phase |
| --- | --- | --- | --- |
| Cryptographic identity addressing | `nodeId` stays the identity and never goes on the air. Addressing uses blinded mailbox tags and rolling rendezvous tokens | Adopt | 3, 4 |
| Delay-tolerant networking | Already built (custody, digest/pull). Re-key custody on cell ids; keep the convergence rule | Preserve | 4 |
| Store-and-forward | Same. Add purge commitments so delivery can clear custody without revealing parties | Preserve + extend | 4 |
| MAC randomization | OS-owned on both radios. Our job is to keep identity above the MAC unlinkable and make rotation useful | Adopt (above L0) | 1, 3 |
| Ephemeral local IPs / IP masking | The NDP is a link-local IPv6 link on an ephemeral data path. No routable address exists, so there is nothing to mask. Verify the OS behaviour in the Phase 0 baseline | Not applicable | 0 (verify) |
| Burst transmission | Bursty advert schedule; fixed-shape sessions | Adopt | 1, 5 |
| Crowd blending and matching footprints | One versioned `FootprintProfile`; all nodes look alike (G4) | Adopt | 5 |
| Traffic shaping | Session quantum, hold-and-shuffle, randomized timing | Adopt | 5 |
| Cover and artificial traffic | Link-level padding and decoy sessions first; store-level drop cells only if simulation shows net benefit | Adopt, staged | 5 |
| Decoy and changing relay nodes | Per-epoch role rotation across ordinary phones. Fixed decoy hardware is out of scope (Track R3) | Adopt (phone-only form) | 1, 5 |
| Mixnets (Loopix, Sphinx) | Keep what survives a mobile delay-tolerant mesh: fixed-size cells, batching with shuffle and delay, link-level cover, providers as guards. Defer source-routed paths, directory authorities and end-to-end Poisson loops | Adopt in part | 5, 6 |
| Layered routing | Onion-style source routing needs stable, known relays. Gated research track with measurable entry criteria | Research | R1 |
| Guard / entry-node exposure | Origination discipline and a small sticky guard set drawn from contacts | Adopt | 6 |
| Exit-node visibility | No exit role exists (no internet or carrier gateway). Rule: none may be added without its own threat model. The parked SMS transport is an exit | Rule | 6 |

### 5.3 Life of one message in the target design

1. **Compose.** The sender seals the content under the pairwise session and puts the sender identity and a
   deniable MAC inside the recipient-only layer (Phase 4, 7).
2. **Cellify.** The result is padded or fragmented into fixed-size cells. Each cell's header carries a
   blinded mailbox tag, a coarse expiry bucket, a purge commitment and a randomized hop budget.
   Nothing else is visible to a relay.
3. **Originate.** The cell is held in an outbox for a random delay, then handed only to a contact link or
   a guard (Phase 6). If none is available it waits, since the network is delay tolerant.
4. **Session.** At the next link session the cell travels inside a fixed-quantum, Noise-encrypted,
   fixed-record-size session, mixed in random order with carried cells and padding (Phase 2, 5).
5. **Relay.** Each node dedups by cell hash, holds the cell for a random delay, and re-offers it at later
   sessions until the expiry bucket or hop budget ends it (Phase 5).
6. **Arrive.** The recipient matches the tag against its precomputed window, decrypts, and verifies the MAC.
7. **Purge.** The recipient releases the purge preimage; relays holding a cell with the matching commitment
   drop it. Relays learn "this cell was delivered", nothing about who.
8. **Observe.** A passive observer sees constant-shape adverts with rotating tokens and constant-shape
   encrypted sessions. A relay sees random-looking tags and opaque cells.

### 5.4 What each adversary sees: today versus target

| Adversary | Today | Target |
| --- | --- | --- |
| A1 casual scanner | Stable `nodeId` in every advert; recognizes a person on sight | A random-looking token that changes each epoch; no identity |
| A2 multi-site observer | Follows one `nodeId` across places and days | Cannot link epochs; sees a "Lattice phone" marker only (F4) |
| A3 link sniffer | Reads `HELLO`, `senderId`, `recipientId`, group rosters, profiles | Ciphertext of constant-size records; probing yields nothing without a contact key |
| A4 malicious relays | Sees every sender, recipient, timestamp, hop count | Sees opaque cells with random tags; origin hidden among carried cells; guards bound exposure |
| A5 RF forensics | Re-identifies the radio | Same, but the fingerprint no longer reveals anything about Lattice; exposure time reduced |

## 6. Phases

Phase summary. "Additive" lands on `main` and ships normally. "Gated" lands on `main` behind a build flag
that stays off in release until Epoch Zero (section 7).

| Phase | Name | Class | Effort | Depends on | Closes |
| --- | --- | --- | --- | --- | --- |
| 0 | Instrument before changing anything | Additive | M | none | measurement for all |
| 1 | Quiet the emitter | Additive | M | 0 | F5, F11 (part) |
| 2 | Confidential, identity-hiding links | Gated (2A additive) | L | 0 | F6, F7, F13 |
| 3 | Rotating discovery | Gated | M-L | 2A | F1, F2, F3 |
| 4 | Blind the envelope, fix the cell | Gated | XL | 2, 3 | F8, F9, F10, F12, F15 |
| 5 | Shaping, mixing and the footprint | Additive in the new protocol | L | 4 | F9-F11, F14 (part) |
| 6 | Roles: guards, entry, exit rule | Additive | M-L | 4, 5 | entry exposure (G5) |
| 7 | Cryptographic hardening | Additive in the new protocol | L-XL | 4 | F14, G7 |
| 8 | Operator surface | Additive | M | 3-7 | usability |
| 9 | Evaluation and release gating | Process | M | all | verification |
| R1-R4 | Research and deferred tracks | Gated by criteria | n/a | see section 6.10 | n/a |

### 6.0 Phase 0 - Instrument before changing anything

**Objective.** Know exactly what an observer sees today and what each later phase costs. Without this,
no later phase can be called done.

**Deliverables.**

1. **ADR 016** in `.agents/memory/decisions.md`: the pivot, the threat model scope, the single coordinated
   break, and SMS parked (written alongside this document).
2. **`ObserverTap`** (debug source set only): logs every sighting the device's own scanner makes: raw BLE
   service data, address, RSSI and timestamp; raw Wi-Fi Aware discovery payloads. Exported through the
   existing debug bridge (`.agents/context/debug-bridge.md`). It is the in-repo stand-in for an attacker's
   scanner and is never compiled into release.
3. **`scripts/privacy/linkability.py`**: consumes `ObserverTap` CSVs and reports, per device, how many
   addresses were used, which byte positions stay constant across address changes, per-byte entropy,
   rotation intervals, and whether any field changes out of step with the address.
4. **Ratchet tests** (`PrivacyInvariantTest`): JVM tests that encode adverts across simulated epochs and
   assert leak counters are no worse than the recorded baseline (for F1: the `nodeId` appears in 100% of
   adverts). A phase lowers the baseline to zero in the same commit that fixes the leak. A regression
   fails CI.
5. **`MeshSim`**: a JVM simulation harness in the test source set that reuses the pure-Kotlin `MeshRouter`
   and the `FakeLoopTransport` pattern. It models N nodes with mobility, contact windows, store capacity
   and a set of passive observer sites, and emits the metrics in section 9 (origin inference, flood
   tracing, delivery ratio, latency, storage). It keeps `MeshRouter` Android-free as `rules/mesh.md`
   requires.
6. **Power baseline**: a fixed scenario (screen off, mesh on, 8 hours; plus an interactive hour) measured
   with `dumpsys batterystats` on the maintainer's phones. This sets the battery budget (K7).
7. **Size census**: a debug counter recording the distribution of `WireEnvelope` sizes by type over a week
   of real use. It decides the cell size (D3).
8. **OS behaviour notes**, recorded from the baseline: does restarting the advertising set change the
   radio address; how often does the address rotate; does the L2CAP PSM persist across rotations; do
   scans emit scan requests; what does the NDP interface address do. These settle assumptions the later
   phases rely on.

**Gate.** Baselines for K1, K2, K3 and K7 are recorded in the repo. The ratchet tests are green and
encode today's leaks. `MeshSim` reproduces known behaviour (delivery over the 8-hop flood) closely enough
to trust relative comparisons.

### 6.1 Phase 1 - Quiet the emitter

**Objective.** Cut how often and how far the phone transmits, without touching the wire. This does not fix
identity leakage; it reduces exposure time, RF-fingerprint samples and the number of places a person is
captured.

**Deliverables.**

1. **`AdvertSchedule`** (pure Kotlin, injectable clock and random source). Replaces the always-on
   one-second advert. Each epoch a node draws a role: **Beacon** (advertises in bursts) or **Seeker**
   (does not advertise; scans and connects out). Two nodes meet if at least one is a Beacon, so
   P(meet) = 1 - (1 - p)^2 for Beacon probability p (**H**: p = 0.5, giving 75% per epoch; tune against
   discovery latency). Burst shape (**H**): about 4 adverts 100-300 ms apart, then a randomized gap
   (**H**: 8-20 s Active, 20-90 s Idle). Seeker epochs still emit scan and connection traffic, so the role
   cuts advert count, not total emission; the baseline measures the difference.
2. **TX power policy.** Lowest tier that meets a measured range target when Idle; medium only when the user
   is interacting. The range target is set from field measurements (**H**: reliable discovery across a
   room, not across a street).
3. **Randomized timing.** Advert intervals and scan cadence are drawn from distributions instead of a
   fixed period, so there is no clock-like signature.
4. **Send-order hygiene.** The order cells are offered in a sync session is shuffled (today it follows
   store order, which leaks creation order). The relay jitter window becomes configurable and widens
   (**H**: 150 ms to an exponential with a 1-2 s mean).
5. **PSM rotation**, only if the baseline shows the L2CAP PSM persists across address rotations: reopen
   the server socket each epoch.
6. **Verification** with `ObserverTap` and `linkability.py` before and after.

**Gate.**

- Idle adverts per hour reduced by at least 60% (**H**) against the Phase 0 baseline.
- Discovery latency between two devices within budget (**H**: P95 at most 90 s Active, 10 min Idle).
- No battery regression; expected improvement.
- `MeshSim` delivery ratio within 2 percentage points of baseline.
- A three-device field test with one device always Seeker still converges.

**Risks.** Discovery latency and the Seeker/Seeker dead epoch; Android advertising-set quirks (the existing
stop-then-restart behaviour in `BleAdvertiser` must be respected); interaction with `BluetoothAudioMonitor`
and `ScanDemandPolicy`.

### 6.2 Phase 2 - Confidential, identity-hiding links

**Objective.** Make every link confidential and keep identity off it (F6, F7), and remove the structural
dependency on `nodeId` as the peer key (F13).

**2A. Identity-free peers (behaviour-preserving, lands on `main`).**

1. Introduce `LinkSession` (random 64-bit link id, lifetime = one connection) and `PeerRef`
   (`Anonymous(linkId)` or `Authenticated(nodeId, linkId)`).
2. Make `MeshTransport.neighbors` and related surfaces expose `PeerRef`, still always authenticated
   today.
3. Migrate the per-peer trackers one commit each: `BlePresenceTracker`, `ConnectBackoffPolicy`,
   `PromotionPolicy`, the Wi-Fi Aware rotation and backoff keys, `BulkWantTracker`, `DigestTracker`,
   `ForwardSync`. Each commit keeps the suite green; after any `MeshTransport` interface change run
   `:app:testDebugUnitTest` (rules/mesh.md).

**2B. Noise links (gated).**

1. **Handshakes.** Two modes over the transport-neutral `LinkSocket`:
   - **NN, anonymous relay link.** Ephemeral keys only; no identity on either side. Carries cells and
     digests only, never profiles. MITM-able in principle, which is acceptable because everything it
     carries is already end-to-end sealed.
   - **IK, contact link.** The initiator knows the responder's static key from its contact book, so the
     first message is encrypted to it. The initiator's static key is revealed only to the intended
     responder, and a prober without the responder's key cannot complete the handshake, which defeats
     active probing for identity.
2. **Suite (D2).** `Noise_NN_25519_ChaChaPoly_SHA256` and `Noise_IK_25519_ChaChaPoly_SHA256`. Library
   choice is an open decision (D8): it must satisfy F-Droid's reproducible build rules, no native code on
   the APK path, and the existing de-Tink wire layout.
3. **Equal-shape handshakes.** Payloads are padded so NN and IK messages have identical lengths; the
   handshake payload (protocol version, capabilities, store digest) travels inside the encryption.
4. **Record layer.** Every record on the link is a fixed size with encrypted type and length. Padding
   records are indistinguishable from data records. `LinkFraming` keeps its role; `LinkHandshake`'s
   plaintext `HELLO` is retired.
5. **Posture rules.** A node in the default Closed posture accepts IK only from known contacts and NN
   anonymous relay sessions under quota; it never reveals a static key to a non-contact.
6. **Abuse limits.** Handshake rate caps per transport and per epoch, a ceiling on concurrent
   unauthenticated sessions, and cheap early rejection (IK message 1 costs the attacker a DH too, but it
   costs the responder one, so the cap matters).
7. The app-wide Wi-Fi Aware PMK stays only because the OS requires one; documentation states it is not a
   security boundary.

**Gate.**

- Official Noise test vectors for both patterns pass in JVM tests.
- A loopback transcript test shows zero occurrences of the `nodeId` bytes in any captured transcript and
  near-8-bits-per-byte entropy (K2).
- Parser fuzzing; no inbound path throws.
- A BLE sniffer run (Phase 9 tooling) follows a connection and sees only ciphertext.
- Handshake CPU and connect-latency cost measured on device and inside budget (**H**: added P95 connect
  latency under 300 ms).

**Compatibility.** Removing `HELLO` is breaking. 2B is flag-gated; the flag flips at Epoch Zero.

### 6.3 Phase 3 - Rotating discovery

**Objective.** Make adverts and discovery frames unlinkable across epochs and carry no identity (F1, F2,
F3).

**Deliverables.**

1. **Epochs.** Epoch index `e = floor(unixTime / E)`, with `E = 15 min` (D1, aligned with typical radio
   address rotation). Each node jitters its rotation instant around the shared boundary (**H**: plus or
   minus 60 s) so devices do not all rotate together; receivers accept epochs `e-1`, `e`, `e+1`, which also
   absorbs clock skew.
2. **Rolling rendezvous token (RRT).**
   `RRT_e = Trunc128(HMAC-SHA256(K_rdv, "lattice/rrt/v1" || LE64(e)))`, where `K_rdv` is a per-node secret
   handed to each contact at pairing. To anyone without `K_rdv` the token is indistinguishable from random.
   Contacts precompute the expected tokens for `e-1..e+1` into a hash set once per epoch, so recognizing a
   sighting is one lookup.
3. **Advert layout.** Still 23 bytes, now constant in shape:

   ```text
   byte 0       capabilities (constant; real capabilities are negotiated inside the link)
   bytes 1..16  RRT
   bytes 17..20 salted cue = Trunc32(HMAC-SHA256(salt_e, digestVersion)), salt_e public per epoch
   bytes 21..22 L2CAP PSM, reopened each epoch
   ```

   The salted cue keeps the "do our stores differ?" optimisation but cannot be tracked across epochs.
   Residual risk: two devices with equal stores show equal cues in an epoch, which hints they recently
   synced. D5 compares keeping the cue against dropping it and paying the extra connects; the Phase 3
   experiment measures the power delta.
4. **Wi-Fi Aware.** The publish and cue payloads become the same binary `RRT || cue`. The service name
   remains a visible marker (F4).
5. **`ContactRecognizer`** (pure Kotlin): `match(token, now)` plus the per-epoch table. Sized for a few
   hundred contacts; a test benchmarks it at 500.
6. **Pairing.** `K_rdv` is exchanged during the existing QR and safety-number flow and inside the first IK
   session for contacts added later. Trade-off, stated plainly: a single token per epoch lets every
   contact (and anyone who steals one contact's `K_rdv`) track that node. Per-contact tokens do not fit in
   a 23-byte advert. Mitigation: rotate `K_rdv` on block or suspected compromise and re-share it to the
   remaining contacts (Phase 7 ties this to the ratchet).
7. **Posture data model.** `Closed` (default: only contacts can recognize the node; anonymous NN relaying
   still works) and `Open` (also accepts introductions and may reveal a profile on request inside an
   anonymous session). No UI yet; a debug toggle only.

**Gate.**

- K1: across at least three epochs on real radios, `linkability.py` finds no byte position that is stable
  or correlated across rotation; the JVM ratchet test drops the F1 and F3 counters to zero.
- Contact recognition is correct under plus or minus 90 s of clock skew and across a rotation boundary.
- `ContactRecognizer` handles 500 contacts at negligible per-sighting cost (**H**: under 50 microseconds).
- Discovery latency still inside the Phase 1 budget.
