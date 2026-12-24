# Lattice Anti-Tracking Program (codename VEIL)

| | |
| --- | --- |
| Status | Phase 0's instruments are built; its measurements need phones. Knit 2.15.0 closed parts of phases 2, 3 and 7 (section 3.1). |
| Written | 2026-12-14, amended 2026-12-24 |
| Code baseline | The Knit 2.15.0 merge, 2026-12-24. Section 3 was read again from it; the first audit was of `98b2dae`. |
| Owner | F |
| Supersedes | SMS transport work as the active priority (see section 1.2) |

This is the source of truth for making Lattice resistant to physical tracking and metadata
analysis. `AGENTS.md` routes here before any change to discovery adverts, the link handshake, the wire
envelopes, relay timing, or custody keying. Durable decisions made while executing this plan go to
`.agents/memory/decisions/`; the one-paragraph summary lives in `.agents/memory/roadmap.md`.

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

- Built: `SmsTransport`, `SmsBootstrap` (explicit-accept gate), `SmsRequestsViewModel`/`SmsRequestsScreen`, nav wiring
  and the migration. Off in every build unless it is given `-PsmsPlane=true` (ADR 2026-12.pg4d).
- Open: the pending-requests screen was observed empty on a real device after first contact. Debug
  logging for the whole receive chain landed in `98b2dae`; root cause is unconfirmed.
- Fixed 2026-12-24: it sent every frame it was handed, relayed ones included, to every contact with a number. Now only
  this phone's own direct messages, to the person addressed (`SmsRouting`).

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

## 3. Ground-truth audit (as of the Knit 2.15.0 merge, 2026-12-24)

Severity is against the in-scope adversaries. "Closed by" names the phase that finishes it. The first audit, of `98b2dae`,
is in this file's history. `PrivacyInvariantTest` holds the ones a JVM test can count, under the same numbers.

| ID | Finding | Now | Exposes | Adv. | Sev. | Closed by |
| --- | --- | --- | --- | --- | --- | --- |
| F1 | Every BLE advert carried the stable 16-byte `nodeId` in clear | **Mostly closed.** A tag that changes every 15 minutes, resolvable by direct contacts only (ADR 2026-11.xp6d). A phone without extended advertising still airs its id | Identity, presence | A1 A2 | Medium | Epoch Zero |
| F2 | The Wi-Fi Aware publish and cue are the text `nodeId`, version, digest | **Open.** Knit parked it: an old build refuses to answer a tag (`docs/NEXT_WIRE_BREAK.md` item 13) | Identity, presence | A1 A2 | Critical | 3 |
| F3 | The digest cue changes out of step with address rotation, so it links rotations | **Closed on Bluetooth** (zero while blinded). Open on Wi-Fi Aware, beside the id | Linkage across epochs | A1 A2 | Low until F2 closes | 3 |
| F4 | Fixed service UUID and NAN service name act as a "Lattice user" flag | Open. They say "Knit or Lattice", which is the larger crowd | Participation | A1 A2 | Medium (partly inherent) | accept; 5 reduces exposure |
| F5 | Always-on adverts about once a second | **Worse.** Power went from medium to high, and a second set repeats the advert on the long-range Coded PHY (`BleAdvertiser`, `codedParams`) | Exposure time and range; RF fingerprint samples | A1 A2 A5 | High | 1 |
| F6 | Links were not confidential | **Closed between current builds.** AES-256-GCM under an ephemeral key exchange, on both radios (`LinkSeal`, ADR 2026-11.8mhs). A link to an older build is still plain | Every link byte | A3 | Low | Epoch Zero |
| F7 | `HELLO` sent the `nodeId` in plaintext and unauthenticated | **Closed to a listener**, inside the seal, and the id is proven (ADR 2026-11.264w). Open to a prober: anyone who connects is told the id | Identity | A3 | High | 2 |
| F8 | Routing metadata in clear to every relay: `type`, `id`, `senderId`, `sentAt`, `recipientId`, group roster; an Ed25519 signature anyone can check | **Open.** The seal hides it from a listener, not from a participant. Receipts and reactions are now sealed inside direct messages | Social graph, timing, authorship | A4 | Critical | 4 |
| F9 | `hops == 0` marks the originator at the first hop | Open | Entry point | A4 | High | 4, 5 |
| F10 | The frame `id` is identical at every hop and every site | Open, to participants | Flood tracing, multi-site correlation | A4 | High | 4, 5 |
| F11 | Relay timing is a 150 ms jitter window and nothing else | Open | Timing correlation | A2 A4 | Medium | 1, 5 |
| F12 | `PROFILE` frames (name, status, avatar hash bound to `nodeId`) flood and are custodied in clear | Open | Identity binding for anyone relaying | A4, and A1 through F16 | High | 4 |
| F13 | Per-peer state is keyed by `nodeId` throughout | Started: `AdvertAliases` keeps sightings by the form heard until it resolves | Structural: blocks identity-free peering | n/a | Structural | 2 |
| F14 | Static keys with no forward secrecy; receipts, reactions and typing cues in clear | **Closed** for direct messages and groups (ratchets, sender keys). A typing cue still names its sender | Retroactive decryption, behaviour metadata | A4 | Low | 5 |
| F15 | Blob requests relay hop by hop by content hash | Open | What a user fetches | A4 | Medium | 4 |
| F16 | **New.** Small flooded frames are also broadcast beside the links, to anyone in range: on Bluetooth side-channel pages (`BleSideChannel`) and Wi-Fi Aware messages. Room posts, profiles, group updates and typing cues decode to their author's `nodeId` with no key and no connection | Open | Identity and name, next to the blinded advert | A1 A2 | Critical | 4, or sooner (section 3.2) |

