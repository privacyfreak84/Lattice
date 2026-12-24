package org.lattice.mesh.spool

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.lattice.mesh.crypto.ContactCard
import java.util.Base64
import java.util.Random

/**
 * The relay invite codec on plain JVM. Golden vectors (mirrored in docs/RELAY_INVITE.md — keep them in
 * lockstep; rows are add-never-move) pin the exact bytes the daemon's `commons-invite` must reproduce
 * when it prints the link; the rest pins both link forms, every refusal, that the token and the secret
 * survive byte for byte, and that [RelayInvite.parse] survives arbitrary input.
 */
class RelayInviteTest {
    /** The §13 fixture secret — the same bytes `CommonsInviteTest` pins the daemon's text form for. */
    private val secret = ByteArray(32) { ((it * 7 + 10) and 0xFF).toByte() }

    private fun fullInvite() = RelayInvite.mint(PRIVATE_URL, secret, "Home")

    private fun bareInvite() = RelayInvite.mint(PUBLIC_URL)

    /**
     * The `ticketInvite` vector's body, assembled with this test's own [cbor] rather than [RelayInvite]: the phone has
     * no way to mint `i` or `k` (ADR 2026-10.3sk7), and a vector built by the code under test could only agree with
     * itself. The pinned string in [EXPECTED] was computed separately, by a throwaway Python script that writes the same
     * definite-length map by hand (major type 5 head, then each text key and value), so two independent assemblies
     * meet at one string.
     */
    private fun ticketInvite(): String = b64(cbor(linkedMapOf("v" to 1, "u" to TICKET_URL, "i" to ISSUER, "k" to KEY)))

    private fun vectors(): Map<String, String> =
        linkedMapOf(
            "fullInvite" to fullInvite(),
            "bareInvite" to bareInvite(),
            "ticketInvite" to ticketInvite(),
        )

    @Test
    fun everyInviteVectorMatchesItsPinnedValue() {
        val actual = vectors()
        assertEquals(EXPECTED.keys.toList(), actual.keys.toList())
        for ((name, value) in actual) {
            assertEquals("invite vector '$name' drifted — an unintended layout change", EXPECTED.getValue(name), value)
        }
    }

    @Test
    fun anInviteRoundTripsThroughBothLinkForms() {
        val compact = fullInvite()
        val forms =
            listOf(
                RelayInvite.url(compact),
                RelayInvite.schemeUrl(compact),
                "Join my Knit relay: ${RelayInvite.url(compact)} — see you there",
                "  ${RelayInvite.schemeUrl(compact)}\n",
            )
        for (form in forms) {
            val invite = parsed(form)
            assertEquals(form, PRIVATE_URL, invite.url)
            assertArrayEquals(secret, invite.secret)
            assertEquals("Home", invite.name)
        }
        val bare = parsed(RelayInvite.url(bareInvite()))
        assertEquals(PUBLIC_URL, bare.url)
        assertNull(bare.secret)
        assertNull(bare.name)
    }

    @Test
    fun theLinkAndTheTextInviteCarryTheSameSecret() {
        // One secret, two spellings: what the daemon prints as `knit-commons:v1:…` is byte-identical to
        // the `c` a link minted for the same room carries, so an operator can hand out either.
        assertArrayEquals(CommonsInvite.decode(PINNED_TEXT_INVITE), parsed(RelayInvite.url(fullInvite())).secret)
    }

    @Test
    fun theTokenSurvivesByteForByte() {
        val tokened = "wss://spool.example.org:9470/spool/v1?k=s3cret-T0ken_with=chars"
        assertEquals(tokened, parsed(RelayInvite.url(RelayInvite.mint(tokened))).url)
    }

    @Test
    fun theNameIsClampedToAGroupTitle() {
        val compact = RelayInvite.mint(PUBLIC_URL, secret, "  Our   household " + "x".repeat(60))
        val invite = parsed(RelayInvite.url(compact))
        assertEquals(32, invite.name?.length)
        assertTrue(invite.name!!.startsWith("Our household x"))
        assertNull(parsed(RelayInvite.url(RelayInvite.mint(PUBLIC_URL, secret, "   "))).name)
    }

