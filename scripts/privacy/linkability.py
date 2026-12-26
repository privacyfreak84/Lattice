#!/usr/bin/env python3
"""How well can a stranger follow a Lattice phone by its discovery payloads? Read off an ObserverTap log.

The log is what one observing phone heard (`…debug.OBSERVE`, .agents/context/debug-bridge.md): raw payloads with the
address each came from. This plays the attacker over it, in the order an attacker would:

1. NAMES. The node ids readable in clear, per radio. One is enough: nothing below matters for a phone that says its name.
2. STABLE BYTES. Per radio, which byte positions keep one value within an address yet differ between addresses, and so
   could tell two phones apart, with each position's entropy over all addresses.
3. CHAINS. Address rotation protects only if the old address and the new one cannot be joined. Two addresses are joined
   when one falls silent as the other appears (within --gap seconds, at a similar signal strength) or when both carry the
   same bytes at the positions that tell phones apart. A chain is a phone followed across its rotations.
4. SLIPS. A payload field that changes while the address stays, or stays while the address changes: each joins two
   sightings the rotation meant to separate. (F3 of docs/ANTI_TRACKING_ROADMAP.md was one.)

`--phones N` says how many phones were really there, which turns the chains into a score: 0 % when every address stands
alone, 100 % when each phone is one chain. Without it the chains are printed and not scored. A Wi-Fi Aware sighting has
no address (Android hides it), so Aware counts for names and stable bytes only.

`--json` prints the same as JSON, for a baseline file to be compared against. Standard library only; tests:
`python3 -m unittest scripts/privacy/test_linkability.py`.
"""

import argparse
import csv
import json
import math
import statistics
import sys
from collections import Counter, defaultdict
from dataclasses import dataclass, field

COLUMNS = ["wall_ms", "elapsed_ms", "radio", "address", "rssi", "payload_hex", "what", "clear_id"]
ADVERTS = ("ble", "ble-coded")
# The presence advert's layout (BleAdvertPayload): what each byte is, so a finding names a field and not an offset.
FIELDS = [("capabilities", 0, 1), ("id or tag", 1, 17), ("digest cue", 17, 21), ("psm", 21, 23), ("flags", 23, 24)]


@dataclass
class Sighting:
    at: float
    radio: str
    address: str
    rssi: int | None
    payload: bytes
    what: str
    clear_id: str


@dataclass
class Track:
    """One address on one radio, from its first sighting to its last."""

    radio: str
    address: str
    sightings: list = field(default_factory=list)

    @property
    def start(self):
        return self.sightings[0].at

    @property
    def end(self):
        return self.sightings[-1].at

    def rssi(self, last):
        near = [s.rssi for s in (self.sightings[-10:] if last else self.sightings[:10]) if s.rssi is not None]
        return statistics.median(near) if near else None


def read(lines):
    rows = csv.DictReader(lines)
    if rows.fieldnames != COLUMNS:
        sys.exit(f"not an ObserverTap log: columns {rows.fieldnames}")
    out = [
        Sighting(
            at=int(r["elapsed_ms"]) / 1000,
            radio=r["radio"],
            address=r["address"],
            rssi=int(r["rssi"]) if r["rssi"] else None,
            payload=bytes.fromhex(r["payload_hex"]),
            what=r["what"],
            clear_id=r["clear_id"],
        )
        for r in rows
    ]
    return sorted(out, key=lambda s: s.at)


def tracks(sightings):
    by = {}
    for s in sightings:
        by.setdefault((s.radio, s.address), Track(s.radio, s.address)).sightings.append(s)
    return sorted(by.values(), key=lambda t: t.start)


def names(sightings):
    """Per radio: how many sightings, how many name a node id in clear, how many ids, and in what kind of payload."""
    out = {}
    for radio in sorted({s.radio for s in sightings}):
        heard = [s for s in sightings if s.radio == radio]
        named = [s for s in heard if s.clear_id]
        out[radio] = {
            "sightings": len(heard),
            "naming": len(named),
            "ids": len({s.clear_id for s in named}),
            "by": dict(sorted(Counter(s.what for s in named).items())),
        }
    return out


def entropy(values):
    total = sum(values.values())
    return -sum(n / total * math.log2(n / total) for n in values.values()) + 0.0


def field_of(radio, position):
    if radio in ADVERTS:
        for name, start, end in FIELDS:
            if start <= position < end:
                return name
    return "byte"


def telling(found):
    """Per radio, the positions that hold still inside an address and differ between addresses, with their entropy."""
    out = {}
    for radio in sorted({t.radio for t in found}):
        mine = [t for t in found if t.radio == radio]
        width = min(len(s.payload) for t in mine for s in t.sightings)
        positions = []
        for p in range(width):
            seen = [{s.payload[p] for s in t.sightings} for t in mine]
            values = Counter(next(iter(v)) for v in seen if len(v) == 1)
            if all(len(v) == 1 for v in seen) and len(values) > 1:
                positions.append({"position": p, "field": field_of(radio, p), "entropy_bits": round(entropy(values), 2)})
        out[radio] = positions
    return out


def slips(found):
    """Changes that miss the address change: a field that moves under one address, a telling field that outlives it."""
    out = Counter()
    for t in found:
        if t.radio not in ADVERTS:
            continue
        for a, b in zip(t.sightings, t.sightings[1:]):
            for name, start, end in FIELDS:
                if a.payload[start:end] != b.payload[start:end]:
                    out[f"{name} changed under one address"] += 1
    for radio in ADVERTS:
        mine = [t for t in found if t.radio == radio]
        for name, start, end in FIELDS:
            carried = Counter()
            for t in mine:
                value = t.sightings[0].payload[start:end]
                if any(value):
                    carried[value] += 1
            # A value every address shares says nothing; one that some share joins them.
            if len(carried) > 1 and (joined := sum(n - 1 for n in carried.values() if n > 1)):
                out[f"{name} kept across addresses"] += joined
    return dict(sorted(out.items()))