**What is already good and must be preserved:** flooding with no routing table (a routing table would be
a tracking oracle); end-to-end encrypted content; identity independent of any radio address
(`BlePresenceTracker`); signature and verbatim-forwarding discipline (`signed`/`sig` pass through relays
byte for byte); the convergent custody rule; injectable jitter and fakes that make `MeshRouter` testable
off-device.

### 3.1 What Knit 2.15.0 changed for this plan

Knit reached several of these findings on its own and fixed what an additive change could reach. Lattice took all of it
(ADR 2026-12.cuka), so:

- **Phase 2B is half done.** Links are confidential and forward secret with a construction of Knit's own rather than Noise.
  What is left is hiding the id from whoever connects: an anonymous link, and a contact link that a stranger cannot
  complete. D2 and D8 become "extend `LinkHandshake`, or replace it", not "add a library".
- **Phase 3 is done for Bluetooth and untouched for Wi-Fi Aware.** `BlindTag` is this document's rendezvous token under
  another name: a per-node key given to contacts, a MAC over a 15-minute slot. D1 is settled at 15 minutes and D5 at "drop
  the cue". The per-node key keeps risk R8 as written.
- **Phase 7 is done** but for deniability: every flooded frame still carries an Ed25519 signature.
- **Phase 0's `MeshSim` exists.** Knit has a simulator that walks whole nodes about (`app/src/test/.../mesh/sim`,
  `.agents/context/testing.md`), with contact statistics checked against published Bluetooth traces. This program adds the
  observers to it.
- **Phase 1 is more urgent than it was**, because of F5, and harder: the transport now has rotation, a Coded set, side pages
  and a dial order that all assume an advert is always up.

### 3.2 F16, and why it comes before Phase 1

A blinded advert protects a phone that is only standing there. As soon as its owner posts in the room, renames
themselves or updates a group, the same phone broadcasts a page with their `nodeId` in it, and for a profile their name,
to any scanner in reach. Relays re-air what they first hear, so a page does not prove its author is near, but its header
carries the hop count, and zero hops means the phone airing it wrote it. Whoever hears that beside an advert whose tag
just changed can put the name back on the tag. How often that happens in a day is what the first measurement is for.

