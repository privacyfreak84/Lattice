package org.lattice.screenshot

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.requests.MessageRequestsScreenContentAddedYouPreview
import org.lattice.ui.requests.MessageRequestsScreenContentEmptyPreview
import org.lattice.ui.requests.MessageRequestsScreenContentPreview

// Screenshot tests over the previews in `ui.requests`.

@PreviewTest
@ScreenShots
@Composable
fun MessageRequestsScreenContent() = MessageRequestsScreenContentPreview()

@PreviewTest
@ScreenShots
@Composable
fun MessageRequestsScreenContentAddedYou() = MessageRequestsScreenContentAddedYouPreview()

@PreviewTest
@ScreenShots
@Composable
fun MessageRequestsScreenContentEmpty() = MessageRequestsScreenContentEmptyPreview()