    @Test
    fun mintRefusesTheWrongSecretLength() {
        assertTrue(runCatching { RelayInvite.mint(PUBLIC_URL, ByteArray(31)) }.isFailure)
    }

    @Test
    fun theRefusalReasonsAreSpecific() {
        assertEquals(RelayInvite.Reason.NOT_AN_INVITE, invalid(""))
        assertEquals(RelayInvite.Reason.NOT_AN_INVITE, invalid("hello there"))
        assertEquals(RelayInvite.Reason.NOT_AN_INVITE, invalid("https://getknit.app/"))
        assertEquals(RelayInvite.Reason.NOT_AN_INVITE, invalid(RelayInvite.URL_PREFIX))
        // No bare form: the compact string alone is not an invite, however long.
        assertEquals(RelayInvite.Reason.NOT_AN_INVITE, invalid(fullInvite()))
        assertEquals(RelayInvite.Reason.MALFORMED, invalid(RelayInvite.url("AAAA")))
        assertEquals(RelayInvite.Reason.TOO_LARGE, invalid(RelayInvite.url("A".repeat(4000))))
        assertEquals(RelayInvite.Reason.BAD_VERSION, invalid(RelayInvite.url(b64(cbor(mapOf("v" to 2, "u" to PUBLIC_URL))))))
        assertEquals(
            RelayInvite.Reason.BAD_SECRET,
            invalid(RelayInvite.url(b64(cbor(mapOf("v" to 1, "u" to PUBLIC_URL, "c" to ByteArray(31)))))),
        )
        assertEquals(RelayInvite.Reason.BAD_URL, invalid(RelayInvite.url(b64(cbor(mapOf("v" to 1, "u" to ""))))))
        assertEquals(
            RelayInvite.Reason.BAD_URL,
            invalid(RelayInvite.url(b64(cbor(mapOf("v" to 1, "u" to "https://spool.example/spool/v1"))))),
        )
        assertEquals(
            RelayInvite.Reason.BAD_URL,
            invalid(RelayInvite.url(b64(cbor(mapOf("v" to 1, "u" to "wss://spool.example/spool/v1 "))))),
        )
        assertEquals(RelayInvite.Reason.BAD_URL, invalid(RelayInvite.url(b64(cbor(mapOf("v" to 1, "u" to "wss://spool.example/\u0000"))))))
        assertEquals(RelayInvite.Reason.BAD_URL, invalid(RelayInvite.url(b64(cbor(mapOf("v" to 1, "u" to "wss://" + "a".repeat(300)))))))
    }

    @Test
    fun aUrlTheSheetWouldTitleWithAnotherHostIsRefused() {
        // #340: the sheet is titled with the host. User info, a `\` or a `#` end OkHttp's authority before the name a
        // reader sees, `%2e` decodes into a longer name, and a lookalike letter or a format character renders as a
        // name it is not — each would title the sheet with one host while the socket dials another.
        val refused =
            listOf(
                "wss://public-1.spool.getknit.app@evil.example/spool/v1",
                "wss://user:pass@evil.example/spool/v1",
                "wss://evil.example\\@public-1.spool.getknit.app/spool/v1",
                "wss://evil.example:443\\@public-1.spool.getknit.app/spool/v1",
                "wss://evil.example#@public-1.spool.getknit.app/spool/v1",
                "wss://relay.example.org/spool/v1#fragment",
                "wss://relay.example.org/spool/v1?k=a\\b",
                "wss://public-1.spool.getknit.app%2eevil.example/spool/v1",
                "wss://p\u0443blic-1.spool.getknit.app/spool/v1",
                "wss://\u202Eelpmaxe.live/spool/v1",
                "wss://public-1..spool.getknit.app/spool/v1",
                "wss://public-1.spool.getknit.app./spool/v1",
                "wss://relay.example.org:/spool/v1",
                "wss://relay.example.org:0/spool/v1",
                "wss://relay.example.org:0443/spool/v1",
                "wss://relay.example.org:65536/spool/v1",
                // The resolver's inet_aton reads these as 8.0.0.8, 192.168.1.1 and 127.0.0.1.
                "wss://010.0.0.010/spool/v1",
                "wss://3232235777/spool/v1",
                "wss://0x7f.1/spool/v1",
            )
        for (bad in refused) {
            assertEquals(bad, RelayInvite.Reason.BAD_URL, invalid(link(mapOf("v" to 1, "u" to bad))))
        }
    }

