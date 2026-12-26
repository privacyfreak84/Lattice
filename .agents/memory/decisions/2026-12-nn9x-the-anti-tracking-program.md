---
id: "2026-12.nn9x"
slug: the-anti-tracking-program
title: "The anti-tracking program (VEIL) is the priority; one coordinated wire break"
date: 2026-12-14
topics: [privacy, mesh, wire, scope]
---

# ADR 2026-12.nn9x — The anti-tracking program (VEIL) is the priority; one coordinated wire break

Status: Accepted (2026-12-14). It was ADR 016 of Lattice's own log until the Knit 2.15.0 merge (ADR 2026-12.cuka)
brought Knit's log, whose 016 is a different decision. Amended 2026-12-24, below.

SMS bootstrapping (batch 5) stalled the project and is parked; the re-entry conditions are in
`docs/ANTI_TRACKING_ROADMAP.md` section 1.2. The active priority is resistance to physical tracking and metadata
analysis, scoped to Android phones, BLE plus Wi-Fi Aware, no companion hardware.

A code audit at `98b2dae` found the stable 16-byte `nodeId` in every BLE advert and Wi-Fi Aware cue; a plaintext,
unauthenticated `HELLO`; insecure L2CAP channels and an app-wide NDP PMK that ships in the source (links were not
confidential); and sender, recipient, type, timestamp and hop count in clear routing metadata. MAC randomization cannot
help while the identity rides above it.

**Decisions.**

1. Adversaries A1-A4 are in scope. RF forensics (A5) is bounded to unlinkability between the RF identity and the Lattice
   identity plus reduced exposure; a software app cannot change the physical-layer fingerprint. Global and compromised-OS
   adversaries (A6) are out.
2. All wire-breaking work is batched into **one** coordinated break, "Epoch Zero", landing on `main` behind build flags
   that stay off in release until the release commit. Additive work ships on the normal cadence. No dual-stack:
   advertising the old format would defeat the purpose.
3. Phase 0 (instruments: `ObserverTap`, linkability analysis, ratchet tests, simulated observers, power and size
   baselines) comes before any behavioural change.
4. Flooding stays the distribution primitive; a routing table would be a tracking oracle. Layered routing is a gated
   research track, not a phase.
5. No exit or gateway role may be added without its own threat model. SMS would be one (ADR 2026-12.pg4d).

**Amended 2026-12-24, after the Knit 2.15.0 merge.** Knit closed the two worst Bluetooth findings on its own, without a
wire break: a rotating advert tag (ADR 2026-11.xp6d), links sealed after an ephemeral key exchange (ADR 2026-11.8mhs) and
a HELLO that proves its id (ADR 2026-11.264w). Point 2's "no dual-stack" gives way for those: they are in, and Lattice
keeps them, because a phone that still hears a plain advert is better off than one that waits for a break. What only a
break can close (the Wi-Fi Aware advert, clear routing metadata, frame sizes) stays batched. Knit plans a break of its
own (`docs/NEXT_WIRE_BREAK.md`), and Epoch Zero should be decided against it: joining Knit's keeps the larger crowd, a
break of Lattice's own ends interoperation with Knit phones.

Full plan, audit, KPIs and open decisions: `docs/ANTI_TRACKING_ROADMAP.md`.
