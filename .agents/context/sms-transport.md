# SMS/MMS carrier transport — design notes and open questions

> **Status: parked (2026-12-14), and off in every build since 2026-12-24.** The code is complete through the
> explicit-accept gate, the requests screen and its migration, but `BuildConfig.SMS_PLANE` is false unless a build passes
> `-PsmsPlane=true`, and only then does the manifest ask for `SEND_SMS` and `RECEIVE_SMS` (ADR 2026-12.pg4d). Open
> defect: the requests screen was seen empty on a real phone after first contact; the receive chain's debug logging is in,
> the cause is not confirmed. Re-entry conditions: `docs/ANTI_TRACKING_ROADMAP.md` section 1.2.

Working notes for the SMS/MMS transport, built in small batches. Read this before touching anything
under `mesh/sms/` or `data/peer/PeerEntity.kt`'s `phoneNumber` field.

## Why this exists

The mesh transports (`mesh/wifiaware/`, `mesh/bluetooth/`) only work when a peer is in radio range —
typically a few hundred meters. SMS/MMS rides the carrier network instead: it works anywhere there's any
cell signal, needs no data plan (SMS/MMS ride the signaling channel, not the data connection, so they're
billed and provisioned separately and often survive when data doesn't), and gets carrier priority over
data traffic. The two transports cover structurally different failure modes — mesh covers "nearby, zero
infrastructure"; SMS covers "far apart, or infrastructure is degraded, but the phone network itself still
works" — which is the actual point of adding it, not "one more transport for its own sake".

Plain SMS is unencrypted in transit (carrier-visible, same as it's been since the 90s). The goal here is
specifically to run Lattice's real end-to-end crypto (`mesh/crypto/` — X25519/Tink, the same stack mesh
uses) *over* SMS as the wire, not to build a second, weaker crypto scheme for it the way Dres's original
static-passphrase `SmsCrypto` did. The carrier still sees that a message was sent and roughly how large —
that's inherent to SMS and can't be hidden — but not its content.

## The core tension: `MeshTransport` is radio-shaped, SMS isn't

`mesh/MeshTransport.kt` is the seam every transport implements, and it's deliberately shaped around
*proximity radios*: `neighbors`/`reachable` (who's nearby right now), `health` (is the radio on and
working), `fastFanout`/`fastSend` (a message-channel coordination plane with no data path), `sendDigest`
(store-and-forward custody diffing over a live link), `radioContended`/`highThroughput` (radio-specific
routing hints). SMS has none of this: no discovery (you already know the number), no persistent link, no
"radio health" beyond "does this device have an SMS-capable SIM", and a payload ceiling of ~140 bytes per
raw SMS segment (MMS for anything larger).

Decision: implement `MeshTransport` anyway, rather than inventing a parallel non-radio transport
abstraction. Most of the interface already has sensible defaults for exactly this shape (`hasFastPlane`,
`highThroughput`, `radioContended`, `fastFanout`, `fastSend`, `sendDigest` all default to "off/no-op" —
see the fakes and the demo transport for precedent). The real work for `SmsTransport` is `start`/`stop`
(register/unregister the `SmsReceiver`), `send`/`sendFile` (encode a `WireEnvelope` onto SMS/MMS and hand
it to `SmsManager`), and `inbound` (decode an incoming SMS/MMS back into a `WireEnvelope`). `neighbors`/
`reachable` for this transport means "peers with a `phoneNumber` attached", not a live radio sighting —
worth flagging clearly in the class doc when it's written, since every other implementation's reading of
those two properties is proximity-based and this one deliberately isn't.

## Addressing: phone number is a routing hint, never identity

Mesh identity is 100% `nodeId` (a cryptographic identity — see `mesh/crypto/`), with `verified` (safety
number / QR) as the only thing that carries authentication. SMS needs a phone number to address a message
at the carrier level, but a phone number must never become a second identity system living alongside
`nodeId` — that would split "who is this peer" into two answers that can disagree.

Landed (`PeerEntity.phoneNumber`; `LatticeMigrations` carries it): an optional, nullable phone-number
field on the existing `nodeId`-keyed `peers` row. Attaching a number is explicitly *not* a trust event —
it doesn't touch `verified` or `pubKey`, and nothing populates it automatically from any transport (a
nodeId carries no phone number; one should never be inferred). `NULL` means "mesh-only", and `SmsTransport`
skips a peer with no number the same way any transport skips a peer it can't reach.

