package org.lattice.debug

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import org.json.JSONArray
import org.json.JSONObject
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.lattice.data.forward.ForwardDao
import org.lattice.privacy.ObserverTap
import org.lattice.privacy.SightingLog
import org.lattice.privacy.SizeCensus

/**
 * `…debug.OBSERVE`: this phone as an attacker's scanner ([ObserverTap]), for the anti-tracking program's measurements
 * (`docs/ANTI_TRACKING_ROADMAP.md`, Phase 0). Pause the mesh on it first; the phones being measured are the other ones.
 *
 * - `state` (the default): whether it listens, the sightings kept per radio, the log's size and any radio fault.
 * - `start`: a new log, over any earlier one. `stop`: stops listening and keeps the log.
 * - `clear`: stops and deletes the log.
 * - `sizes`: apart from the radio, how big the frames in this phone's custody are ([SizeCensus]).
 *
 * Pull the log with `adb exec-out run-as org.lattice cat cache/observer/sightings.csv`, then
 * `scripts/privacy/linkability.py`. It names the people whose phones were in range, by node id: delete it when done.
 */
internal object ObserveBridge : KoinComponent {
    private var log: SightingLog? = null

    @SuppressLint("StaticFieldLeak") // holds the application context only, for as long as the process lives
    private var tap: ObserverTap? = null

    suspend fun handle(
        context: Context,
        intent: Intent,
    ): JSONObject {
        val op = intent.getStringExtra("op") ?: "state"
        if (op != "sizes") return listen(context, op)
        val rows = get<ForwardDao>().liveIndex(System.currentTimeMillis())
        return JSONObject().put("status", "ok").put("message", "custody sizes").put("sizes", SizeCensus.of(rows))
    }

    @Synchronized
    private fun listen(
        context: Context,
        op: String,
    ): JSONObject {
        val log = log ?: SightingLog(ObserverTap.file(context)).also { log = it }
        val tap = tap ?: ObserverTap(context.applicationContext, log).also { tap = it }
        when (op) {
            "state" -> {}

            "start" -> {
                tap.start()
            }

            "stop" -> {
                tap.stop()
            }

            "clear" -> {
                tap.stop()
                log.delete()
            }

            else -> {
                return JSONObject().put("status", "error").put("message", "unknown op: $op (state|start|stop|clear|sizes)")
            }
        }
        return JSONObject()
            .put("status", "ok")
            .put("message", "observer $op")
            .put("listening", tap.listening)
            .put("sightings", JSONObject(log.kept.toMap()))
            .put("refused", log.refused)
            .put("bytes", log.bytes)
            .put("faults", JSONArray(tap.faults.toList()))
            .put("pull", "adb exec-out run-as ${context.packageName} cat cache/observer/sightings.csv")
    }
}
