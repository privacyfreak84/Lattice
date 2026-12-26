package org.lattice.screenshot

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.profile.AvatarCropDialogPreview
import org.lattice.ui.profile.BadgeSheetContentPreview
import org.lattice.ui.profile.NicknameDialogPreview
import org.lattice.ui.profile.NicknameDialogSetPreview
import org.lattice.ui.profile.OpenToChatRowPreview
import org.lattice.ui.profile.ProfileDetailsPhotoMenuPreview
import org.lattice.ui.profile.ProfileDetailsScreenBlockedPreview
import org.lattice.ui.profile.ProfileDetailsScreenIndirectPreview
import org.lattice.ui.profile.ProfileDetailsScreenNicknamePreview
import org.lattice.ui.profile.ProfileDetailsScreenNoKeyPreview
import org.lattice.ui.profile.ProfileDetailsScreenOnlineVerifiedPreview
import org.lattice.ui.profile.ProfileDetailsScreenSupporterPreview
import org.lattice.ui.profile.ProfileDetailsScreenViaRelayPreview
import org.lattice.ui.profile.ProfileScreenNewUserPreview
import org.lattice.ui.profile.ProfileScreenPreview
import org.lattice.ui.profile.RemoveContactDialogPreview
import org.lattice.ui.profile.SupporterBadgeRowPreview

// Screenshot tests over the previews in `ui.profile`.

@PreviewTest
@ComponentShots
@Composable
fun AvatarCropDialog() = AvatarCropDialogPreview()

@PreviewTest
@ComponentShots
@Composable
fun NicknameDialog() = NicknameDialogPreview()

@PreviewTest
@ComponentShots
@Composable
fun NicknameDialogSet() = NicknameDialogSetPreview()

@PreviewTest
@ScreenShots
@Composable
fun ProfileDetailsScreenOnlineVerified() = ProfileDetailsScreenOnlineVerifiedPreview()

@PreviewTest
@ScreenShots
@Composable
fun ProfileDetailsScreenIndirect() = ProfileDetailsScreenIndirectPreview()

@PreviewTest
@ScreenShots
@Composable
fun ProfileDetailsScreenViaRelay() = ProfileDetailsScreenViaRelayPreview()

@PreviewTest
@ScreenShots
@Composable
fun ProfileDetailsScreenSupporter() = ProfileDetailsScreenSupporterPreview()

@PreviewTest
@ScreenShots
@Composable
fun ProfileDetailsScreenNoKey() = ProfileDetailsScreenNoKeyPreview()

@PreviewTest
@ScreenShots
@Composable
fun ProfileDetailsScreenNickname() = ProfileDetailsScreenNicknamePreview()

@PreviewTest
@ComponentShots
@Composable
fun ProfileDetailsPhotoMenu() = ProfileDetailsPhotoMenuPreview()

@PreviewTest
@ScreenShots
@Composable
fun ProfileDetailsScreenBlocked() = ProfileDetailsScreenBlockedPreview()

@PreviewTest
@ComponentShots
@Composable
fun RemoveContactDialog() = RemoveContactDialogPreview()

@PreviewTest
@ComponentShots
@Composable
fun BadgeSheetContent() = BadgeSheetContentPreview()

@PreviewTest
@ComponentShots
@Composable
fun SupporterBadgeRow() = SupporterBadgeRowPreview()

@PreviewTest
@ComponentShots
@Composable
fun OpenToChatRow() = OpenToChatRowPreview()

@PreviewTest
@ScreenShots
@Composable
fun ProfileScreen() = ProfileScreenPreview()

@PreviewTest
@ScreenShots
@Composable
fun ProfileScreenNewUser() = ProfileScreenNewUserPreview()
