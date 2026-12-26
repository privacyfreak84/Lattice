package org.lattice.screenshot

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.settings.AppearanceScreenChosenPreview
import org.lattice.ui.settings.AppearanceScreenPreview
import org.lattice.ui.settings.BackgroundRunningScreenPreview
import org.lattice.ui.settings.BatteryOptimizationRowPreview
import org.lattice.ui.settings.ChatSettingsScreenPreview
import org.lattice.ui.settings.ChatSettingsTranslationPreview
import org.lattice.ui.settings.SettingsScreenClonePreview
import org.lattice.ui.settings.SettingsScreenDirectLinksPreview
import org.lattice.ui.settings.SettingsScreenNewUserPreview
import org.lattice.ui.settings.SettingsScreenPreview
import org.lattice.ui.settings.SupervisionRowPreview
import org.lattice.ui.settings.ThemeModeRowPreview
import org.lattice.ui.settings.ToggleRowPreview

// Screenshot tests over the previews in `ui.settings`.

@PreviewTest
@ComponentShots
@Composable
fun ThemeModeRow() = ThemeModeRowPreview()

@PreviewTest
@ScreenShots
@Composable
fun AppearanceScreen() = AppearanceScreenPreview()

@PreviewTest
@ScreenShots
@Composable
fun AppearanceScreenChosen() = AppearanceScreenChosenPreview()

@PreviewTest
@ComponentShots
@Composable
fun BatteryOptimizationRow() = BatteryOptimizationRowPreview()

@PreviewTest
@ComponentShots
@Composable
fun SupervisionRow() = SupervisionRowPreview()

@PreviewTest
@ScreenShots
@Composable
fun BackgroundRunningScreen() = BackgroundRunningScreenPreview()

@PreviewTest
@ScreenShots
@Composable
fun ChatSettingsScreen() = ChatSettingsScreenPreview()

@PreviewTest
@ScreenShots
@Composable
fun ChatSettingsTranslation() = ChatSettingsTranslationPreview()

@PreviewTest
@ComponentShots
@Composable
fun ToggleRow() = ToggleRowPreview()

@PreviewTest
@ScreenShots
@Composable
fun SettingsScreen() = SettingsScreenPreview()

@PreviewTest
@ScreenShots
@Composable
fun SettingsScreenDirectLinks() = SettingsScreenDirectLinksPreview()

@PreviewTest
@ScreenShots
@Composable
fun SettingsScreenClone() = SettingsScreenClonePreview()

@PreviewTest
@ScreenShots
@Composable
fun SettingsScreenNewUser() = SettingsScreenNewUserPreview()
