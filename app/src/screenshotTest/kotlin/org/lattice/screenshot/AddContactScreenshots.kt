package org.lattice.screenshot

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.addcontact.AddContactScreenIdlePreview

// Screenshot tests over the previews in `ui.addcontact`.

@PreviewTest
@ScreenShots
@Composable
fun AddContactScreenIdle() = AddContactScreenIdlePreview()
