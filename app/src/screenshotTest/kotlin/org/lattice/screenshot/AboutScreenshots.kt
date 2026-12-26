package org.lattice.screenshot

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.about.AboutCapabilitiesPreview
import org.lattice.ui.about.AboutScreenDebugPreview
import org.lattice.ui.about.AboutScreenPreview
import org.lattice.ui.about.LicenseTextScreenPreview
import org.lattice.ui.about.LicensesScreenPreview

// Screenshot tests over the previews in `ui.about`.

@PreviewTest
@ScreenShots
@Composable
fun AboutScreen() = AboutScreenPreview()

@PreviewTest
@ScreenShots
@Composable
fun AboutScreenDebug() = AboutScreenDebugPreview()

@PreviewTest
@ComponentShots
@Composable
fun AboutCapabilities() = AboutCapabilitiesPreview()

@PreviewTest
@ScreenShots
@Composable
fun LicenseTextScreen() = LicenseTextScreenPreview()

@PreviewTest
@ScreenShots
@Composable
fun LicensesScreen() = LicensesScreenPreview()