It needs no wire break to stop: the pages and Aware messages only save time, and every frame they carry also goes over the
links. The choice is between dropping the author-bearing types from the broadcast lane (a room post then waits for a link,
seconds instead of a fraction of one, and phones that hear each other but never link lose it), and sealing a page under a
key that changes with the slot and only contacts hold (strangers in a room then stop hearing each other's posts by page).
D11 asks for the decision, since it trades something users can feel.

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

1. **The decision record**: ADR 2026-12.nn9x. Done.
2. **`ObserverTap`** (debug source set only). Built. One phone becomes the attacker's scanner: its own Bluetooth scans and
   Wi-Fi Aware subscribe, apart from the mesh's, log every discovery payload raw, with the node id a stranger can read in it.
   Driven by `…debug.OBSERVE` (`.agents/context/debug-bridge.md`). It was planned as a hook in the app's own scanner; a
   listener apart leaves the shipped code alone and hears what the mesh's filters drop.
3. **`scripts/privacy/linkability.py`**. Built. Reads those logs: names in clear, the bytes that tell phones apart, phones
   followed across address changes by bytes or by the clock, and fields out of step with the address.
4. **Ratchet tests** (`PrivacyInvariantTest`). Built. The leaks a JVM test can count, each against a recorded number; it fails
   when one grows and when one shrinks unrecorded.
5. **`MeshSim`**. Knit's, plus `OriginSpies`: how often colluding participants name a frame's author once the frame no
   longer does. Passive observer sites, which K6 needs, are not built.
6. **Power baseline**: a fixed scenario (screen off, mesh on, 8 hours; plus an interactive hour) measured
   with `dumpsys batterystats` on the maintainer's phones. This sets the battery budget (K7).
7. **Size census**. Built as a reading of custody rather than a counter: `…debug.OBSERVE --es op sizes` answers the sizes
   by type and what padding them to 512, 1024 or 2048 bytes would air. Read it now and then over a week of real use. It
   decides the cell size (D3).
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

### 6.4 Phase 4 - Blind the envelope and fix the cell

**Objective.** Remove sender, recipient, type, timestamp and hop information from everything a relay can
read, and make every unit on the wire the same size (F8, F9, F10, F12, F15). This is the largest phase.

**Deliverables.**

1. **Cell format.** A fixed size `C` (D3; start from **H**: 1024 bytes, then fit to the size census).

   ```text
   Link-visible header (readable by the relaying node only, inside the Noise record)
     mailboxTag    16 B   random-looking; per message and fragment (item 4)
     expiryHour     3 B   absolute coarse expiry, hours since a fixed epoch (item 6)
     hopBudget      1 B   randomized initial value; decremented per relay (Phase 5)
     purgeCommit   16 B   H(preimage) for this cell (item 5)
     purgeReveal   16 B   a preimage for some earlier cell, or random filler (item 5)
   Recipient-only body (AEAD ciphertext)
     sealed sender id, counter, type, sentAt, payload fragment, MAC
   ```

   The dedup key is `cellId = H(mailboxTag || expiryHour || purgeCommit || body)`, which excludes the
   mutable `hopBudget` and `purgeReveal`. The old `id`, `senderId`, `recipientId`, `sentAt`, `ttl`, `hops`
   and `group` fields no longer exist on the wire.
2. **Fragmentation and the bulk lane.** A message larger than one cell is split into fragments, each its
   own cell with its own tag. Image blobs are the hard case (D6): either blob chunks ride custody as cell
   trains (strongest blinding, heaviest), or blobs move only over contact-link sessions addressed by a
   random blob capability instead of the content hash, padded to cell multiples and rate-limited
   (lighter, weaker, and the link peer sees the volume). Anonymous links never carry bulk.
3. **Sealed sender and deniable authentication.** The sender identity and a MAC keyed from the pairwise
   secret move inside the recipient-only body. Per-message Ed25519 signatures are removed; `PROFILE`
   keeps its self-certifying signature. Relays can no longer verify authorship, and nothing proves
   authorship to a third party.
4. **Mailbox tags.**
   - *Pairwise:* `tag = Trunc128(HMAC(K_tag(a->b), LE64(counter) || LE16(fragment)))`, with `K_tag`
     derived by HKDF from the pair's shared secret and a direction label. The recipient keeps a sliding
     window (**H**: 128 ahead) of expected tags per contact in a hash map; a match advances the window.
     Loss beyond the window triggers an in-band resynchronisation.
   - *Introduction:* a first message to someone with no shared secret uses a tag derived from the
     recipient's public key and the day. This links introductions to one recipient within a day. That
     leak is accepted; trial decryption stays off by default.
   - *Groups (D4):* fan out one cell per member (best blinding, linear cost) for small groups; a shared
     group tag derived from the group key and a counter for large ones (relays can group a group's traffic
     but not learn its members). Recommendation: fan-out up to 8 members.
5. **Purge commitments.** The sender derives a preimage `p` from the pair secret and counter and puts
   `H(p)` in `purgeCommit`. After delivery the recipient puts `p` in the `purgeReveal` field of any
   ordinary cell it sends next, typically the delivery receipt. A relay that holds a cell whose commitment
   matches `H(revealed value)` drops it. There is no special purge cell type, so purging adds no
   distinguishable traffic, and relays learn only that a cell was delivered.
6. **Expiry and the convergence rule.** The old rule evicts by frame-global `(sentAt, id)`. With no
   `sentAt` it becomes `(expiryHour, cellId)`, which is also identical on every node. Expiry classes are
   fixed global constants (**H**: 1 h, 6 h, 24 h, 72 h), and receivers reject cells whose expiry is outside
   the allowed window. Treat these constants as wire-critical, exactly as `rules/mesh.md` treats the TTL
   constants today. An ADR must record the change and the parity test (`liveFingerprint`) must pass.
7. **Abuse resistance.** Relays can no longer filter by sender, so the controls are structural:
   per-link and per-session cell quotas; per-epoch intake caps on anonymous links; priority and reserved
   capacity for cells that arrive over contact links; sender-chosen expiry bounded to the allowed window;
   an optional adaptive hashcash-style stamp in the header, off until simulation shows it is needed.
   This is an unsolved problem in anonymous flooding, so the flooding-adversary scenario in `MeshSim`
   decides whether these controls are enough before Epoch Zero ships.
8. **Profiles off the flood.** `PROFILE` travels only over contact links or as a sealed cell to a
   recipient's mailbox. A public profile exists only in Open posture and is returned on request inside an
   anonymous session. This closes F12.
9. **Custody re-keying and migration.** `ForwardStore` is keyed by `cellId`; the content digest folds over
   live `cellId`s. The database version bumps. At upgrade, other people's custody is dropped, pending
   outgoing messages are re-sealed into new cells from the stored plaintext, and a scan-only
   **legacy-listen** mode (no advertising, no connecting) shows a prompt when nearby devices still run the
   old version.

**Gate.**

- K3: every record on a link has the same size.
- A transcript scan finds no `senderId`, `recipientId`, `type` or timestamp in any link-visible field.
- Custody convergence parity holds across a multi-node simulation and on three devices.
- K5: in `MeshSim`, a single honest-but-curious relay's best guess at a cell's origin is within 5 points
  of chance.
- Storage overhead from padding is measured and inside the budget.
- Delivery ratio within 2 points of the baseline; flooding-adversary scenario survives.
- Parser fuzzing; no inbound handler throws.

### 6.5 Phase 5 - Shaping, mixing and the footprint

**Objective.** Make every node's observable behaviour identical in shape and decouple when a cell is
created from when and where it appears (G4, G5). Runs inside the new protocol, negotiated in the Noise
handshake payload so it needs no further on-air break.

**Deliverables.**

1. **`FootprintProfile` v1.** One immutable, versioned object that defines: cell size, record size,
   handshake lengths, session quantum, session duration distribution, inter-session jitter distribution,
   advert schedule distribution, relay hold distribution. It is not user-configurable. Any change ships as
   a new profile version negotiated inside the encrypted handshake. A node whose footprint deviates is
   fingerprintable, so the profile is the single source of truth and a parity test enforces it.
2. **Session shaping.** Every session carries exactly `Q` cells in each direction (**H**: 32 at 1 KB) and
   lasts a drawn duration (**H**: 4-8 s), padded to completion, whatever the store holds. Anything beyond
   `Q` waits for the next session, which a delay-tolerant network can afford. Anti-entropy digest messages
   are quantised to fixed sizes so their length does not reveal the store.
3. **Hold, shuffle and delay (the mix).** A relay holds a first-seen cell for a random delay (**H**:
   shifted exponential, mean 30 s, since contact schedules dominate anyway), and the offered set is
   shuffled at every session. Originated cells wait in the outbox for an extra bounded random delay
   (**H**: exponential, mean 20 s, cap 120 s), and the UI shows "sending". A "send immediately" option is
   deliberately absent because it would be a fingerprint.
4. **Hop budget blinding.** The initial `hopBudget` is drawn from a distribution (**H**: 6-10), and near
   the end of the budget a relay forwards with probability 1/2. `MeshSim` quantifies the effect on radius
   and delivery.
5. **Link-level cover.** Padding records fill every session to `Q`. Decoy sessions (anonymous sessions
   carrying only padding) are initiated on a budget (**H**: at most 4 per hour Active, 1 per hour Idle)
   to create ghost edges in an observer's contact graph. This defends A1-A3 cheaply because nothing is
   stored.
6. **Store-level cover (staged, off by default).** Drop cells that are ordinary cells with a tag nobody
   matches. They defend against A4 but occupy custody until expiry, and they must use the same expiry
   distribution as real cells or they stand out. The decision (D10) is made on simulation results: ship
   only if the origin-inference improvement justifies the storage cost.
7. **Degrade by silence.** `PowerMonitor` selects a participation level: Full, Reduced (lower Beacon
   probability, fewer sessions) or Silent. No level changes the shape of what is sent.
8. **Timing hygiene.** Receipts, reactions and group updates are coalesced and sent with the next
   originated cells instead of immediately. The typing cue is removed from the mesh by default (single
   hop and now encrypted, but a live-conversation timing signal).

**Gate.**

- A footprint-parity property test: for the node states idle, busy, low battery and fresh install, the
  distributions of every observable feature are statistically indistinguishable (**H**: a trained
  classifier does no better than 55%).
- K4: a classifier cannot tell an empty-store session from a busy one.
- K6: multi-site flood tracing in `MeshSim` is measurably worse for the adversary than with Phase 4 alone.
- K7 and K8 inside budget.

### 6.6 Phase 6 - Roles: guards, entry discipline, exit rule

**Objective.** Bound who ever sees a node originate a message (G5) and fix the rules for any future
boundary with the outside world.

**Deliverables.**

1. **Entry discipline (`OriginationPolicy`).** Originated cells are handed only to contact links or to
   guards. If neither is present the cell waits in the outbox until a deadline (**H**: 6 hours), then falls
   back to anonymous links with extra delay and link cover. Latency is the cost; the mesh already
   tolerates it.
2. **Guard set.** Each node keeps a small sticky set of guards (**H**: 2-3) chosen from authenticated
   contacts by stability (frequent presence) and rotated slowly (**H**: weeks). A guard is a contact, so a
   Sybil cannot become one without social compromise. A guard sees that a contact originates traffic, but
   with constant-shape sessions and padding it learns neither when nor how much.
3. **Providers (design note, then build if the simulation supports it).** The Loopix "provider" maps to a
   guard acting as preferred custodian for a node's inbound cells. It adds no new secret: the guard
   cannot read tags it does not hold the key for.
4. **Exit rule.** No role may hold plaintext destination knowledge. A gateway to the internet or a carrier
   would see exactly that, so none is added without its own threat model and an ADR. The parked SMS
   transport is such an exit and must be labelled non-anonymous if it returns.
5. **Epoch role rotation** (from Phase 1) is wired to relay duty: relaying capacity rotates across
   ordinary phones, which is the phone-only form of "relay nodes that keep changing".

**Gate.** In `MeshSim` with a colluding fraction of nodes (**H**: 10%, 20%), origin identification success
with guards is below the no-guard baseline by a margin set after Phase 5; guard failure falls back within
the deadline; no new on-air identifier is introduced.

**Honest limit.** Guards help against malicious participants, not against a passive scanner who hears the
radio anyway. They also assume contacts are stationary enough to be present, which holds for a household
or office and fails for strangers on a street.

### 6.7 Phase 7 - Cryptographic hardening

**Objective.** Forward secrecy, post-compromise security and deniability (G7, F14).

**Deliverables.**

1. **Pairwise sessions.** Asynchronous key agreement with prekeys exchanged at pairing and refreshed
   through sealed cells, followed by a Double Ratchet. Mailbox tags derive from the chain keys. Epoch Zero
   ships static-secret tags and MACs (no forward secrecy); the ratchet arrives as a protocol minor
   negotiated inside the handshake. Tag derivation is invisible on the air, so this needs no new break.
2. **Groups.** Sender keys with rotation on membership change, designed for delay tolerance (a design
   note precedes code).
3. **Encrypt the leftovers.** Receipts, reactions and group updates move inside the ratchet.
4. **Rendezvous key rotation.** `K_rdv` rotates with the ratchet, on block and on suspected compromise.
5. **Device loss and recovery story**, written down and tested.

**Gate.** Conformance to the published specifications' test vectors where they exist; an external review of
the construction before release (P9); the old static-key path is removed or clearly capability-gated.

### 6.8 Phase 8 - Operator surface

UI comes last. Nothing here begins before the mechanism it exposes has passed its gate.

1. Posture control (Closed/Open) with plain-language consequences.
2. A Quiet/Silent control and a visible participation indicator.
3. "Sending" semantics for delayed origination; no fake instant delivery claims.
4. Per-contact rendezvous reset and panic wipe.
5. A diagnostics panel showing exposure counters (adverts per hour, sessions per hour) so the user can
   see what the device is doing.
6. A user-facing "what Lattice can and cannot hide" page derived from section 2.

### 6.9 Phase 9 - Evaluation and release gating

1. **Adversary lab.** Reproduce A1-A3 on real hardware: a BLE sniffer that follows connections (an
   nRF52840 dongle with the vendor sniffer, or equivalent) and a monitor-mode Wi-Fi capture. Success
   means ciphertext only and no stable identifier.
2. **CI regressions.** Ratchet tests (K1-K3) run on every push; `MeshSim` scenarios run nightly.
3. **External review** of the handshake, tag and ratchet constructions before Epoch Zero ships.
4. **Soak.** A 72-hour multi-device run with the battery, convergence and delivery KPIs recorded.
5. **Epoch Zero release checklist** (section 7).

### 6.10 Research and deferred tracks

| Track | Subject | Entry criteria | Stop condition |
| --- | --- | --- | --- |
| R1 | Layered routing over stable relays | Phase 5 complete; simulation shows flooding with mixing still leaks origin beyond chance plus 15 points at 10% colluding nodes; field data shows a stable always-on relay population | Delivery P95 above 24 hours at typical density |
| R2 | Wi-Fi Aware emission audit | Baseline shows standing Wi-Fi Aware presence frames outside discovery windows | None found, or no control available |
| R3 | Companion radio hardware | A credible A5 threat for the target users; a chipset exposing synthesizer control (the published obfuscation work used the TI CC2640); a way to build and ship it. Out of scope as of 2026-12-14 | Not pursued without all three |
| R4 | SMS re-entry | Section 1.2 conditions | Any condition unmet |

**R1 sketch, so the work is not lost.** A Sphinx-style fixed-size packet with a three-hop path chosen from
signed relay descriptors exchanged along the contact graph, per-hop random delays, custody between hops
(delay tolerant), guards as the first hop, and loop cover. It only makes sense with a stable relay
population. On a purely mobile mesh the paths would not exist when needed.

## 7. Epoch Zero: the single coordinated break

Phases 2B, 3 and 4 change bytes on the air (discovery markers, handshake, cell format). Shipping them one
at a time would partition the user base three times and leak identity throughout the transition. They ship
once, together, as **Epoch Zero**, following the coordinated-break procedure in `docs/WIRE_COMPAT.md`.

**What breaks, all in one release.**

- Wi-Fi Aware `SERVICE_NAME` and BLE `SERVICE_UUID` bump in lockstep.
- The database version bumps (new custody keying, tag windows, contact `K_rdv`).
- `HELLO` is replaced by the Noise handshakes; the wire envelopes are replaced by cells.

**Mechanics.**

1. Phases 2B, 3 and 4 land on `main` behind build flags that default off in release (`VEIL_LINK`,
   `VEIL_DISCOVERY`, `VEIL_CELLS`), so every commit stays small and `main` stays shippable. Debug builds
   run them on for field tests. The flags are removed in the release commit.
2. The release commit flips the flags, bumps both discovery markers and the database version, and enables
   legacy-listen.
3. Everything additive (Phases 0, 1, 2A) ships earlier on the normal cadence and needs no break.
4. Phases 5-7 ship after Epoch Zero as protocol minors, negotiated inside the encrypted handshake.

**Why not dual-stack.** Advertising the old identity-bearing format alongside the new one defeats the
purpose for exactly the users who most need protection. Old versions simply stop seeing new ones; the
scan-only legacy-listen prompt tells new-version users that old-version neighbours exist.

**Rollback.** A break cannot be undone without another break, so there is no rollback; there is a
hotfix path within the new protocol (additive changes and flag-controlled parameters). That is why Phase 9
(review, soak, adversary lab) gates the release.

**Release checklist.**

1. All Phase 2B, 3 and 4 gates pass and are recorded.
2. K1-K3 and K9 are green in CI; K10 verified on devices.
3. Battery and storage inside budget (K7).
4. External review of the handshake, tag and purge constructions completed (P9).
5. Flooding-adversary scenario survives in `MeshSim`.
6. 72-hour soak on at least three devices converges and stays inside budget.
7. F-Droid reproducible build verified with the chosen Noise library (D8); upgrade notes written.
8. ADRs written for every constant marked wire-critical in section 6.4.

## 8. Sequencing, ROI and the cut line

### 8.1 Dependencies and critical path

```text
Phase 0 --+--> Phase 1 (additive, ships early)
          |
          +--> 2A --> 2B --+--> Phase 3 --> Phase 4 --> [Phase 9 gate] --> EPOCH ZERO
                           |                   |
                           +-------------------+--> Phase 5 --> Phase 6      (after Epoch Zero)
                                               +--> Phase 7                  (after Epoch Zero)
Phase 8 follows each mechanism it exposes.   R1-R4 are gated by criteria and sit off the critical path.
```

Critical path: 0, 2A, 2B, 3, 4, 9. Phases 1 and 2A are independent of each other and can alternate.

### 8.2 Effort and value

| Phase | Effort (sessions) | Closes | Value for effort |
| --- | --- | --- | --- |
| 0 | 3-6 | measurement | Very high. Everything else depends on it |
| 1 | 3-6 | exposure (F5) | Very high. Ships on `main`, no break, helps against A1, A2 and A5 immediately |
| 2A | 4-8 | F13 (structural) | High. Behaviour-preserving, unblocks everything |
| 2B | 7-15 | F6, F7 | Very high. Closes two Critical findings |
| 3 | 5-10 | F1, F2, F3 | Very high. Closes the two worst findings |
| 4 | 15-25 | F8-F10, F12, F15 | Very high but the largest cost |
| 5 | 7-15 | G4, G5 (part) | Medium-high. Depends on crowd size |
| 6 | 5-10 | G5 | Medium. Helps against A4 only |
| 7 | 7-25 | G7 | High value, long tail |
| 8 | 3-6 | usability | Needed, not protective by itself |
| 9 | 3-6 | assurance | Mandatory for release |

Total range: roughly 60-125 focused sessions. This is a multi-month program, so the ordering below is
what keeps it worth doing at every stopping point.

### 8.3 The value ladder (what you have if you stop here)

1. **After Phase 0 and 1.** Real measurements, and the phone is much quieter. A visible, no-break win.
2. **After Epoch Zero with Phases 2-4.** Identity is off the air and off the links, and relays see only
   opaque cells. The three critical classes of leak are closed.
3. **After Phases 5-6.** Shape and origin become hard to infer even for colluding participants.
4. **After Phase 7.** Forward secrecy and deniability.

### 8.4 Minimum viable Epoch Zero (cut line)

Included: Phases 0, 1, 2 (A and B), 3 and 4 with these reductions: pairwise tags and fan-out groups only
(no shared group tags), image blobs over contact links only (D6 lighter option), abuse controls limited to
quotas and priority, minimum Phase 9. Deferred past the cut line: Phases 5-8 beyond the basic degrade rule,
store-level cover, and the ratchet. Because Phase 5 and 7 are negotiated inside the handshake, deferring
them costs no second break.

## 9. Key performance indicators

Each KPI has a method and a gate. Baselines come from Phase 0.

| ID | Metric | Method | Target | Phase |
| --- | --- | --- | --- | --- |
| K1 | Advert linkability across epochs | `linkability.py` on `ObserverTap` data; JVM ratchet test | No stable or correlated byte across rotation; 0 occurrences of `nodeId` | 3 |
| K2 | Identity on links | Loopback transcript scan; sniffer run | 0 identifying bytes; entropy near 8 bits per byte | 2 |
| K3 | Record and cell size uniformity | Transcript histogram | One size only | 4 |
| K4 | Session shape leakage | Classifier on empty versus busy sessions | At most 55% accuracy (**H**) | 5 |
| K5 | Origin inference by one honest-but-curious relay | `MeshSim` | Within 5 points of chance. Today: 100% (`senderId` in clear) | 4 |
| K6 | Multi-site flood tracing | `MeshSim` with observer sites | Worse for the adversary than the Phase 4 result | 5 |
| K7 | Battery cost | `batterystats`, fixed scenario | Within the budget set in Phase 0 (**H**: at most 25% over baseline when Active) | 1, 2, 5 |
| K8 | Delivery ratio and latency | `MeshSim`; field test | Ratio within 2 points of baseline; latency budget set in Phase 0 | all |
| K9 | Custody convergence | `liveFingerprint` parity | Identical across nodes | 4 |
| K10 | Version partition | Two devices, old and new | No connection; legacy-listen prompt appears | Epoch Zero |
| K11 | Emission exposure | `ObserverTap`: adverts and sessions per hour | Idle adverts down at least 60% (**H**) | 1 |

### 9.1 K5's first reading, and what it does to the Phase 4 gate

Simulated on 2026-12-24: 30 walkers in threes, five minutes, Bluetooth links at measured speeds, everyone messaging
(`OriginSpiesTest`, seed 1, averaged over 50 random draws of who colludes). Each figure is the share of the frames the
colluders saw whose author they named. Sealed receipts count as frames, since a carrier cannot tell them apart.

| Colluding | Today | Sender hidden, hop count left | Both hidden, "whoever handed it over first" | Blind guess |
| --- | --- | --- | --- | --- |
| 1 of 30 | 100 % | 17 % | 16 % | 3 % |
| 3 of 30 | 100 % | 35 % | 31 % | 4 % |
| 6 of 30 | 100 % | 55 % | 49 % | 4 % |

So blinding the envelope is most of the work and not all of it: one curious phone still does 12 points better than
guessing, and the Phase 4 gate asks for 5. The rest is timing, which only Phase 5's holding and shuffling touches.
**Either K5's gate moves to Phase 5, or Phase 4 brings a minimal hold with it.** One seed and one crowd shape: run others
before settling it.

```sh
./gradlew :app:testDebugUnitTest --tests '*OriginSpiesTest.aCrowds*' -Pknit.meshSim=1 -Pknit.meshSimWalkers=30 \
  -Pknit.meshSimMinutes=5 -Pknit.meshSimHeap=3g $(cat scripts/upstream/test-flags.txt)
```

## 10. Risk register

| ID | Risk | Likelihood | Impact | Mitigation |
| --- | --- | --- | --- | --- |
| R1 | Battery drain from sessions, padding and cover | High | High | Budgeted per phase; K7 gate; degrade by participation level, never by shape |
| R2 | Small user base makes blending and cover weak | High | High | State it (N5). Prefer measures that do not need a crowd (rotation, link confidentiality, blind envelope) first |
| R3 | Android limits: radio address rotation not controllable, advertising-set quirks, scan restrictions | Medium | Medium | Phase 0 notes settle assumptions; design above L0 only |
| R4 | Noise library fails F-Droid reproducibility or adds size | Medium | Medium | D8 decided before Phase 2B; test vectors; no native code on the APK path |
| R5 | Spam and flooding once relays cannot filter by sender | High | High | Phase 4.7 controls; flooding-adversary scenario is a release gate |
| R6 | Cover traffic becomes a fingerprint (distinguishable from real) | Medium | High | Same expiry and shape distributions; parity test; store-level cover stays off until proven |
| R7 | Crypto implementation mistakes | Medium | Critical | Standard constructions only; vectors; external review (P9); no custom primitives |
| R8 | A single contact `K_rdv` enables tracking by a compromised contact | Medium | Medium | Documented trade-off; rotation on block and suspected compromise |
| R9 | Group messaging cost explodes under fan-out | Medium | Medium | Fan-out only up to 8 members; shared tag beyond (D4) |
| R10 | Discovery latency too slow with roles and bursts | Medium | Medium | Role probability tuned against measured latency; Active mode is faster |
| R11 | Delayed origination confuses users ("sending..." for minutes) | Medium | Medium | Honest UI in Phase 8; the mesh already has a delivered state |
| R12 | Scope and maintainer bandwidth | High | High | Value ladder and cut line (8.3, 8.4); additive phases ship alone; the break is batched |
| R13 | Custody convergence regresses with new keys | Medium | High | `liveFingerprint` parity is a gate; ADR for the wire-critical constants |
| R14 | Phase 0 shows an assumption here is wrong | Medium | Medium | Phase 0 is first by design; amend this document in the same commit as the finding |

## 11. Open decisions

Each needs an ADR when settled. "Decide by" is the first phase that cannot start without it.

| ID | Question | Options | Recommendation | Decide by |
| --- | --- | --- | --- | --- |
| D1 | Epoch length | 5, 15, 30 minutes | 15 minutes, matching typical address rotation; revisit after Phase 0 notes | 3 |
| D2 | Noise suite | ChaChaPoly or AESGCM; patterns NN+IK | `25519_ChaChaPoly_SHA256`; check platform support in Phase 0 | 2B |
| D3 | Cell size | 512, 1024, 2048 bytes | 1024, fitted to the size census; minimise padding overhead | 4 |
| D4 | Group addressing | Fan-out, shared tag, sender keys | Fan-out up to 8, shared tag beyond | 4 |
| D5 | Digest cue | Salted cue, or drop and connect more | Salted cue; measure the power delta of dropping it | 3 |
| D6 | Image blob lane | Cells in custody, or contact-link transfer | Contact-link transfer for Epoch Zero; revisit | 4 |
| D7 | Default posture | Closed or Open | Closed | 3 |
| D8 | Noise library | In-house composition on JCA primitives, or a vetted library | Decide after a dependency and reproducibility audit | 2B |
| D9 | Guard count and rotation | 1-3 guards; weeks versus months | 2-3, weeks | 6 |
| D10 | Store-level cover | Off, or on at a budget | Off until `MeshSim` shows net benefit | 5 |
| D11 | Broadcast lane (F16) | Keep it; drop author-bearing types; seal pages to contacts | Drop profiles and group updates from it now, which cost nobody a visible second; decide room posts and typing on measured delay | 1 |
| D12 | Whose break (section 7) | Knit's next one, or one of Lattice's own | Bring items 13 and F8-F10 to Knit's first: a joint break keeps the larger crowd (R2) | 3 |

## 12. First commits

Phase 0 and Phase 1, written as small commits in the repository's existing conventional style. Each step
keeps the suite green; after any `MeshTransport` interface change run `:app:testDebugUnitTest`.

Phase 0, done 2026-12-24 but for what needs phones:

1. The decision record, `ObserverTap` and its bridge action, `linkability.py`, `PrivacyInvariantTest` (F1-F3, F8-F10, F12,
   F16), the size census, and origin inference in the simulator.
2. **Needs phones:** `docs(privacy): record Phase 0 baselines and OS behaviour notes`. The runs are in section 12.1.

Then:

3. `fix(mesh): keep profiles and group updates off the broadcast lane` (F16, D11), with the ratchet lowered.
4. `test(sim): what Beacon and Seeker roles cost in deliveries`. `AdvertSchedule` is written and tested, and wired to nothing;
   the simulator says whether half the crowd may be silent before a radio does.
5. `feat(ble): drive the advertiser from AdvertSchedule`, with a Seeker dialing every Beacon it hears.
6. `feat(ble): TX power policy by activity`, and the Coded set only while someone is worth reaching at range.
7. `feat(mesh): randomized send order and widened relay jitter`
8. `feat(wifiaware): align cue-plane activity with the role schedule`
9. `docs(privacy): record Phase 1 results against K7, K8, K11`

### 12.1 The measurements Phase 0 still needs

Two phones on a debug build, better three. One observes with its mesh paused; the others run the mesh, screen off.

1. **Linkability (K1, K11).** `…debug.OBSERVE --es op start` on the observer, an hour with nobody typing, then
   `linkability.py run.csv --phones <n>`. Again with the phones posting in the room, which shows F16.
2. **OS notes.** From the same log: how long an address lives, whether the port changes with it, whether the two radios' and
   the pages' addresses change together.
3. **Battery (K7).** The fixed scenario: eight hours screen off with the mesh on, and one hour in use, `dumpsys batterystats`
   before and after.
4. **Sizes (D3).** `…debug.OBSERVE --es op sizes` on a phone that is really used, a few times over a week.

## 13. References

Verification status is stated honestly: "read" means the source was consulted while writing this document;
"from memory" means it must be checked before being cited anywhere public.

| Source | Relevance | Status |
| --- | --- | --- |
| Givehchian et al., "Evaluating Physical-Layer BLE Location Tracking Attacks on Mobile Devices", IEEE S&P 2022 | RF fingerprinting of phones, bypass of address randomization | read |
| Givehchian et al., "Practical Obfuscation of BLE Physical-Layer Fingerprints on Mobile Devices" | Chipset-level frequency-offset obfuscation, evaluated on the TI CC2640 | read |
| Becker, Li, Starobinski, "Tracking Anonymized Bluetooth Devices", PETS 2019 | Payload fields that link across address rotation | cited within the sources above |
| Martin et al., "Handoff All Your Privacy", PETS 2019 | Linkable fields and counters in Apple's BLE protocols | cited within the sources above |
| Vanhoef et al., "Why MAC Address Randomization Is Not Enough", AsiaCCS 2016 | Wi-Fi discovery leaks despite randomization | cited within the sources above |
| Piotrowska et al., "Loopix: An Anonymous Communication System", USENIX Security 2017 | Providers, Poisson mixing, cover loops | from memory |
| Danezis and Goldberg, "Sphinx: A Compact and Provably Secure Mix Format", IEEE S&P 2009 | Fixed-size layered packets (track R1) | from memory |
| Perrin, "The Noise Protocol Framework" | Handshake patterns NN and IK | from memory |
| Marlinspike and Perrin, "The X3DH Key Agreement Protocol" and "The Double Ratchet Algorithm" | Phase 7 | from memory |
| DP-3T and Apple Find My rolling identifier designs | Rolling rendezvous tokens | from memory |
| Albrecht et al., "Mesh Messaging in Large-scale Protests: Breaking Bridgefy", CT-RSA 2021 | Cautionary precedent for mesh messengers | from memory |
| Overlier and Syverson, "Locating Hidden Servers", IEEE S&P 2006 | Origin of the entry-guard rationale | from memory |

## 14. Change log

| Date | Change |
| --- | --- |
| 2026-12-14 | First version. Audit read from `98b2dae`. |
| 2026-12-24 | Knit 2.15.0 merged: audit read again, F16 found, section 3.1 maps what Knit already closed, D11 and D12 opened. Phase 0's instruments built. |