def signature(track):
    """The bytes a stranger would match two addresses by: the id or tag, the digest cue when it says anything, the PSM."""
    p = track.sightings[0].payload
    return [bytes(p[a:b]) for name, a, b in FIELDS if name in ("id or tag", "digest cue", "psm") and any(p[a:b])]


def chains(found, gap, spread):
    """Adverts' addresses joined into phones: by shared bytes at any time, else by one ending as another begins."""
    mine = [t for t in found if t.radio == "ble"]
    parent = list(range(len(mine)))

    def root(i):
        while parent[i] != i:
            i = parent[i]
        return i

    links = Counter()
    owners = defaultdict(list)
    for i, t in enumerate(mine):
        for part in signature(t):
            # The PSM is one of 128 and phones share them by chance: it joins only what the clock also joins, below.
            if len(part) > 2:
                owners[part].append(i)
    for same in owners.values():
        for i in same[1:]:
            if root(i) != root(same[0]):
                parent[root(i)] = root(same[0])
                links["bytes"] += 1
    taken = set()
    for i, old in enumerate(mine):
        best = None
        for j, new in enumerate(mine):
            # Either side of the hand-over: a phone may raise its new set just before the old one's last packet is heard.
            apart = abs(new.start - old.end)
            if i == j or j in taken or new.start <= old.start or new.end <= old.end or apart > gap:
                continue
            a, b = old.rssi(last=True), new.rssi(last=False)
            if a is not None and b is not None and abs(a - b) > spread:
                continue
            key = (apart, abs((a or 0) - (b or 0)))
            if best is None or key < best[0]:
                best = (key, j)
        if best and root(best[1]) != root(i):
            taken.add(best[1])
            parent[root(best[1])] = root(i)
            links["timing"] += 1
    groups = defaultdict(list)
    for i, t in enumerate(mine):
        groups[root(i)].append(t)
    return sorted(groups.values(), key=lambda g: g[0].start), dict(links)


def followed(groups, phones):
    """0 when no two addresses were joined, 100 when each of [phones] phones is one chain."""
    addresses = sum(len(g) for g in groups)
    if addresses <= phones:
        return None
    return round(100 * min(1.0, (addresses - len(groups)) / (addresses - phones)))


def report(sightings, gap, spread, phones):
    found = tracks(sightings)
    groups, links = chains(found, gap, spread)
    lives = [t.end - t.start for g in groups for t in g[:-1]]
    return {
        "minutes": round((sightings[-1].at - sightings[0].at) / 60, 1),
        "names": names(sightings),
        "addresses": dict(sorted(Counter(t.radio for t in found).items())),
        "adverts_per_hour_per_address": {
            radio: round(statistics.median(len(t.sightings) / max(t.end - t.start, 1) * 3600 for t in found if t.radio == radio))
            for radio in ADVERTS
            if any(t.radio == radio for t in found)
        },
        "telling_bytes": telling(found),
        "slips": slips(found),
        "chains": [{"addresses": len(g), "minutes": round((g[-1].end - g[0].start) / 60, 1)} for g in groups],
        "joined_by": links,
        "address_life_minutes": round(statistics.median(lives) / 60, 1) if lives else None,
        "phones": phones,
        "followed_pct": followed(groups, phones) if phones else None,
    }


def text(r):
    yield f"{r['minutes']} minutes heard"
    yield ""
    yield "1. Names readable in clear"
    for radio, n in r["names"].items():
        kinds = ", ".join(f"{k} {v}" for k, v in n["by"].items())
        yield f"   {radio}: {n['naming']} of {n['sightings']} sightings name {n['ids']} phone(s)" + (f" ({kinds})" if kinds else "")
    yield ""
    yield "2. Bytes that tell addresses apart"
    for radio, positions in r["telling_bytes"].items():
        fields = Counter(p["field"] for p in positions)
        yield f"   {radio}: " + (", ".join(f"{f} ({n} bytes)" for f, n in fields.items()) or "none")
    yield ""
    yield "3. Phones followed across address changes"
    yield f"   {sum(c['addresses'] for c in r['chains'])} addresses joined into {len(r['chains'])} chains {r['joined_by'] or ''}".rstrip()
    if r["address_life_minutes"] is not None:
        yield f"   an address lived {r['address_life_minutes']} minutes (median)"
    if r["followed_pct"] is not None:
        yield f"   followed: {r['followed_pct']} % of what {r['phones']} phones gave a perfect follower"
    yield ""
    yield "4. Fields out of step with the address"
    yield from (f"   {what}: {n}" for what, n in r["slips"].items())
    if not r["slips"]:
        yield "   none"


def main():
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("log", help="a sightings.csv pulled off the observing phone")
    parser.add_argument("--phones", type=int, help="how many phones were really in range")
    parser.add_argument("--gap", type=float, default=15, help="seconds between one address ending and the next beginning")
    parser.add_argument("--spread", type=float, default=12, help="dB the two may differ by")
    parser.add_argument("--json", action="store_true")
    args = parser.parse_args()
    with open(args.log, newline="", encoding="ascii") as lines:
        sightings = read(lines)
    if not sightings:
        sys.exit("the log holds no sighting")
    r = report(sightings, args.gap, args.spread, args.phones)
    print(json.dumps(r, indent=2) if args.json else "\n".join(text(r)))


if __name__ == "__main__":
    main()
