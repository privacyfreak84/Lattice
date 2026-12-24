package org.lattice.screenshot

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.signout.SignOutDialogPreview

// Screenshot tests over the previews in `ui.signout`.

@PreviewTest
@ComponentShots
@Composable
fun SignOutDialog() = SignOutDialogPreview()
