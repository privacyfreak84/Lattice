package org.lattice.di

import android.content.Context
import org.lattice.data.changes.DataChangeSink
import org.lattice.usbcontrol.UsbControlServer

/**
 * Debug-variant change wiring: the repositories report what they wrote to the USB control's change log, which keeps
 * it only while USB control is switched on (`usbcontrol/ChangeLog`). `src/release` wires nobody.
 */
fun dataChangeSink(context: Context): DataChangeSink = UsbControlServer.changeSink(context)
