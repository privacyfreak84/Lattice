package org.lattice.screenshot

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.update.UpdateHintLinePreview
import org.lattice.ui.update.UpdateHintLineWaitingPreview
import org.lattice.ui.update.UpdateRequestCardOutcomesPreview
import org.lattice.ui.update.UpdateRequestCardPreview
import org.lattice.ui.update.UpdateRequestCardSendingPreview

// Screenshot tests over the previews in `ui.update`.

@PreviewTest
@ComponentShots
@Composable
fun UpdateHintLine() = UpdateHintLinePreview()

@PreviewTest
@ComponentShots
@Composable
fun UpdateHintLineWaiting() = UpdateHintLineWaitingPreview()

@PreviewTest
@ComponentShots
@Composable
fun UpdateRequestCard() = UpdateRequestCardPreview()

@PreviewTest
@ComponentShots
@Composable
fun UpdateRequestCardOutcomes() = UpdateRequestCardOutcomesPreview()

@PreviewTest
@ComponentShots
@Composable
fun UpdateRequestCardSending() = UpdateRequestCardSendingPreview()
