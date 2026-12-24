// Each seam returns a constant here because it is a stand-in for src/debug's function of the same signature.
@file:Suppress("FunctionOnlyReturningConstant")

package org.lattice.di

import org.koin.core.Koin
import org.lattice.call.CallMedia
import org.lattice.call.CallSignals
import org.lattice.mesh.MeshTransport
import org.lattice.mesh.lora.BoardDirectory
import org.lattice.mesh.lora.LoraPlaneStatus

/**
 * Release-variant demo wiring — no-ops. Demo-screenshot mode is a debug-only affordance, so the seeder,
 * the no-op `DemoTransport` and the fake LoRa board are not compiled into release (they live in
 * `src/debug`). `src/main` calls these seams; the debug variant supplies the real implementations.
 */
fun demoTransportOrNull(): MeshTransport? = null

internal fun demoLoraPlaneOrNull(): LoraPlaneStatus? = null

internal fun demoBoardDirectoryOrNull(): BoardDirectory? = null

fun demoCallSignalsOrNull(): CallSignals? = null

fun demoCallMediaOrNull(): CallMedia? = null

fun demoTalkSendOrNull(): (suspend (String, ByteArray, Boolean, Boolean) -> Int?)? = null

@Suppress("UNUSED_PARAMETER")
fun demoSceneRequested(scene: String?) {
    // No-op: the trailer director is a debug-only affordance (see the debug variant's DemoWiring).
}

@Suppress("UNUSED_PARAMETER")
fun seedDemoIfEnabled(koin: Koin) {
    // No-op: demo seeding is a debug-only affordance (see the debug variant's DemoWiring).
}

@Suppress("UNUSED_PARAMETER")
fun startDemoDirectorIfEnabled(koin: Koin) {
    // No-op: the trailer director is a debug-only affordance (see the debug variant's DemoWiring).
}
