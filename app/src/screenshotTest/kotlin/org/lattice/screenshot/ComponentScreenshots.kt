package org.lattice.screenshot

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.components.AdaptiveRowPreview
import org.lattice.ui.components.AvatarInitialPreview
import org.lattice.ui.components.AvatarLargeEmojiPreview
import org.lattice.ui.components.AvatarOnlinePreview
import org.lattice.ui.components.AvatarPalettePreview
import org.lattice.ui.components.ButtonRowPreview
import org.lattice.ui.components.CharCounterPreview
import org.lattice.ui.components.ChoiceButtonsPreview
import org.lattice.ui.components.ConnectionStatusRowBothPlanesPreview
import org.lattice.ui.components.ConnectionStatusRowConnectedPreview
import org.lattice.ui.components.ConnectionStatusRowDegradedPreview
import org.lattice.ui.components.ConnectionStatusRowDisconnectedPreview
import org.lattice.ui.components.ConnectionStatusRowLocationOffPreview
import org.lattice.ui.components.ConnectionStatusRowLoraDownPreview
import org.lattice.ui.components.ConnectionStatusRowLoraLivePreview
import org.lattice.ui.components.ConnectionStatusRowRadioOffPreview
import org.lattice.ui.components.ConnectionStatusRowRelayDownPreview
import org.lattice.ui.components.ConnectionStatusRowRelayOnlyPreview
import org.lattice.ui.components.ConnectionStatusRowRelayWithRadiosOffPreview
import org.lattice.ui.components.ConnectionStatusRowSinglePreview
import org.lattice.ui.components.ConnectionStatusRowThreePlanesPreview
import org.lattice.ui.components.DisplayNameFieldPreview
import org.lattice.ui.components.FullscreenImageViewerPreview
import org.lattice.ui.components.GroupAvatarClusterPreview
import org.lattice.ui.components.GroupAvatarGlyphPreview
import org.lattice.ui.components.GroupAvatarLargePreview
import org.lattice.ui.components.KnitStitchIndicatorPreview
import org.lattice.ui.components.MuteChoicesPreview
import org.lattice.ui.components.MuteNotificationsRowPreview
import org.lattice.ui.components.NameBadgeStylesPreview
import org.lattice.ui.components.PeerNameTextPlainPreview
import org.lattice.ui.components.PeerNameTextPreview
import org.lattice.ui.components.RoomAvatarBridgedPreview
import org.lattice.ui.components.RoomAvatarPreview

// Screenshot tests over the previews in `ui.components`.

@PreviewTest
@ComponentShots
@Composable
fun AdaptiveRow() = AdaptiveRowPreview()

@PreviewTest
@ComponentShots
@Composable
fun AvatarInitial() = AvatarInitialPreview()

@PreviewTest
@ComponentShots
@Composable
fun AvatarLargeEmoji() = AvatarLargeEmojiPreview()

@PreviewTest
@ComponentShots
@Composable
fun AvatarPalette() = AvatarPalettePreview()

@PreviewTest
@ComponentShots
@Composable
fun AvatarOnline() = AvatarOnlinePreview()

@PreviewTest
@ComponentShots
@Composable
fun NameBadgeStyles() = NameBadgeStylesPreview()

@PreviewTest
@ComponentShots
@Composable
fun ButtonRow() = ButtonRowPreview()

@PreviewTest
@ComponentShots
@Composable
fun ChoiceButtons() = ChoiceButtonsPreview()

@PreviewTest
@ComponentShots
@Composable
fun ConnectionStatusRowConnected() = ConnectionStatusRowConnectedPreview()

@PreviewTest
@ComponentShots
@Composable
fun ConnectionStatusRowSingle() = ConnectionStatusRowSinglePreview()

@PreviewTest
@ComponentShots
@Composable
fun ConnectionStatusRowDisconnected() = ConnectionStatusRowDisconnectedPreview()

@PreviewTest
@ComponentShots
@Composable
fun ConnectionStatusRowLocationOff() = ConnectionStatusRowLocationOffPreview()

@PreviewTest
@ComponentShots
@Composable
fun ConnectionStatusRowRadioOff() = ConnectionStatusRowRadioOffPreview()

@PreviewTest
@ComponentShots
@Composable
fun ConnectionStatusRowDegraded() = ConnectionStatusRowDegradedPreview()

@PreviewTest
@ComponentShots
@Composable
fun ConnectionStatusRowBothPlanes() = ConnectionStatusRowBothPlanesPreview()

@PreviewTest
@ComponentShots
@Composable
fun ConnectionStatusRowRelayOnly() = ConnectionStatusRowRelayOnlyPreview()

@PreviewTest
@ComponentShots
@Composable
fun ConnectionStatusRowRelayWithRadiosOff() = ConnectionStatusRowRelayWithRadiosOffPreview()

@PreviewTest
@ComponentShots
@Composable
fun ConnectionStatusRowRelayDown() = ConnectionStatusRowRelayDownPreview()

@PreviewTest
@ComponentShots
@Composable
fun ConnectionStatusRowLoraLive() = ConnectionStatusRowLoraLivePreview()

@PreviewTest
@ComponentShots
@Composable
fun ConnectionStatusRowLoraDown() = ConnectionStatusRowLoraDownPreview()

@PreviewTest
@ComponentShots
@Composable
fun ConnectionStatusRowThreePlanes() = ConnectionStatusRowThreePlanesPreview()

@PreviewTest
@ComponentShots
@Composable
fun DisplayNameField() = DisplayNameFieldPreview()

@PreviewTest
@ComponentShots
@Composable
fun CharCounter() = CharCounterPreview()

@PreviewTest
@ScreenShots
@Composable
fun FullscreenImageViewer() = FullscreenImageViewerPreview()

@PreviewTest
@ComponentShots
@Composable
fun GroupAvatarCluster() = GroupAvatarClusterPreview()

@PreviewTest
@ComponentShots
@Composable
fun GroupAvatarGlyph() = GroupAvatarGlyphPreview()

@PreviewTest
@ComponentShots
@Composable
fun GroupAvatarLarge() = GroupAvatarLargePreview()

@PreviewTest
@ComponentShots
@Composable
fun KnitStitchIndicator() = KnitStitchIndicatorPreview()

@PreviewTest
@ComponentShots
@Composable
fun MuteChoices() = MuteChoicesPreview()

@PreviewTest
@ComponentShots
@Composable
fun MuteNotificationsRow() = MuteNotificationsRowPreview()

@PreviewTest
@ComponentShots
@Composable
fun PeerNameText() = PeerNameTextPreview()

@PreviewTest
@ComponentShots
@Composable
fun PeerNameTextPlain() = PeerNameTextPlainPreview()

@PreviewTest
@ComponentShots
@Composable
fun RoomAvatar() = RoomAvatarPreview()

@PreviewTest
@ComponentShots
@Composable
fun RoomAvatarBridged() = RoomAvatarBridgedPreview()
