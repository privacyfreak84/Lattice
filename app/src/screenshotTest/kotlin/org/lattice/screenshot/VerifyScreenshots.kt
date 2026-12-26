package org.lattice.screenshot

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.verify.EncryptionSectionStandalonePreview
import org.lattice.ui.verify.EncryptionSectionUnverifiedPreview
import org.lattice.ui.verify.EncryptionSectionVerifiedPreview

// Screenshot tests over the previews in `ui.verify`.

@PreviewTest
@ComponentShots
@Composable
fun EncryptionSectionVerified() = EncryptionSectionVerifiedPreview()

@PreviewTest
@ComponentShots
@Composable
fun EncryptionSectionUnverified() = EncryptionSectionUnverifiedPreview()

@PreviewTest
@ComponentShots
@Composable
fun EncryptionSectionStandalone() = EncryptionSectionStandalonePreview()
