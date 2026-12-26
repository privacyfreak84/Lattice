package org.lattice.screenshot

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.media.ChatMediaScreenEmptyPreview
import org.lattice.ui.media.ChatMediaScreenFilesPreview
import org.lattice.ui.media.ChatMediaScreenLinksPreview
import org.lattice.ui.media.ChatMediaScreenMediaPreview

// Screenshot tests over the previews in `ui.media`.

@PreviewTest
@ScreenShots
@Composable
fun ChatMediaScreenMedia() = ChatMediaScreenMediaPreview()

@PreviewTest
@ScreenShots
@Composable
fun ChatMediaScreenFiles() = ChatMediaScreenFilesPreview()

@PreviewTest
@ScreenShots
@Composable
fun ChatMediaScreenLinks() = ChatMediaScreenLinksPreview()

@PreviewTest
@ScreenShots
@Composable
fun ChatMediaScreenEmpty() = ChatMediaScreenEmptyPreview()