    @Test
    fun everyShapeAnHonestRelayTakesStillParses() {
        val kept =
            listOf(
                "wss://relay.example.org:9470/spool/v1",
                "wss://10.0.2.2:9470/spool/v1",
                "wss://[::1]:9470/spool/v1",
                "WSS://Relay.Example.ORG/spool/v1",
                "wss://relay.example.org/spool/v1?k=Ab-_c=d",
                "wss://relay.example.org?k=tok",
                "wss://relay_1.example.org",
                "wss://relay.example.org:65535/spool/v1",
            )
        for (good in kept) {
            assertEquals(good, good, parsed(link(mapOf("v" to 1, "u" to good))).url)
        }
    }

    @Test
    fun theTicketInviteCarriesItsIssuerAndKeyAndNoRoom() {
        val compact = EXPECTED.getValue("ticketInvite")
        for (form in listOf(RelayInvite.url(compact), RelayInvite.schemeUrl(compact))) {
            val invite = parsed(form)
            assertEquals(TICKET_URL, invite.url)
            assertEquals(ISSUER, invite.issuer)
            assertEquals(KEY, invite.key)
            assertNull(invite.secret)
            assertNull(invite.name)
        }
    }

    @Test
    fun theKeyIsTheFixtureBytesSpelledAsACustomerKey() {
        // `kak1_` + unpadded base64url of fixture(32, 20), the contract's input, and the coordinator's own pattern.
        val fixture = ByteArray(32) { ((it * 7 + 20) and 0xFF).toByte() }
        assertEquals(CustomerKey.PREFIX + b64(fixture), KEY)
        assertTrue(CustomerKey.isWellFormed(KEY))
    }

    @Test
    fun theExistingVectorsStillDecodeWithNoKey() {
        for (name in listOf("fullInvite", "bareInvite")) {
            val invite = parsed(RelayInvite.url(EXPECTED.getValue(name)))
            assertNull(name, invite.issuer)
            assertNull(name, invite.key)
        }
    }

    @Test
    fun anIssuerAndAKeyComeTogetherOrTheInviteIsRefused() {
        assertEquals(RelayInvite.Reason.BAD_KEY, invalid(link(mapOf("v" to 1, "u" to TICKET_URL, "i" to ISSUER))))
        assertEquals(RelayInvite.Reason.BAD_ISSUER, invalid(link(mapOf("v" to 1, "u" to TICKET_URL, "k" to KEY))))
    }

    @Test
    fun aKeyThatIsNotACustomerKeysShapeRefusesTheInvite() {
        val refused =
            listOf(
                "",
                "kak1_",
                KEY.dropLast(1),
                KEY + "A",
                KEY.replaceFirst("kak1_", "kak2_"),
                KEY.dropLast(1) + "=",
                KEY.dropLast(1) + "+",
            )
        for (bad in refused) {
            assertEquals(bad, RelayInvite.Reason.BAD_KEY, invalid(link(mapOf("v" to 1, "u" to TICKET_URL, "i" to ISSUER, "k" to bad))))
        }
    }