## Open questions for later batches (not yet decided)

- **Default SMS app.** Decided (batch 2), reverted to that decision after a batch 3 detour: **not
  claimed.** `SmsTransport` registers only a dynamic `BroadcastReceiver` for `SMS_RECEIVED_ACTION`, which
  any app holding `RECEIVE_SMS` gets regardless of default-app status. This is the smaller ask and enough
  for send/receive of Lattice's own traffic; it does *not* get us MMS, reliable interception ahead of the
  real default SMS app, or the ability to suppress the system "message sent" UI chrome. Batch 3 claimed the
  role anyway to get MMS; batch 4 reverted it once it became clear that without a real plain-SMS
  conversation UI, claiming the role breaks the user's actual texting rather than adding to it. See the
  `sendFile` section below for why this is now a *permanent* stance, not just the current one.
- **Dres's `ContactsStore.kt`** — still unresolved, not touched by batch 2.

## `sendFile` (permanently out of scope)

Was listed under "open questions" as needing per-recipient `MessageCrypto`-style encryption wired in
(batch 3 entry below). That framing turned out to be wrong: encryption was never the blocker. SMS itself
tops out around ~1600 characters via concatenated-SMS UDH — nowhere near enough for a real file — so
`sendFile` actually needs MMS, and MMS is hard-gated behind the Android default-SMS-app role. That's the
exact role batch 3 claimed and batch 4 reverted, for the same UX reason as before (no plain-SMS
conversation/compose UI ⇒ claiming the role breaks the user's real texting). Re-implementing `sendFile` for
real would mean re-opening that decision, not just adding a crypto call.

Considered and explicitly rejected: chunking a file across many concatenated SMS segments instead of MMS.
Technically avoids the default-app role, but is slow, costs real per-segment carrier fees, and risks
tripping carrier spam/abuse filters on a message train that looks nothing like normal texting.

**Decision: `sendFile` stays permanently `false` for this transport.** SMS mesh fallback is text-only —
not a temporary gap, an accepted scope boundary. Documented in `SmsTransport`'s class doc and the
`sendFile` override itself so a future session doesn't re-litigate this as an oversight.

## Phone number normalization (resolved)

`SmsTransport.onSmsReceived` used to match an inbound SMS's `originatingAddress` against the stored
`phoneNumber` with an exact string comparison — no E.164 normalization, so a correctly configured peer
whose carrier delivered a differently-formatted address (spacing, missing/extra country code) would
silently fail to match.

Fixed with `PhoneNumberNormalizer.kt` (wraps `com.googlecode.libphonenumber`, see the version catalog for
why this dependency): both the stored `phoneNumber` (normalized once per `observeWithPhoneNumber` refresh,
in `start()`) and the inbound `originatingAddress` (normalized per-message, in `onSmsReceived`) go through
the same `normalize()` call before comparison, using the SIM's country (`telephonyManager.simCountryIso`)
as the default region for national-format numbers. A stored number that fails to normalize is excluded
from SMS routing with a warning log rather than silently matching nothing; an inbound sender that fails to
normalize (alphanumeric sender ID, malformed address) falls through to the same "unrecognized number"
outcome as a normalized sender with no matching entry.

Verified against the actual pinned tool versions: downloaded ktlint 1.8.0 and detekt 2.0.0-alpha.5 CLI
jars from GitHub releases and ran both against every changed file — 0 findings (detekt did catch a real
`ReturnCount` violation on the first pass; fixed by merging two guard clauses into one). Couldn't compile
or execute against real bytecode this time: `PhoneNumberNormalizer`
needs the actual `libphonenumber` jar, which isn't resolvable in this sandbox (no Maven Central/Google
Maven access) — so this is doc/lint-verified, not execution-verified. Added `PhoneNumberNormalizerTest.kt`
(JVM unit test) for CI to actually run.

