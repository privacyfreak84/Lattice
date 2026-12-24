package org.lattice.screenshot

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.blocked.BlockedUserRowPreview

// Screenshot tests over the previews in `ui.blocked`.

@PreviewTest
@ComponentShots
@Composable
fun BlockedUserRow() = BlockedUserRowPreview()