    @Test
    fun anIssuerMustBeABareOrigin() {
        val refused =
            listOf(
                "https://anywhere.example.org/",
                "https://anywhere.example.org/api",
                "https://anywhere.example.org?x=1",
                "https://anywhere.example.org#f",
                "https://user@anywhere.example.org",
                "HTTPS://anywhere.example.org",
                "https://Anywhere.example.org",
                "https://anywhere.example.org:0",
                "https://anywhere.example.org:65536",
                "https://anywhere.example.org:080",
                "wss://anywhere.example.org",
                "https://",
                "https://anywhere .example.org",
                "https://" + "a".repeat(IssuerOrigin.MAX_CHARS),
            )
        for (bad in refused) {
            assertEquals(bad, RelayInvite.Reason.BAD_ISSUER, invalid(link(mapOf("v" to 1, "u" to TICKET_URL, "i" to bad, "k" to KEY))))
        }
        for (good in listOf("https://anywhere.example.org:8443", "https://10.0.2.2", "https://[::1]:3000", "https://localhost")) {
            assertEquals(good, good, parsed(link(mapOf("v" to 1, "u" to TICKET_URL, "i" to good, "k" to KEY))).issuer)
        }
    }

    @Test
    fun aCleartextIssuerIsRefusedUnlessTheBuildAllowsIt() {
        val local = link(mapOf("v" to 1, "u" to TICKET_URL, "i" to "http://127.0.0.1:3000", "k" to KEY))
        assertEquals(RelayInvite.Reason.BAD_ISSUER, invalid(local))
        assertEquals("http://127.0.0.1:3000", (RelayInvite.parse(local, allowCleartext = true) as RelayInvite.Parsed.Invite).issuer)
    }

    @Test
    fun aCleartextRelayIsRefusedUnlessTheBuildAllowsIt() {
        val link = RelayInvite.url(RelayInvite.mint("ws://lab.spool/spool/v1"))
        assertEquals(RelayInvite.Reason.BAD_URL, invalid(link))
        assertEquals("ws://lab.spool/spool/v1", (RelayInvite.parse(link, allowCleartext = true) as RelayInvite.Parsed.Invite).url)
    }

    @Test
    fun anInviteIsNeverACardAndACardIsNeverAnInvite() {
        val link = RelayInvite.url(fullInvite())
        assertTrue(RelayInvite.looksLikeInvite(link))
        assertTrue(RelayInvite.looksLikeInvite(RelayInvite.schemeUrl(fullInvite())))
        assertFalse(ContactCard.looksLikeCard(link))
        assertFalse(ContactCard.looksLikeCard(RelayInvite.schemeUrl(fullInvite())))
        val cardShaped = ContactCard.url("A".repeat(240))
        assertTrue(ContactCard.looksLikeCard(cardShaped))
        assertFalse(RelayInvite.looksLikeInvite(cardShaped))
        assertFalse(RelayInvite.looksLikeInvite(ContactCard.schemeUrl("A".repeat(240))))
        assertFalse(RelayInvite.looksLikeInvite("just some text"))
        assertFalse(RelayInvite.looksLikeInvite(RelayInvite.SCHEME_PREFIX))
    }

    @Test
    fun theParsedInviteNeverPrintsItsCredentials() {
        val shown = parsed(RelayInvite.url(fullInvite())).toString()
        assertFalse(shown.contains("fixture-token"))
        assertFalse(shown.contains(Base64.getUrlEncoder().withoutPadding().encodeToString(secret)))
        assertTrue(shown.contains("home.example.org"))
        val keyed = parsed(RelayInvite.url(ticketInvite())).toString()
        assertFalse(keyed.contains(KEY.removePrefix(CustomerKey.PREFIX)))
        assertFalse(keyed.contains("fixture-token"))
    }

    @Test
    fun parseNeverThrowsOnArbitraryInput() {
        val random = Random(42)
        val compact = fullInvite()
        val raw = Base64.getUrlDecoder().decode(compact)
        repeat(500) {
            val junk = ByteArray(random.nextInt(600)).also(random::nextBytes)
            RelayInvite.parse(RelayInvite.url(Base64.getUrlEncoder().withoutPadding().encodeToString(junk)), false)
            RelayInvite.parse(RelayInvite.SCHEME_PREFIX + String(junk, Charsets.ISO_8859_1), false)
        }
        for (len in 0 until raw.size) {
            RelayInvite.parse(RelayInvite.url(Base64.getUrlEncoder().withoutPadding().encodeToString(raw.copyOf(len))), false)
            RelayInvite.parse(RelayInvite.url(compact.take(len)), false)
        }
        RelayInvite.parse(RelayInvite.URL_PREFIX, false)
        RelayInvite.parse(RelayInvite.SCHEME_PREFIX + "!!!", false)
    }

