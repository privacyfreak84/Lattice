package org.lattice.screenshot

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.review.RateReviewDialogPreview

// Screenshot tests over the previews in `ui.review`.

@PreviewTest
@ComponentShots
@Composable
fun RateReviewDialog() = RateReviewDialogPreview()
