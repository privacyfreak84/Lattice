package org.lattice.screenshot

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.donate.DonateScreenPreview
import org.lattice.ui.donate.PlatformRowPreview

// Screenshot tests over the previews in `ui.donate`.

@PreviewTest
@ComponentShots
@Composable
fun PlatformRow() = PlatformRowPreview()

@PreviewTest
@ScreenShots
@Composable
fun DonateScreen() = DonateScreenPreview()
