package org.lattice.screenshot

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.devview.EventConsoleScreenEmptyPreview
import org.lattice.ui.devview.EventConsoleScreenPreview
import org.lattice.ui.devview.MeshHudOpenPreview
import org.lattice.ui.devview.MeshHudPreview
import org.lattice.ui.devview.MessageInspectSectionAttachmentPreview
import org.lattice.ui.devview.MessageInspectSectionPreview

// Screenshot tests over the previews in `ui.devview`.

@PreviewTest
@ScreenShots
@Composable
fun EventConsoleScreen() = EventConsoleScreenPreview()

@PreviewTest
@ScreenShots
@Composable
fun EventConsoleScreenEmpty() = EventConsoleScreenEmptyPreview()

@PreviewTest
@ComponentShots
@Composable
fun MeshHud() = MeshHudPreview()

@PreviewTest
@ComponentShots
@Composable
fun MeshHudOpen() = MeshHudOpenPreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageInspectSection() = MessageInspectSectionPreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageInspectSectionAttachment() = MessageInspectSectionAttachmentPreview()
