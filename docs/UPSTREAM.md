# Merging Knit into Lattice

Lattice is a fork of [Knit](https://github.com/getknit/knit) with its own package name (`org.lattice`). It was imported as
one squashed commit, so the two repositories share no history and every path differs. This page is how Knit's changes come
across anyway. The decision is ADR 2026-12.cuka.

## How it works

The branch `vendor/knit` holds Knit's tree after Lattice's rename, one commit per imported version, and nothing else.
`scripts/upstream/snapshot.py` writes each one. Since both sides of a merge then use the same names, git can do an ordinary
three-way merge: the difference between two vendor commits is what Knit changed, and the difference between the older one
and `main` is what Lattice changed.

| Vendor commit | Knit | Merged |
| --- | --- | --- |
| first | `b99d5043`, 2.2.2 (what Lattice was imported from) | recorded with `-s ours`, 2026-12-24 |
| second | `4f48e9b6`, 2.15.0 | 2026-12-24 |
| third | `8cf5852d`, 2.15.1-alpha.0 (the Android 10 and 11 scan fix) | 2026-12-24 |

Never edit `vendor/knit` by hand and never rebase it: the next merge is only as quiet as its commits are faithful.

## The steps

1. **Read what is new.** In a Knit checkout, `git log <last imported>..<new>` and its `CHANGELOG.md`. Look first for
   anything that leaves the local mesh (a server, a carrier, a new permission) and anything that touches discovery, links,
   envelopes, relay timing or custody.
2. **Write the snapshot.**

   ```sh
   git worktree add /tmp/vendor vendor/knit
   cd /tmp/vendor && git rm -rq . && git clean -fdxq
   python3 <lattice>/scripts/upstream/snapshot.py <knit checkout> <commit> /tmp/vendor-out   # an empty directory
   cp -a /tmp/vendor-out/. /tmp/vendor/ && git add -A -f . && git commit
   ```

   The message is `vendor: Knit <version> (<short id>) under Lattice's names` with an `Upstream-Commit:` trailer.
3. **Merge** `vendor/knit` into a branch off `main`. Then take out what Lattice does not carry:

   ```sh
   xargs git rm -rq --ignore-unmatch < scripts/upstream/left-out.txt
   ```

4. **Resolve.** The standing answers:

   | File | Take |
   | --- | --- |
   | `.github/workflows/ci.yml` | Lattice's |
   | `.agents/memory/roadmap.md` | Knit's, and keep Lattice's "Active programs" and "Parked" sections at its top |
   | `.agents/memory/decisions.md` | either, then `python3 scripts/adr.py index` |
   | `app/gradle.lockfile` | Knit's, then `:app:dependencies --write-locks` |
   | `app_name` | Lattice's, in every language |
   | `gradle.properties` | both: Knit's lines and Lattice's posture block |
   | `LatticeDatabase.kt`, `LatticeMigrations.kt` | Knit's new entities; see below |

5. **The database.** Lattice's version is `1000 + Knit's`. Raise the Knit part, let `LatticeMigrations` shift Knit's new
   migrations, build once so Room writes `app/schemas/.../<version>.json`, and commit that file.
6. **New ways out.** Give any new plane that reaches a server or a carrier a `false` line in the posture block of
   `gradle.properties` (ADR 2026-12.pg4d), and add its `-P` flag to `scripts/upstream/test-flags.txt` if Knit's tests
   expect it on.
7. **Check.** `./gradlew :app:compileDebugKotlin` with no flags, which is Lattice as it ships, then
   `./gradlew :app:testDebugUnitTest $(cat scripts/upstream/test-flags.txt)`, `ktlintFormat`, and
   `python3 scripts/doc-lint.py`.
8. **Read `docs/ANTI_TRACKING_ROADMAP.md` section 3 again** against the merged code, and update the audit.

## What is renamed, and what must not be

The table in `scripts/upstream/snapshot.py` is the whole list: the package, its path forms, and `KnitDatabase`. Class names
such as `KnitApp` keep Knit's spelling, because renaming them would cost a conflict on every merge and show nobody
anything.

The wire keeps Knit's markers: the Wi-Fi Aware service `_knitmesh1._tcp`, the Bluetooth UUID `0xFE30`, and every
key-derivation label. That is why Lattice and Knit phones mesh with each other today. Changing one is a wire break, and
belongs to Epoch Zero.

## Left out

- **Screenshot references** (`app/src/screenshotTestDebug/reference`). Git LFS pointers to pictures that live on Knit's
  side; GitHub refuses a push that names LFS objects the repository does not hold. `snapshot.py` skips every pointer. The
  previews and their tests are here, and `:app:updateDebugScreenshotTest` renders a set of Lattice's own.
- **Knit's issue bots and review jobs** under `.github/`: they need its maintainer's secrets, and one closes issues by age.

`scripts/upstream/left-out.txt` lists the paths, and `scripts/doc-lint.py` reads it so Knit's docs may still name them.
