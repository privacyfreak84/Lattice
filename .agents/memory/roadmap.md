# Roadmap / out of scope (deferred, by design)

What's deliberately deferred, and what has since shipped. Update this as scope lands (the BLE + digest-pull
notes below moved from "deferred" to "implemented" — that evolution is why this is memory, not a static
doc). **Don't start a deferred item without explicit direction.**

## Active program: anti-tracking (VEIL)

The current priority (ADR 016): resist physical tracking and metadata analysis. The full plan, threat
model, audit, KPIs and open decisions are in **`docs/ANTI_TRACKING_ROADMAP.md`** — read it before touching
discovery adverts, the link handshake, the wire envelopes, relay timing, or custody keying. In order:
Phase 0 instruments (observer tap, ratchet tests, simulator, power baseline); Phase 1 quiet emitter
(additive); Phases 2-4 Noise links, rotating discovery and blinded fixed-size cells, shipped together as
one coordinated wire break ("Epoch Zero") behind flags; Phases 5-7 shaping, guards and ratchet as protocol
minors afterwards. Status: planned, nothing implemented. Explicit direction to start is given by this
program; items inside it are not "deferred".

## Parked

- **SMS bootstrapping (batch 5)** — parked 2026-12-14 because it stalled the project. Built through
  `98b2dae` (explicit-accept gate, requests screen, nav wiring). Open: the requests screen was observed
  empty on a real device; root cause unconfirmed (debug logging is in). Re-entry conditions:
  `docs/ANTI_TRACKING_ROADMAP.md` section 1.2. Design notes: `context/sms-transport.md`.

## Already shipped (was deferred)

- **The Bluetooth LE plane is implemented** (`mesh/bluetooth/`) and runs *simultaneously* with Wi-Fi Aware
  behind `CompositeMeshTransport` (wired in `di/MeshModule.kt`): BLE advertise/scan presence + persistent
  L2CAP CoC data links, *preferred* over NAN's ephemeral NDP, with per-peer escalating connect backoff and
  A2DP-audio instrumentation. It is a co-plane, **not** a fallback, and BLE-capable devices use it
  regardless of Wi-Fi Aware support.
- **Digest/pull anti-entropy** — the cue-plane `StoreDigest`/`DigestTracker` + the data-path
  `LinkFraming.Type.DIGEST` id-diff (`docs/DIGEST_PULL_REATTACH.md`).
- **Inbound key-request** for a frame received from a not-yet-pinned sender (the inbound complement of
  retransmit-on-key-arrival) — now `KeyExchange`; see `context/store-and-forward.md`.
- **R8 obfuscation (name mangling)** is enabled on release/staging (was shrink + optimize only, behind
  `-dontobfuscate`). The wire stays safe by construction — kotlinx.serialization compile-time descriptors +
  the frozen wire/identity DTOs pinned unrenamed in `keepRules/knit-r8.keep` — and `FileKind`'s file-header
  token is decoupled from its enum constant name (`FileKind.wire`). See decisions ADR 012. Deferred: tighten
  the broad library `{ *; }` keeps to minimal targeted keeps (bigger size win, larger test surface).

## Still deferred (by design)

- **BLE promotion gate on A2DP audio** — the adaptive scan throttle now drops the **scan** to its floor
  while streaming (`ScanDemandPolicy` / the demand-gated `scanLoop`), but **connects** are still not gated
  on `contended` (it remains diagnostic-only for the connect path).
- **Connectionless BLE side-channel for small frames** — the BLE analogue of the NAN coordination/fast-fanout
  plane: carry small floodable frames (broadcast chat, receipts, reactions, typing) over BLE **extended
  advertising** so they bypass an in-flight L2CAP file transfer entirely instead of head-of-line-queuing
  behind it on the one ordered stream. The shipped `TransferPacePolicy` feed-cap (`FramedLink.paceBytesPerSec`)
  *mitigates* the stall by pacing the blob feed below link capacity; this would *structurally* split
  interactive frames from bulk. DMs stay on L2CAP. See knit/knit-next#13.
- **True DM routing** — DMs still flood; only the addressed recipient delivers/acks. Store-and-forward now
  *carries* undelivered DMs (`context/store-and-forward.md`), but there is still no routing table.
  Owned by the anti-tracking program: blinded flooding comes first (a routing table would be a tracking
  oracle); layered routing is the gated research track R1.
- **Group key-gap retransmit** — the group analogue of the DM `flushPendingFor`: a group message already
  floods to the members whose keys are known, so reaching a member whose key arrives *later* needs a fresh
  re-seal, not custody.
- **E2E hardening** — forward secrecy / a ratchet (static keys only), **encrypting** reactions/receipts
  (they are signed now but still flood as cleartext metadata), and encrypting the broadcast room. See
  `context/e2e-encryption.md`.
  Owned by the anti-tracking program, Phase 7 (and sealed sender in Phase 4).
