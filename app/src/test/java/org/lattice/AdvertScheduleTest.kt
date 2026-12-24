package org.lattice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.lattice.mesh.bluetooth.AdvertSchedule
import org.lattice.mesh.bluetooth.AdvertSchedule.Pace
import org.lattice.mesh.bluetooth.AdvertSchedule.Role
import org.lattice.mesh.crypto.BlindTag
import kotlin.random.Random

class AdvertScheduleTest {
    private val config = AdvertSchedule.Config()

    private fun schedule(
        seed: Int,
        beaconShare: Double = 0.5,
    ) = AdvertSchedule(Random(seed), config.copy(beaconShare = beaconShare))

    @Test
    fun aRoleHoldsForItsSlotAndIsDrawnAgainForTheNext() {
        val schedule = schedule(seed = 1)
        val roles =
            (0L until 200L).map { slot ->
                val start = slot * BlindTag.SLOT_MS
                val role = schedule.role(start)
                assertEquals(role, schedule.role(start + BlindTag.SLOT_MS - 1))
                assertEquals("a clock set back inside the slot", role, schedule.role(start + 5))
                role
            }
        assertEquals("a role never changed", setOf(Role.BEACON, Role.SEEKER), roles.toSet())
    }

    @Test
    fun theShareOfBeaconsAndTheMeetingsAreTheConfiguredOnes() {
        for (share in listOf(0.25, 0.5, 0.75)) {
            val (a, b) = schedule(seed = 2, share) to schedule(seed = 3, share)
            val slots = (0L until 20_000L).map { a.role(it * BlindTag.SLOT_MS) to b.role(it * BlindTag.SLOT_MS) }
            assertEquals(share, slots.count { it.first == Role.BEACON } / slots.size.toDouble(), 0.02)
            val met = slots.count { it.first == Role.BEACON || it.second == Role.BEACON } / slots.size.toDouble()
            assertEquals(AdvertSchedule.meetChance(share), met, 0.02)
        }
        assertEquals(0.75, AdvertSchedule.meetChance(0.5), 1e-9)
    }

    @Test
    fun theEndsOfTheShareAreAlwaysAndNever() {
        val slots = (0L until 500L).map { it * BlindTag.SLOT_MS }
        val (always, never) = schedule(seed = 4, beaconShare = 1.0) to schedule(seed = 4, beaconShare = 0.0)
        assertTrue(slots.all { always.role(it) == Role.BEACON })
        assertTrue(slots.all { never.role(it) == Role.SEEKER })
    }

    @Test
    fun aBurstStaysInsideItsShape() {
        val schedule = schedule(seed = 5)
        for ((pace, silence) in listOf(Pace.ACTIVE to config.activeSilence, Pace.IDLE to config.idleSilence)) {
            val bursts = List(5_000) { schedule.burst(pace) }
            for (burst in bursts) {
                assertEquals(config.burstAdverts, burst.offsetsMs.size)
                assertEquals(0L, burst.offsetsMs.first())
                assertTrue(burst.offsetsMs.zipWithNext { a, b -> b - a }.all { it in config.advertGapMs })
                assertTrue(burst.silenceMs in silence.minMs..silence.maxMs)
            }
            assertTrue("the silences are a rhythm", bursts.map { it.silenceMs }.toSet().size > 1_000)
        }
    }

    /** The point of the class: the roadmap's gate is 60 % fewer idle adverts than one a second, before roles halve it again. */
    @Test
    fun anIdleBeaconAirsFarLessThanOneAdvertASecond() {
        val schedule = schedule(seed = 6)
        var at = 0L
        var adverts = 0
        while (at < HOUR_MS) {
            val burst = schedule.burst(Pace.IDLE)
            adverts += burst.offsetsMs.size
            at += burst.offsetsMs.last() + burst.silenceMs
        }
        assertTrue("$adverts adverts in an hour", adverts < 0.4 * HOUR_MS / 1_000)
    }

    @Test
    fun twoPhonesDrawApart() {
        val (a, b) = schedule(seed = 7) to schedule(seed = 8)
        assertNotEquals((0L until 64L).map { a.role(it * BlindTag.SLOT_MS) }, (0L until 64L).map { b.role(it * BlindTag.SLOT_MS) })
        assertNotEquals(a.burst(Pace.IDLE), b.burst(Pace.IDLE))
    }

    private companion object {
        const val HOUR_MS = 3_600_000L
    }
}