    private fun parsed(text: String): RelayInvite.Parsed.Invite =
        RelayInvite.parse(text, allowCleartext = false) as RelayInvite.Parsed.Invite

    private fun invalid(text: String): RelayInvite.Reason =
        (RelayInvite.parse(text, allowCleartext = false) as RelayInvite.Parsed.Invalid).reason

    private fun b64(bytes: ByteArray): String = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)

    private fun link(fields: Map<String, Any>): String = RelayInvite.url(b64(cbor(fields)))

    /** A hand-rolled definite-length CBOR map of text keys → int / text / bytes, for the malformed-body cases. */
    private fun cbor(fields: Map<String, Any>): ByteArray {
        val out = mutableListOf<Byte>()

        fun head(
            major: Int,
            n: Int,
        ) {
            when {
                n < 24 -> {
                    out += ((major shl 5) or n).toByte()
                }

                n < 256 -> {
                    out += ((major shl 5) or 24).toByte()
                    out += n.toByte()
                }

                else -> {
                    out += ((major shl 5) or 25).toByte()
                    out += (n shr 8).toByte()
                    out += n.toByte()
                }
            }
        }
        head(5, fields.size)
        for ((key, value) in fields) {
            head(3, key.length)
            out += key.toByteArray().toList()
            when (value) {
                is Int -> {
                    head(0, value)
                }

                is String -> {
                    val bytes = value.toByteArray()
                    head(3, bytes.size)
                    out += bytes.toList()
                }

                is ByteArray -> {
                    head(2, value.size)
                    out += value.toList()
                }

                else -> {
                    error("unsupported $value")
                }
            }
        }
        return out.toByteArray()
    }

    private companion object {
        const val PRIVATE_URL = "wss://home.example.org/spool/v1?k=fixture-token"
        const val PUBLIC_URL = "wss://lax.spool.getknit.app/spool/v1"
        const val PINNED_TEXT_INVITE = "knit-commons:v1:ChEYHyYtNDtCSVBXXmVsc3qBiI-WnaSrsrnAx87V3OM"
        const val TICKET_URL = "wss://lab.example.org/spool/v1?k=fixture-token"
        const val ISSUER = "https://anywhere.example.org"

        /** `kak1_` + unpadded base64url of fixture(32, 20); [theKeyIsTheFixtureBytesSpelledAsACustomerKey] re-derives it. */
        const val KEY = "kak1_FBsiKTA3PkVMU1phaG92fYSLkpmgp661vMPK0djf5u0"

        val EXPECTED =
            mapOf(
                "fullInvite" to
                    "pGF2AWF1eC93c3M6Ly9ob21lLmV4YW1wbGUub3JnL3Nwb29sL3YxP2s9Zml4dHVyZS10b2tlbmFjWCAK" +
                    "ERgfJi00O0JJUFdeZWxzeoGIj5adpKuyucDHztXc42FuZEhvbWU",
                "bareInvite" to "omF2AWF1eCR3c3M6Ly9sYXguc3Bvb2wuZ2V0a25pdC5hcHAvc3Bvb2wvdjE",
                // ADR 2026-10.3sk7: u, i and k, no c, no n — the coordinator's relay-invite.test.ts copies this row.
                "ticketInvite" to
                    "pGF2AWF1eC53c3M6Ly9sYWIuZXhhbXBsZS5vcmcvc3Bvb2wvdjE_az1maXh0dXJlLXRva2VuYWl4HGh0dHBzOi8vYW55d2hlcmUu" +
                    "ZXhhbXBsZS5vcmdha3gwa2FrMV9GQnNpS1RBM1BrVk1VMXBoYUc5MmZZU0xrcG1ncDY2MXZNUEswZGpmNXUw",
            )
    }
}
