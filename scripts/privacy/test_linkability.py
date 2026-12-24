"""Tests for scripts/privacy/linkability.py: python3 -m unittest scripts/privacy/test_linkability.py"""

import importlib.util
import io
import random
import unittest
from pathlib import Path

SPEC = importlib.util.spec_from_file_location("linkability", Path(__file__).with_name("linkability.py"))
lint = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(lint)

MINUTE = 60


def advert(tag, cue=b"\0" * 4, psm=0x81, caps=0x11, flags=0x18):
    return bytes([caps]) + tag + cue + psm.to_bytes(2, "big") + bytes([flags])


class Air:
    """A log under construction: each phone airs once a second, on an address per stay."""

    def __init__(self, seed=1):
        self.random = random.Random(seed)
        self.rows = []

    def stay(self, start, seconds, payload, rssi, address=None, clear_id="", radio="ble", what="tag"):
        address = address or ":".join(f"{self.random.randrange(256):02X}" for _ in range(6))
        for t in range(seconds):
            at = int((start + t) * 1000)
            self.rows.append((at, at, radio, address, rssi + self.random.randrange(-2, 3), payload.hex(), what, clear_id))
        return address

    def sightings(self):
        body = "\n".join(",".join(map(str, r)) for r in self.rows)
        return lint.read(io.StringIO(",".join(lint.COLUMNS) + "\n" + body + "\n"))

    def report(self, phones=None):
        return lint.report(self.sightings(), gap=15, spread=12, phones=phones)

    def tag(self):
        return b"\xce\x73\x9f" + self.random.randbytes(13)


class Names(unittest.TestCase):
    def test_a_clear_advert_names_its_phone_and_a_tag_names_nobody(self):
        air = Air()
        air.stay(0, 10, advert(b"A" * 16), -50, clear_id="nodea", what="id")
        air.stay(0, 10, advert(air.tag()), -50)
        self.assertEqual(air.report()["names"]["ble"], {"sightings": 20, "naming": 10, "ids": 1, "by": {"id": 10}})

    def test_a_page_that_names_its_author_is_counted_under_its_frame(self):
        air = Air()
        air.stay(0, 3, b"\x03abc", -50, clear_id="nodea", radio="ble-page", what="page-profile")
        self.assertEqual(air.report()["names"]["ble-page"]["by"], {"page-profile": 3})


class Chains(unittest.TestCase):
    def test_a_stable_id_joins_every_address_whatever_the_time_between(self):
        air = Air()
        for hour in range(4):
            air.stay(hour * 3600, MINUTE, advert(b"A" * 16, psm=0x81 + hour), -50 - 10 * hour)
        r = air.report(phones=1)
        self.assertEqual([c["addresses"] for c in r["chains"]], [4])
        self.assertEqual(r["joined_by"], {"bytes": 3})
        self.assertEqual(r["followed_pct"], 100)

    def test_a_digest_cue_that_outlives_the_address_joins_two(self):
        air = Air()
        air.stay(0, MINUTE, advert(air.tag(), cue=b"\1\2\3\4"), -50)
        air.stay(3600, MINUTE, advert(air.tag(), cue=b"\1\2\3\4", psm=0x92), -80)
        air.stay(3600, MINUTE, advert(air.tag(), cue=b"\5\6\7\x08", psm=0x93), -50)
        r = air.report()
        self.assertEqual(sorted(c["addresses"] for c in r["chains"]), [1, 2])
        self.assertEqual(r["slips"], {"digest cue kept across addresses": 1})

    def test_a_lone_phone_rotating_is_followed_by_the_clock(self):
        air = Air()
        for turn in range(4):
            air.stay(turn * 15 * MINUTE, 15 * MINUTE, advert(air.tag(), psm=0x81 + turn), -50)
        r = air.report(phones=1)
        self.assertEqual(r["joined_by"], {"timing": 3})
        self.assertEqual(r["followed_pct"], 100)

    def test_an_overlapping_hand_over_is_still_one_phone(self):
        air = Air()
        air.stay(0, 100, advert(air.tag()), -50)
        air.stay(97, 100, advert(air.tag(), psm=0x90), -50)
        self.assertEqual([c["addresses"] for c in air.report()["chains"]], [2])

    def test_signal_strength_keeps_two_phones_that_rotate_together_apart(self):
        air = Air()
        for turn in range(3):
            air.stay(turn * 100, 100, advert(air.tag(), psm=0x81 + turn), -45)
            air.stay(turn * 100, 100, advert(air.tag(), psm=0x91 + turn), -85)
        self.assertEqual([c["addresses"] for c in air.report()["chains"]], [3, 3])

    def test_a_long_silence_breaks_the_chain(self):
        air = Air()
        air.stay(0, 100, advert(air.tag()), -50)
        air.stay(400, 100, advert(air.tag(), psm=0x90), -50)
        r = air.report(phones=1)
        self.assertEqual([c["addresses"] for c in r["chains"]], [1, 1])
        self.assertEqual(r["followed_pct"], 0)

    def test_a_shared_psm_alone_joins_nobody(self):
        air = Air()
        air.stay(0, 100, advert(air.tag(), psm=0x85), -50)
        air.stay(1000, 100, advert(air.tag(), psm=0x85), -50)
        self.assertEqual(len(air.report()["chains"]), 2)


class Bytes(unittest.TestCase):
    def test_the_telling_bytes_are_the_tag_and_the_psm(self):
        air = Air()
        for n in range(12):
            air.stay(n * 1000, 10, advert(air.tag(), psm=0x81 + n), -50)
        found = air.report()["telling_bytes"]["ble"]
        self.assertEqual({p["field"] for p in found}, {"id or tag", "psm"})
        self.assertNotIn(1, [p["position"] for p in found], "the tag's fixed prefix tells nobody apart")

    def test_a_cue_that_moves_under_one_address_is_a_slip_and_not_a_telling_byte(self):
        air = Air()
        tag = air.tag()
        address = air.stay(0, 10, advert(tag, cue=b"\0\0\0\1"), -50)
        air.stay(10, 10, advert(tag, cue=b"\0\0\0\2"), -50, address=address)
        air.stay(500, 10, advert(air.tag(), cue=b"\0\0\0\3"), -50)
        r = air.report()
        self.assertEqual(r["slips"], {"digest cue changed under one address": 1})
        self.assertNotIn("digest cue", {p["field"] for p in r["telling_bytes"]["ble"]})


class Text(unittest.TestCase):
    def test_the_report_reads(self):
        air = Air()
        air.stay(0, 100, advert(b"A" * 16), -50, clear_id="nodea", what="id")
        air.stay(0, 5, b"node|1|ff|d1", 0, clear_id="nodea", radio="aware", what="ssi")
        out = "\n".join(lint.text(air.report(phones=1)))
        self.assertIn("ble: 100 of 100 sightings name 1 phone(s) (id 100)", out)
        self.assertIn("aware: 5 of 5", out)


if __name__ == "__main__":
    unittest.main()
