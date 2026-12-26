package org.lattice.screenshot

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.onboarding.NamePagePreview
import org.lattice.ui.onboarding.OnboardingNamePreview
import org.lattice.ui.onboarding.OnboardingPermissionsPreview
import org.lattice.ui.onboarding.OnboardingPresetPreview
import org.lattice.ui.onboarding.OnboardingWelcomePreview
import org.lattice.ui.onboarding.PermissionsPageDeniedPreview
import org.lattice.ui.onboarding.PermissionsPageFamilyLinkPreview
import org.lattice.ui.onboarding.PermissionsPageGrantedPreview
import org.lattice.ui.onboarding.PermissionsPageLocationTierPreview
import org.lattice.ui.onboarding.PermissionsPagePreview
import org.lattice.ui.onboarding.PermissionsPageUnsupportedPreview
import org.lattice.ui.onboarding.PresetPagePreview
import org.lattice.ui.onboarding.WelcomePagePreview

// Screenshot tests over the previews in `ui.onboarding`.

@PreviewTest
@ScreenShots
@Composable
fun WelcomePage() = WelcomePagePreview()

@PreviewTest
@ScreenShots
@Composable
fun NamePage() = NamePagePreview()

@PreviewTest
@ScreenShots
@Composable
fun PermissionsPage() = PermissionsPagePreview()

/** The permissions page at 1.5x, the scale main's own preview checks. */
@PreviewTest
@Preview(name = "Light-1_5x", showBackground = true, fontScale = 1.5f, locale = ENGLISH)
@Preview(name = "Dark-1_5x", showBackground = true, fontScale = 1.5f, locale = ENGLISH, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun PermissionsPageLargeText() = PermissionsPagePreview()

@PreviewTest
@ScreenShots
@Composable
fun PermissionsPageGranted() = PermissionsPageGrantedPreview()

@PreviewTest
@ScreenShots
@Composable
fun PermissionsPageDenied() = PermissionsPageDeniedPreview()

@PreviewTest
@ScreenShots
@Composable
fun PermissionsPageLocationTier() = PermissionsPageLocationTierPreview()

@PreviewTest
@ScreenShots
@Composable
fun PermissionsPageUnsupported() = PermissionsPageUnsupportedPreview()

@PreviewTest
@ScreenShots
@Composable
fun PermissionsPageFamilyLink() = PermissionsPageFamilyLinkPreview()

@PreviewTest
@ScreenShots
@Composable
fun OnboardingWelcome() = OnboardingWelcomePreview()

@PreviewTest
@ScreenShots
@Composable
fun OnboardingPreset() = OnboardingPresetPreview()

@PreviewTest
@ScreenShots
@Composable
fun OnboardingName() = OnboardingNamePreview()

@PreviewTest
@ScreenShots
@Composable
fun OnboardingPermissions() = OnboardingPermissionsPreview()

@PreviewTest
@ScreenShots
@Composable
fun PresetPage() = PresetPagePreview()
