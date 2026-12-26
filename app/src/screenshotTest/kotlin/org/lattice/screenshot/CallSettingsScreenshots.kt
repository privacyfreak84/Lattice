package org.lattice.screenshot

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.callsettings.CallSettingsScreenIncomingPreview
import org.lattice.ui.callsettings.CallSettingsScreenNoTurnPreview
import org.lattice.ui.callsettings.CallSettingsScreenOwnServersPreview
import org.lattice.ui.callsettings.CallSettingsScreenPreview
import org.lattice.ui.callsettings.CallSettingsScreenTranscriptsPreview

// Screenshot tests over the previews in `ui.callsettings`.

@PreviewTest
@ScreenShots
@Composable
fun CallSettingsScreen() = CallSettingsScreenPreview()

@PreviewTest
@ScreenShots
@Composable
fun CallSettingsScreenNoTurn() = CallSettingsScreenNoTurnPreview()

@PreviewTest
@ScreenShots
@Composable
fun CallSettingsScreenIncoming() = CallSettingsScreenIncomingPreview()

@PreviewTest
@ScreenShots
@Composable
fun CallSettingsScreenTranscripts() = CallSettingsScreenTranscriptsPreview()

@PreviewTest
@ScreenShots
@Composable
fun CallSettingsScreenOwnServers() = CallSettingsScreenOwnServersPreview()
