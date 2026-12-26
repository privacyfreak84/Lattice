package org.lattice.mesh.sim

import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.lattice.mesh.lab.MeshLab
import org.robolectric.RobolectricTestRunner
import kotlin.random.Random

/** [OriginInference] over crossings written by hand, then over a small outing's, then (when asked) over a crowd's. */
@RunWith(RobolectricTestRunner::class)
class OriginSpiesTest {
    private var lab: MeshLab? = null

    @After
    fun tearDown() {
        lab?.close()
    }

    @Test
    fun aSpyLinkedToTheAuthorNamesItAndOneFurtherAwayNamesTheRelay() {
        // a wrote f1; its neighbour b relayed it to c.
        val flood = listOf(crossing("f1", "a", "a", "b", at = 1, hops = 0), crossing("f1", "a", "b", "c", at = 2, hops = 1))
        val near = OriginInference.of(flood, spies = setOf("b"), people = 4)
        assertEquals(1.0, near.byFirst, 0.0)
        assertEquals(1.0, near.byHops, 0.0)
        val far = OriginInference.of(flood, spies = setOf("c"), people = 4)
        assertEquals("the relay is not the author", 0.0, far.byFirst, 0.0)
        assertEquals(0.0, far.byHops, 0.0)
        assertEquals(1.0 / 3, far.chance, 1e-9)
    }

    @Test
    fun spiesPoolWhatTheyHearAndTheFirstCopyDecides() {
        val flood =
            listOf(
                crossing("f1", "a", "b", "s1", at = 5, hops = 1),
                crossing("f1", "a", "a", "s2", at = 3, hops = 0),
            )
        assertEquals(1.0, OriginInference.of(flood, setOf("s1", "s2"), people = 5).byFirst, 0.0)
        assertEquals(0.0, OriginInference.of(flood, setOf("s1"), people = 5).byFirst, 0.0)
    }

    @Test
    fun aSpysOwnFramesAndWhatSpiesPassEachOtherProveNothing() {
        val flood =
            listOf(
                crossing("own", "s1", "s1", "s2", at = 1, hops = 0),
                crossing("f1", "a", "s1", "s2", at = 2, hops = 1),
            )
        val result = OriginInference.of(flood, setOf("s1", "s2"), people = 5)
        assertEquals("the spy's own frame is counted", 1, result.frames)
        assertEquals(0, result.seen)
    }

    /** Six walkers in one another's range on modelled links: the tap hears the outing, and handing over first gives authors away. */
    @Test
    fun anOutingsCrossingsAreHeardAndTheFirstHandOverBeatsAGuess() =
        runBlocking {
            val (report, crossings, people) =
                play(
                    SimScenario(
                        seed = 1,
                        walkers = 6,
                        durationMs = 8_000,
                        fieldM = 5.0,
                        dmMeanMs = 1_000,
                        roomMeanMs = 1_000,
                        radio = BleRadio.NAME,
                    ),
                )
            assertTrue("no frame crossed a link:\n${report.text}", crossings.isNotEmpty())
            assertEquals(
                "a crossing from or to nobody in the field",
                emptySet<String>(),
                crossings.flatMap { listOf(it.from, it.to) }.toSet() - people,
            )
            val one = OriginInference.averaged(crossings, people, count = 1, Random(1))
            assertTrue("one spy did no better than a guess: $one", one.byFirst > one.chance)
        }

    /** `-Pknit.meshSim=<seed>` with the simulator's other properties: the crowd's own numbers, printed and kept beside its report. */
    @Test
    fun aCrowdsAuthorsAsSpiesSeeThem() =
        runBlocking {
            assumeTrue("runs only when asked: -P${SimProperties.SEED}=<seed>", System.getProperty(SimProperties.SEED) != null)
            val (seed, walkers, minutes) = Triple(SimProperties.seed(), SimProperties.walkers(), SimProperties.minutes())
            val scenario = SimProperties.scenario(seed, walkers, minutes).copy(radio = BleRadio.NAME, gather = false)
            val (report, crossings, people) = play(scenario)
            val summary = SimSummary().apply { putAll(scenario.summaryValues()) }
            val lines =
                SPY_SHARES.map { percent ->
                    val count = maxOf(1, walkers * percent / 100)
                    val found = OriginInference.averaged(crossings, people, count, Random(seed))
                    summary.putAll(found.summaryValues("$percent"))
                    "$percent % of the crowd: $found"
                }
            val text = (listOf("origin inference over ${crossings.size} crossings, $scenario") + lines + summary.lines()).joinToString("\n")
            println(text)
            freshReport(SimProperties.out(), "origins-s$seed-w$walkers-m$minutes${SimProperties.tag()}").writeText(text + "\n")
            assertTrue("the crowd said nothing:\n${report.text}", crossings.isNotEmpty())
        }

    private suspend fun play(scenario: SimScenario): Triple<SimReport, List<Crossing>, List<String>> {
        val lab = MeshLab().also { lab = it }
        var spies: OriginSpies? = null
        lateinit var sim: MeshSim
        // The outing's first word is that its nodes have booted, said before anyone walks: where the spies come in.
        sim = MeshSim(lab, scenario) { if (spies == null) spies = OriginSpies(sim.nodes) }
        val report = sim.play()
        val heard = checkNotNull(spies) { "the outing never said its nodes were up" }.apply { close() }
        return Triple(report, heard.crossings, sim.nodes.map { it.nodeId })
    }

    private fun crossing(
        frame: String,
        author: String,
        from: String,
        to: String,
        at: Long,
        hops: Int,
    ) = Crossing(frame, author, from, to, at, hops)

    private companion object {
        /** The shares of the crowd that collude, as the roadmap's Phase 6 gate names them, and one participant alone below them. */
        val SPY_SHARES = listOf(1, 10, 20)
    }
}
