package org.lattice.screenshot

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.invite.ShareKnitDialogPreview

// Screenshot tests over the previews in `ui.invite`.

@PreviewTest
@ComponentShots
@Composable
fun ShareKnitDialog() = ShareKnitDialogPreview()
