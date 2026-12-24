package org.lattice.privacy

import org.json.JSONArray
import org.json.JSONObject
import org.lattice.data.forward.ForwardIndexRow

/**
 * How big the frames custody holds are, by type, and what padding them to a fixed cell would cost: the evidence for the
 * cell size (`docs/ANTI_TRACKING_ROADMAP.md`, D3 and Phase 0's census). Read off the store, so nothing is counted in the
 * shipped code; a phone's custody is its last days of real traffic, so a reading now and then over a week is the census.
 */
internal object SizeCensus {
    /** The cell sizes D3 weighs. */
    val CELLS = listOf(512, 1024, 2048)

    /**
     * What a cell spends before it carries anything: the link-visible header the roadmap's section 6.4 lays out (52 bytes),
     * an AEAD tag (16) and the sealed sender, counter, type and time inside (40). A hypothesis until the format is fixed.
     */
    const val CELL_OVERHEAD = 108

    private const val PERCENT = 100
    private val PERCENTILES = listOf(50, 90, 99, 100)

    fun of(rows: List<ForwardIndexRow>): JSONObject {
        val sizes = rows.groupBy({ it.type }, { it.signedBytes + it.sigBytes })
        val types = JSONObject()
        sizes.toSortedMap().forEach { (type, bytes) -> types.put(type, line(bytes)) }
        return JSONObject().put("types", types).put("all", line(sizes.values.flatten()))
    }

    private fun line(bytes: List<Int>): JSONObject {
        val sorted = bytes.sorted()
        val out = JSONObject().put("frames", sorted.size).put("bytes", sorted.sumOf(Int::toLong))
        if (sorted.isEmpty()) return out
        PERCENTILES.forEach { p -> out.put("p$p", sorted[(sorted.size * p + PERCENT - 1) / PERCENT - 1]) }
        val cells = JSONArray()
        CELLS.forEach { cell ->
            val count = sorted.sumOf { cellsFor(it, cell).toLong() }
            cells.put(
                JSONObject()
                    .put("cell", cell)
                    .put("cells", count)
                    .put("airedPercent", count * cell * PERCENT / sorted.sumOf(Int::toLong)),
            )
        }
        return out.put("padded", cells)
    }

    /** Cells of [cell] bytes a frame of [bytes] takes. */
    fun cellsFor(
        bytes: Int,
        cell: Int,
    ): Int {
        val room = cell - CELL_OVERHEAD
        return maxOf(1, (bytes + room - 1) / room)
    }
}
