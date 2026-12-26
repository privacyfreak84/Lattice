package org.lattice.screenshot

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.relay.InternetRelayScreenEmptyPreview
import org.lattice.ui.relay.InternetRelayScreenOnPreview
import org.lattice.ui.relay.RelayDetailScreenDisconnectedPreview
import org.lattice.ui.relay.RelayDetailScreenParkedPreview
import org.lattice.ui.relay.RelayDetailScreenPreview

// Screenshot tests over the previews in `ui.relay`.

@PreviewTest
@ScreenShots
@Composable
fun InternetRelayScreenOn() = InternetRelayScreenOnPreview()

@PreviewTest
@ScreenShots
@Composable
fun InternetRelayScreenEmpty() = InternetRelayScreenEmptyPreview()

@PreviewTest
@ScreenShots
@Composable
fun RelayDetailScreen() = RelayDetailScreenPreview()

@PreviewTest
@ScreenShots
@Composable
fun RelayDetailScreenDisconnected() = RelayDetailScreenDisconnectedPreview()

@PreviewTest
@ScreenShots
@Composable
fun RelayDetailScreenParked() = RelayDetailScreenParkedPreview()
