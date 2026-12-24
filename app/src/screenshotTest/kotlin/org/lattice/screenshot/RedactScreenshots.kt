package org.lattice.screenshot

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.redact.RedactReviewLookingPreview
import org.lattice.ui.redact.RedactReviewPreview
import org.lattice.ui.redact.RedactReviewUnavailablePreview

// Screenshot tests over the previews in `ui.redact`.

@PreviewTest
@ScreenShots
@Composable
fun RedactReview() = RedactReviewPreview()

@PreviewTest
@ScreenShots
@Composable
fun RedactReviewLooking() = RedactReviewLookingPreview()

@PreviewTest
@ScreenShots
@Composable
fun RedactReviewUnavailable() = RedactReviewUnavailablePreview()
