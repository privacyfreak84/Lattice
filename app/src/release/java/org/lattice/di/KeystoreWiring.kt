package org.lattice.di

import android.content.Context
import org.lattice.data.crypto.AndroidKeystoreCipher
import org.lattice.data.crypto.KeystoreCipher

/** Release-variant Keystore wiring: the real Keystore, nothing injected (the debug variant can fail it on cue). */
@Suppress("UNUSED_PARAMETER")
fun keystoreCipher(context: Context): KeystoreCipher = AndroidKeystoreCipher
