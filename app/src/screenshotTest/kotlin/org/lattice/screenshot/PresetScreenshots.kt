package org.lattice.screenshot

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.preset.PresetChoicesPreview
import org.lattice.ui.preset.StartingPointScreenPreview
import org.lattice.ui.preset.StartingPointSwitchDialogPreview

// Screenshot tests over the previews in `ui.preset`.

@PreviewTest
@ComponentShots
@Composable
fun PresetChoices() = PresetChoicesPreview()

@PreviewTest
@ScreenShots
@Composable
fun StartingPointScreen() = StartingPointScreenPreview()

@PreviewTest
@ScreenShots
@Composable
fun StartingPointSwitchDialog() = StartingPointSwitchDialogPreview()
