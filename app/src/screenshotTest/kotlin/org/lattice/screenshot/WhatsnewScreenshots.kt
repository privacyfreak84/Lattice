package org.lattice.screenshot

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.whatsnew.WhatsNewCardPreview
import org.lattice.ui.whatsnew.WhatsNewScreenPreview

// Screenshot tests over the previews in `ui.whatsnew`.

@PreviewTest
@ComponentShots
@Composable
fun WhatsNewCard() = WhatsNewCardPreview()

@PreviewTest
@ComponentShots
@Composable
fun WhatsNewScreen() = WhatsNewScreenPreview()
