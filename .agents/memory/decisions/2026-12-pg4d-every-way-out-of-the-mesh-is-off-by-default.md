---
id: "2026-12.pg4d"
slug: every-way-out-of-the-mesh-is-off-by-default
title: "Every way out of the mesh is off by default"
date: 2026-12-24
topics: [privacy, scope, sms]
---

# ADR 2026-12.pg4d — Every way out of the mesh is off by default

Status: Accepted (2026-12-24).

Knit 2.15.0 brought planes that leave the local mesh: a relay and directory on the Internet, commons rooms, contacts linked
over the Internet, live calls outside the mesh, updates handed on by contacts, and SMS was already here. Each of them shows
an outsider something: that this phone runs the app, when, how much, and in SMS's case both phone numbers. ADR 2026-12.nn9x,
point 5, says no exit may be added without its own threat model, and a merge is an addition.

**Decision.** A Lattice build starts none of them unless it is asked to at build time. `gradle.properties` turns off
`internetPlane`, `commons`, `spoolDirectory`, `directLinks`, `liveCalls`, `groupCasts`, `knitAnywhere` and `peerUpdate`;
`smsPlane` defaults to off in `app/build.gradle.kts` and with it go `SEND_SMS` and `RECEIVE_SMS` from the manifest, the
transport, the requests screen and the phone-number field. Nothing is deleted, so `-P<name>=true` lights one and the
next merge has the same code to merge into. `scripts/upstream/test-flags.txt` is the set Knit's own tests expect.

**What a stock build can still contact.** `getknit.app`, for the speech and translation models, when the user taps to
download one. Link previews and the relay directory go with `INTERNET_PLANE`. Read from the source on 2026-12-24; a merge
that adds a host to `app/src/main` has to be read for this again.

**What stays on.** Calls, photos and files between phones in range; Wi-Fi Direct for files. LoRa boards stay available
because they do nothing until the user pairs one; they are a long-range transmitter and not an Internet exit, and need a
line in the threat model before they are recommended to anyone.

**SMS, when it returns.** Before this change its transport sent every frame it was handed, relayed ones included, to every
contact with a phone number. That would have spent the user's texts on other people's traffic and told the carrier the
shape of the mesh. `SmsRouting.smsRecipient` now admits only a direct message this phone wrote, to the person it is
addressed to. The re-entry conditions in `docs/ANTI_TRACKING_ROADMAP.md` section 1.2 still hold.

**Cost.** Two people out of radio range cannot reach each other with a stock Lattice build, where a stock Knit build can.
