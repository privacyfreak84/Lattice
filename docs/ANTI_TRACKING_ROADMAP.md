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
