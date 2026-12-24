package org.lattice.screenshot

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.camera.CameraDeniedFamilyLinkPreview
import org.lattice.ui.camera.CameraDeniedPreview
import org.lattice.ui.camera.CameraUnavailablePreview

// Screenshot tests over the previews in `ui.camera`.

@PreviewTest
@ComponentShots
@Composable
fun CameraDenied() = CameraDeniedPreview()

@PreviewTest
@ComponentShots
@Composable
fun CameraDeniedFamilyLink() = CameraDeniedFamilyLinkPreview()

@PreviewTest
@ComponentShots
@Composable
fun CameraUnavailable() = CameraUnavailablePreview()
