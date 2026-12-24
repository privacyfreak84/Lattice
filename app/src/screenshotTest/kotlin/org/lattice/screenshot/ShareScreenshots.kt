package org.lattice.screenshot

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.share.ShareTargetScreenPreview

// Screenshot tests over the previews in `ui.share`.

@PreviewTest
@ScreenShots
@Composable
fun ShareTargetScreen() = ShareTargetScreenPreview()
