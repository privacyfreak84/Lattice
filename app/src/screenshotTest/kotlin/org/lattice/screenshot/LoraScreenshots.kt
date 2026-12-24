package org.lattice.screenshot

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.lora.LoraRadioMeshcoreNamePreview
import org.lattice.ui.lora.LoraRadioScreenPreview
import org.lattice.ui.lora.MeshcoreRenameDialogFlaggedPreview
import org.lattice.ui.lora.MeshcoreRenameDialogPositionPreview
import org.lattice.ui.lora.MeshcoreRenameDialogPreview
import org.lattice.ui.lora.MeshcoreRenameDialogTooLongPreview

// Screenshot tests over the previews in `ui.lora`.

@PreviewTest
@ScreenShots
@Composable
fun LoraRadioScreen() = LoraRadioScreenPreview()

@PreviewTest
@ComponentShots
@Composable
fun LoraRadioMeshcoreName() = LoraRadioMeshcoreNamePreview()

@PreviewTest
@ComponentShots
@Composable
fun MeshcoreRenameDialog() = MeshcoreRenameDialogPreview()

@PreviewTest
@ComponentShots
@Composable
fun MeshcoreRenameDialogPosition() = MeshcoreRenameDialogPositionPreview()

@PreviewTest
@ComponentShots
@Composable
fun MeshcoreRenameDialogTooLong() = MeshcoreRenameDialogTooLongPreview()

@PreviewTest
@ComponentShots
@Composable
fun MeshcoreRenameDialogFlagged() = MeshcoreRenameDialogFlaggedPreview()