## Wire-size measurement (resolved, batch 2)

Couldn't get a compiled measurement in this sandbox (no Maven/Google repo access for
`kotlinx-serialization-cbor`, same constraint as the rest of the build) — this is a hand-computed estimate
from the actual field shapes in `Wire.kt` / `MessageCrypto.kt`, not a golden-vector run. Worth re-deriving
from a real `WireCodec.encodeWire()` call once this can build for real.

For a short single-recipient DM ("Hey, see you at 6"):
- `EncEnvelope`: `nonce` (12 B) + `ct` (~30 B plaintext + 16 B GCM tag ≈ 46 B) + one `WrappedKey`
  (`to` nodeId ~44–66 B + Tink hybrid-wrapped 32 B content key ≈ 100–140 B) + CBOR map overhead ≈ **~250 B**.
- `RelayEnvelope` wrapping it (`type`, `id`, `senderId`, `sentAt`, `recipientId`, the payload above, map
  overhead) ≈ **~410 B**.
- `WireEnvelope` wrapping *that* (`ttl`/`hops`/`relay`, 64 B Ed25519 `sig`, the `signed` bytes above) ≈
  **~495 B**.

Base64'd for SMS transport (`SmsWireCodec.encode`), ~495 B → ~660 chars. At the GSM-7 concatenated budget
(153 chars/part, `SmsWireCodec.GSM7_CONCAT_PART_CHARS`) that's **5 parts** — comfortably inside the ~10-part
practical ceiling this doc flagged as needing a real number.

The number that doesn't scale well: every additional group recipient adds one more `WrappedKey`
(~100–140 B) to the payload. A 3-recipient group message is already pushing 7–8 parts; a 5+ recipient group
message will blow past the ceiling. Decision for this batch: `SmsTransport` doesn't special-case this —
`send()` just encodes and calls `SmsManager.divideMessage`/`sendMultipartTextMessage`, so an oversized
message degrades to "many SMS parts" rather than failing outright, but a real group-size cutoff (route to
MMS, or refuse and tell the user) is still an open call for whenever MMS lands.

## What goes over SMS

`SmsRouting.smsRecipient` is the only gate, and it admits one thing: a chat frame this phone wrote, sent as a direct
message, to the person it is addressed to. Until 2026-12-24 the transport sent whatever `MeshManager` handed it to every
contact with a number, so a flooded or relayed frame became a paid text to each of them, about somebody else's
conversation. A first-contact profile does not pass through it: `SmsBootstrap` sends that straight to a number, and only
on a tap.

## First contact over SMS

Trust on first use, as over the radios, with a decision by the user in front of it, because a sender's number is easy to
fake and the carrier sees the exchange.

- **Receiving.** `SmsTransport.onSmsReceived` accepts a frame from an unknown number and lets the inbound pipeline judge
  it. A genuine self-certifying profile is pinned as a new, unverified peer; anything else is dropped there.
- **Answering.** Never automatic: replying to a stranger's profile with ours would hand it to anyone who can send a text.
  The requests screen lists peers with a number and a key but no `profileSentAt`; accepting one sends our profile
  (`SmsBootstrap`) and stamps it. "Message someone by phone number" is the same action from the other side.
- **Our profile** comes from `MeshManager.signedOwnProfile()`, the same frame the mesh floods.

## Not coming back

The default-SMS-app role and MMS were built and taken out again: with no conversation screen, holding the role stopped the
user's ordinary texts from being readable anywhere. Files need MMS and MMS needs the role, so `sendFile` stays false. If
that is ever wanted, it is a messaging app's worth of interface, decided on its own. The attempt is in git history before
`98b2dae`.
