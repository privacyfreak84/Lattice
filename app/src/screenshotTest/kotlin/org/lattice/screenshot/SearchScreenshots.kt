package org.lattice.screenshot

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.search.SearchScreenIdlePreview
import org.lattice.ui.search.SearchScreenInChatPreview
import org.lattice.ui.search.SearchScreenNoResultsPreview
import org.lattice.ui.search.SearchScreenResultsPreview

// Screenshot tests over the previews in `ui.search`.

@PreviewTest
@ScreenShots
@Composable
fun SearchScreenIdle() = SearchScreenIdlePreview()

@PreviewTest
@ScreenShots
@Composable
fun SearchScreenResults() = SearchScreenResultsPreview()

@PreviewTest
@ScreenShots
@Composable
fun SearchScreenInChat() = SearchScreenInChatPreview()

@PreviewTest
@ScreenShots
@Composable
fun SearchScreenNoResults() = SearchScreenNoResultsPreview()
