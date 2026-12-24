package org.lattice.screenshot

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.StorageUnavailableScreenPreview

// Screenshot tests over the previews in `ui`.

@PreviewTest
@ScreenShots
@Composable
fun StorageUnavailableScreen() = StorageUnavailableScreenPreview()
