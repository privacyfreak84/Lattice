package org.lattice.screenshot

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.edit.PhotoEditorBusyPreview
import org.lattice.ui.edit.PhotoEditorCropPreview
import org.lattice.ui.edit.PhotoEditorDiscardDialogPreview
import org.lattice.ui.edit.PhotoEditorLabelChosenPreview
import org.lattice.ui.edit.PhotoEditorPreview
import org.lattice.ui.edit.PhotoEditorTextDialogPreview

// Screenshot tests over the previews in `ui.edit`.

@PreviewTest
@ComponentShots
@Composable
fun PhotoEditor() = PhotoEditorPreview()

@PreviewTest
@ScreenShots
@Composable
fun PhotoEditorLabelChosen() = PhotoEditorLabelChosenPreview()

@PreviewTest
@ComponentShots
@Composable
fun PhotoEditorTextDialog() = PhotoEditorTextDialogPreview()

@PreviewTest
@ComponentShots
@Composable
fun PhotoEditorDiscardDialog() = PhotoEditorDiscardDialogPreview()

@PreviewTest
@ScreenShots
@Composable
fun PhotoEditorCrop() = PhotoEditorCropPreview()

@PreviewTest
@ScreenShots
@Composable
fun PhotoEditorBusy() = PhotoEditorBusyPreview()
