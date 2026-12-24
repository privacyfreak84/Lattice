package org.lattice.screenshot

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.chatlist.ChatListScreenBannersPausedPreview
import org.lattice.ui.chatlist.ChatListScreenBannersRadioPreview
import org.lattice.ui.chatlist.ChatListScreenClonePreview
import org.lattice.ui.chatlist.ChatListScreenFirstRunPreview
import org.lattice.ui.chatlist.ChatListScreenLoadingPreview
import org.lattice.ui.chatlist.ChatListScreenPopulatedPreview
import org.lattice.ui.chatlist.ChatListScreenQuietPreview
import org.lattice.ui.chatlist.ChatListScreenRadioWarningPreview
import org.lattice.ui.chatlist.ChatListScreenWhatsNewPreview
import org.lattice.ui.chatlist.CloneBannerPreview
import org.lattice.ui.chatlist.ConversationListItemDeliveredPreview
import org.lattice.ui.chatlist.ConversationListItemDmPreview
import org.lattice.ui.chatlist.ConversationListItemGroupPreview
import org.lattice.ui.chatlist.ConversationListItemMutedPreview
import org.lattice.ui.chatlist.ConversationListItemPendingPreview
import org.lattice.ui.chatlist.ConversationListItemRoomPreview
import org.lattice.ui.chatlist.ConversationListItemSentPreview
import org.lattice.ui.chatlist.ConversationListItemTranslatedPreview
import org.lattice.ui.chatlist.GettingStartedCardPreview
import org.lattice.ui.chatlist.MeshOffBannerPausedPreview
import org.lattice.ui.chatlist.MeshOffBannerStoppedPreview
import org.lattice.ui.chatlist.RadioWarningBannerAllOffPreview
import org.lattice.ui.chatlist.RadioWarningBannerBluetoothPreview
import org.lattice.ui.chatlist.RadioWarningBannerLocationPreview
import org.lattice.ui.chatlist.RadioWarningBannerWifiPreview

// Screenshot tests over the previews in `ui.chatlist`.

@PreviewTest
@ComponentShots
@Composable
fun ConversationListItemDm() = ConversationListItemDmPreview()

/** The DM row at the largest system font scale, where the title, preview and time compete for one line. */
@PreviewTest
@Preview(name = "Light-2x", showBackground = true, fontScale = 2f, locale = ENGLISH)
@Preview(name = "Dark-2x", showBackground = true, fontScale = 2f, locale = ENGLISH, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun ConversationListItemDmLargeText() = ConversationListItemDmPreview()

@PreviewTest
@ComponentShots
@Composable
fun ConversationListItemTranslated() = ConversationListItemTranslatedPreview()

@PreviewTest
@ComponentShots
@Composable
fun ConversationListItemDelivered() = ConversationListItemDeliveredPreview()

@PreviewTest
@ComponentShots
@Composable
fun ConversationListItemSent() = ConversationListItemSentPreview()

@PreviewTest
@ComponentShots
@Composable
fun ConversationListItemPending() = ConversationListItemPendingPreview()

@PreviewTest
@ComponentShots
@Composable
fun ConversationListItemGroup() = ConversationListItemGroupPreview()

@PreviewTest
@ComponentShots
@Composable
fun ConversationListItemMuted() = ConversationListItemMutedPreview()

@PreviewTest
@ComponentShots
@Composable
fun ConversationListItemRoom() = ConversationListItemRoomPreview()

@PreviewTest
@ScreenShots
@Composable
fun ChatListScreenPopulated() = ChatListScreenPopulatedPreview()

@PreviewTest
@ScreenShots
@Composable
fun ChatListScreenRadioWarning() = ChatListScreenRadioWarningPreview()

@PreviewTest
@ScreenShots
@Composable
fun ChatListScreenClone() = ChatListScreenClonePreview()

@PreviewTest
@Preview(name = "Light", showBackground = true, device = "spec:width=411dp,height=891dp", locale = ENGLISH)
@Preview(name = "LongText", showBackground = true, device = "spec:width=411dp,height=891dp", locale = LONG_TEXT)
@Preview(name = "Rtl", showBackground = true, device = "spec:width=411dp,height=891dp", locale = RIGHT_TO_LEFT)
@Preview(name = "Small", showBackground = true, device = "spec:width=360dp,height=640dp", locale = ENGLISH)
@Preview(name = "SmallLongText", showBackground = true, device = "spec:width=360dp,height=640dp", locale = LONG_TEXT)
@Composable
fun ChatListScreenBannersRadio() = ChatListScreenBannersRadioPreview()

@PreviewTest
@Preview(name = "Light", showBackground = true, device = "spec:width=411dp,height=891dp", locale = ENGLISH)
@Preview(name = "LongText", showBackground = true, device = "spec:width=411dp,height=891dp", locale = LONG_TEXT)
@Preview(name = "Rtl", showBackground = true, device = "spec:width=411dp,height=891dp", locale = RIGHT_TO_LEFT)
@Preview(name = "Small", showBackground = true, device = "spec:width=360dp,height=640dp", locale = ENGLISH)
@Preview(name = "SmallLongText", showBackground = true, device = "spec:width=360dp,height=640dp", locale = LONG_TEXT)
@Composable
fun ChatListScreenBannersPaused() = ChatListScreenBannersPausedPreview()

@PreviewTest
@ScreenShots
@Composable
fun ChatListScreenLoading() = ChatListScreenLoadingPreview()

@PreviewTest
@ScreenShots
@Composable
fun ChatListScreenFirstRun() = ChatListScreenFirstRunPreview()

@PreviewTest
@ScreenShots
@Composable
fun ChatListScreenQuiet() = ChatListScreenQuietPreview()

@PreviewTest
@ScreenShots
@Composable
fun ChatListScreenWhatsNew() = ChatListScreenWhatsNewPreview()

@PreviewTest
@ComponentShots
@Composable
fun CloneBanner() = CloneBannerPreview()

@PreviewTest
@ComponentShots
@Composable
fun GettingStartedCard() = GettingStartedCardPreview()

@PreviewTest
@ComponentShots
@Composable
fun MeshOffBannerPaused() = MeshOffBannerPausedPreview()

@PreviewTest
@ComponentShots
@Composable
fun MeshOffBannerStopped() = MeshOffBannerStoppedPreview()

@PreviewTest
@ComponentShots
@Composable
fun RadioWarningBannerBluetooth() = RadioWarningBannerBluetoothPreview()

@PreviewTest
@ComponentShots
@Composable
fun RadioWarningBannerWifi() = RadioWarningBannerWifiPreview()

@PreviewTest
@ComponentShots
@Composable
fun RadioWarningBannerLocation() = RadioWarningBannerLocationPreview()

@PreviewTest
@ComponentShots
@Composable
fun RadioWarningBannerAllOff() = RadioWarningBannerAllOffPreview()
