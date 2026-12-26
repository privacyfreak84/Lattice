package org.lattice.screenshot

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.commons.CommonsDetailsScreenPreview
import org.lattice.ui.commons.CommonsDetailsStalePreview

// Screenshot tests over the previews in `ui.commons`.

@PreviewTest
@ScreenShots
@Composable
fun CommonsDetailsScreen() = CommonsDetailsScreenPreview()

@PreviewTest
@ScreenShots
@Composable
fun CommonsDetailsStale() = CommonsDetailsStalePreview()
