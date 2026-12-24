package org.lattice.screenshot

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.yourmesh.YourMeshScreenFreshPreview
import org.lattice.ui.yourmesh.YourMeshScreenPopulatedPreview
import org.lattice.ui.yourmesh.YourMeshScreenRadiosOffPreview

// Screenshot tests over the previews in `ui.yourmesh`.

@PreviewTest
@ScreenShots
@Composable
fun YourMeshScreenPopulated() = YourMeshScreenPopulatedPreview()

@PreviewTest
@ScreenShots
@Composable
fun YourMeshScreenFresh() = YourMeshScreenFreshPreview()

@PreviewTest
@ScreenShots
@Composable
fun YourMeshScreenRadiosOff() = YourMeshScreenRadiosOffPreview()
