---
id: "2026-12.cuka"
slug: lattice-follows-knit-through-a-vendor-branch
title: "Lattice follows Knit through a vendor branch"
date: 2026-12-24
topics: [build, scope, room, migrations]
---

# ADR 2026-12.cuka — Lattice follows Knit through a vendor branch

Status: Accepted (2026-12-24).

**What was observed.** Lattice began as a copy of Knit's tree at `b99d5043` (2.2.2) with its package renamed, imported in
one commit with no shared history. Knit then moved to 2.15.0 in a few months: thousands of files, sixteen database
versions, and most of the work this fork had planned for its links and adverts. With no common ancestor and every path
renamed, git had nothing to merge against.

**Decisions.**

1. **`vendor/knit` holds Knit, renamed, and nothing else.** One commit per imported Knit version, each written by
   `scripts/upstream/snapshot.py` from a Knit commit: `app.getknit.knit` becomes `org.lattice`, `KnitDatabase` becomes
   `LatticeDatabase`, paths move, imports are sorted again. Nothing is edited by hand there, so the difference between two
   of its commits is exactly what Knit changed. `main` merges that branch, and git sees a true three-way merge. The
   procedure is `docs/UPSTREAM.md`.
2. **A user's words are not renamed.** Wire markers (`_knitmesh1._tcp`, `0xFE30`, `KNITSPAKE1`), key-derivation labels and
   most class names keep Knit's spelling. The markers are what let a Lattice phone mesh with a Knit phone, and the
   labels are inside signed or derived bytes.
3. **Database versions are `1000 + Knit's version` from here.** Lattice's own versions 2 and 3 (a phone number and a
   profile-sent stamp on `peers`) collide with Knit's 2 and 3, which are other changes. A Lattice phone at 1, 2 or 3
   steps to 1001, which is Knit's 1 plus Lattice's columns, and then takes Knit's own migrations, each shifted by 1000
   (`LatticeMigrations`). A thousand leaves room for a Lattice-only change to take the next thousand. A version from 4 to
   47 can only be a Knit backup, and steps to 1000 plus itself.
4. **Lattice's additions stay small and to one side**: `mesh/sms/`, `ui/smsrequests/`, `ui/security/`, `scripts/privacy/`,
   `scripts/upstream/`, and flags in `gradle.properties`. What sits outside Knit's files cannot conflict.

**Cost.** Knit's decision log replaces Lattice's short one, and its ids win: Lattice's ADR 016 is 2026-12.nn9x now. Strings
that say "Knit" on screen come with every merge; only `app_name` is Lattice's.

**Rejected.** Cherry-picking what looked useful: the blinded advert alone touches the key exchange, the database, the link
handshake and the transport, and depends on most of what landed before it.
