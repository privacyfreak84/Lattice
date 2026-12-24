package org.lattice.screenshot

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.chat.CallNoticePreview
import org.lattice.ui.chat.ChatDaySeparatorsPreview
import org.lattice.ui.chat.ChatFullscreenImageViewerPreview
import org.lattice.ui.chat.ChatScreenComposerCrowdedPreview
import org.lattice.ui.chat.ChatScreenComposerEditingPreview
import org.lattice.ui.chat.ChatScreenDmPreview
import org.lattice.ui.chat.ChatScreenGroupTypingPreview
import org.lattice.ui.chat.ChatScreenReplyDraftPreview
import org.lattice.ui.chat.ChatScreenRoomEmptyPreview
import org.lattice.ui.chat.ChatSkeletonPreview
import org.lattice.ui.chat.DirectSendChooserPreview
import org.lattice.ui.chat.EmojiPickerSheetEmptySearchPreview
import org.lattice.ui.chat.EmojiPickerSheetLoadingPreview
import org.lattice.ui.chat.EmojiPickerSheetPreview
import org.lattice.ui.chat.EmptyStatePreview
import org.lattice.ui.chat.FileAttachmentArrivingPreview
import org.lattice.ui.chat.GroupCallCardEndedPreview
import org.lattice.ui.chat.GroupCallCardInItPreview
import org.lattice.ui.chat.GroupCallCardLeftPreview
import org.lattice.ui.chat.GroupCallCardLivePreview
import org.lattice.ui.chat.GroupCallCardMissedPreview
import org.lattice.ui.chat.LinkPreviewCardHiddenPreview
import org.lattice.ui.chat.LinkPreviewCardPreview
import org.lattice.ui.chat.LinkPreviewLoadingRowPreview
import org.lattice.ui.chat.LocationCardPreview
import org.lattice.ui.chat.LoraNoticePreview
import org.lattice.ui.chat.MessageBubbleAlbumArrivingPreview
import org.lattice.ui.chat.MessageBubbleAlbumFourStatesPreview
import org.lattice.ui.chat.MessageBubbleAlbumMorePreview
import org.lattice.ui.chat.MessageBubbleAlbumThreeCaptionPreview
import org.lattice.ui.chat.MessageBubbleAlbumTwoPreview
import org.lattice.ui.chat.MessageBubbleEmojiPreview
import org.lattice.ui.chat.MessageBubbleFormattingPreview
import org.lattice.ui.chat.MessageBubbleLinkCardPreview
import org.lattice.ui.chat.MessageBubbleLinkPreview
import org.lattice.ui.chat.MessageBubbleMeshcoreQuotePreview
import org.lattice.ui.chat.MessageBubbleMineEditedPreview
import org.lattice.ui.chat.MessageBubbleMineLoraReachedPreview
import org.lattice.ui.chat.MessageBubbleMinePreview
import org.lattice.ui.chat.MessageBubbleMineReadPreview
import org.lattice.ui.chat.MessageBubbleMineViaInternetPreview
import org.lattice.ui.chat.MessageBubbleNotRelayedLockedPreview
import org.lattice.ui.chat.MessageBubblePhotoArrivingPreview
import org.lattice.ui.chat.MessageBubblePhotoArrivingThumbPreview
import org.lattice.ui.chat.MessageBubblePhotoCaptionPreview
import org.lattice.ui.chat.MessageBubblePhotoGroupPreview
import org.lattice.ui.chat.MessageBubblePhotoPreview
import org.lattice.ui.chat.MessageBubblePhotoScreenshotPreview
import org.lattice.ui.chat.MessageBubbleStickerArrivingThumbPreview
import org.lattice.ui.chat.MessageBubbleStickerPreview
import org.lattice.ui.chat.MessageBubbleTheirsPreview
import org.lattice.ui.chat.MessageBubbleTheirsViaInternetPreview
import org.lattice.ui.chat.MessageBubbleTranslatedPreview
import org.lattice.ui.chat.MessageBubbleTranslationHiddenPreview
import org.lattice.ui.chat.MessageBubbleVideoPreview
import org.lattice.ui.chat.MessageBubbleVoiceTapToDownloadPreview
import org.lattice.ui.chat.MessageBubbleWithMentionPreview
import org.lattice.ui.chat.MessageDetailsScreenDirectLinkPreview
import org.lattice.ui.chat.MessageDetailsScreenDmReadPreview
import org.lattice.ui.chat.MessageDetailsScreenEmptyPreview
import org.lattice.ui.chat.MessageDetailsScreenLoraReachedPreview
import org.lattice.ui.chat.MessageDetailsScreenPreview
import org.lattice.ui.chat.MessageDetailsScreenReadByPreview
import org.lattice.ui.chat.MessageInputAlbumEditablePreview
import org.lattice.ui.chat.MessageInputAlbumPreview
import org.lattice.ui.chat.MessageInputPreview
import org.lattice.ui.chat.MessageInputStagedLockedPreview
import org.lattice.ui.chat.MessageInputStagedPhotoPreview
import org.lattice.ui.chat.ReactionRowPreview
import org.lattice.ui.chat.StagedLinkTilePreview
import org.lattice.ui.chat.StagedLocationTileFailedPreview
import org.lattice.ui.chat.StagedLocationTileReadyPreview
import org.lattice.ui.chat.StickerTrayEmptyPreview
import org.lattice.ui.chat.StickerTrayPackPreview
import org.lattice.ui.chat.StickerTraySavedPreview
import org.lattice.ui.chat.SystemNoticePreview
import org.lattice.ui.chat.TapToDownloadBluetoothOnlyPreview
import org.lattice.ui.chat.TapToDownloadFilePreview
import org.lattice.ui.chat.TapToDownloadPhotoPreview
import org.lattice.ui.chat.TransferCardModelsOfferPreview
import org.lattice.ui.chat.TranslationModelsPreview
import org.lattice.ui.chat.VideoBubbleHeldPreview
import org.lattice.ui.chat.VideoBubbleTapToDownloadPreview
import org.lattice.ui.chat.VideoEncodingTilePreview

// Screenshot tests over the previews in `ui.chat`.

@PreviewTest
@ComponentShots
@Composable
fun MessageBubbleAlbumTwo() = MessageBubbleAlbumTwoPreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageBubbleAlbumThreeCaption() = MessageBubbleAlbumThreeCaptionPreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageBubbleAlbumFourStates() = MessageBubbleAlbumFourStatesPreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageBubbleAlbumMore() = MessageBubbleAlbumMorePreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageBubbleAlbumArriving() = MessageBubbleAlbumArrivingPreview()

@PreviewTest
@ComponentShots
@Composable
fun CallNotice() = CallNoticePreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageBubbleTheirs() = MessageBubbleTheirsPreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageBubbleTranslated() = MessageBubbleTranslatedPreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageBubbleTranslationHidden() = MessageBubbleTranslationHiddenPreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageBubbleMine() = MessageBubbleMinePreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageBubbleMineEdited() = MessageBubbleMineEditedPreview()

/** An edited message's footer at 1.5x: Edited, the time and the unconfirmed tick on one line. */
@PreviewTest
@Preview(name = "Light-1_5x", showBackground = true, fontScale = 1.5f, locale = ENGLISH)
@Preview(name = "Dark-1_5x", showBackground = true, fontScale = 1.5f, locale = ENGLISH, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun MessageBubbleMineEditedLargeText() = MessageBubbleMineEditedPreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageBubbleNotRelayedLocked() = MessageBubbleNotRelayedLockedPreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageBubbleTheirsViaInternet() = MessageBubbleTheirsViaInternetPreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageBubbleMineViaInternet() = MessageBubbleMineViaInternetPreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageBubbleMineRead() = MessageBubbleMineReadPreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageBubbleMineLoraReached() = MessageBubbleMineLoraReachedPreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageBubbleWithMention() = MessageBubbleWithMentionPreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageBubbleMeshcoreQuote() = MessageBubbleMeshcoreQuotePreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageBubblePhoto() = MessageBubblePhotoPreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageBubblePhotoCaption() = MessageBubblePhotoCaptionPreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageBubblePhotoScreenshot() = MessageBubblePhotoScreenshotPreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageBubblePhotoGroup() = MessageBubblePhotoGroupPreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageBubbleVideo() = MessageBubbleVideoPreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageBubbleLinkCard() = MessageBubbleLinkCardPreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageBubblePhotoArriving() = MessageBubblePhotoArrivingPreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageBubblePhotoArrivingThumb() = MessageBubblePhotoArrivingThumbPreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageBubbleStickerArrivingThumb() = MessageBubbleStickerArrivingThumbPreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageBubbleVoiceTapToDownload() = MessageBubbleVoiceTapToDownloadPreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageBubbleEmoji() = MessageBubbleEmojiPreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageBubbleSticker() = MessageBubbleStickerPreview()

@PreviewTest
@ComponentShots
@Composable
fun ReactionRow() = ReactionRowPreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageInput() = MessageInputPreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageInputStagedLocked() = MessageInputStagedLockedPreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageInputStagedPhoto() = MessageInputStagedPhotoPreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageInputAlbum() = MessageInputAlbumPreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageInputAlbumEditable() = MessageInputAlbumEditablePreview()

@PreviewTest
@ComponentShots
@Composable
fun EmptyState() = EmptyStatePreview()

@PreviewTest
@Preview(name = "Light", showBackground = true, heightDp = 420, locale = ENGLISH)
@Preview(name = "Dark", showBackground = true, heightDp = 420, locale = ENGLISH, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "LongText", showBackground = true, heightDp = 420, locale = LONG_TEXT)
@Preview(name = "Rtl", showBackground = true, heightDp = 420, locale = RIGHT_TO_LEFT)
@Composable
fun ChatSkeleton() = ChatSkeletonPreview()

@PreviewTest
@ComponentShots
@Composable
fun LoraNotice() = LoraNoticePreview()

@PreviewTest
@ComponentShots
@Composable
fun SystemNotice() = SystemNoticePreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageBubbleLink() = MessageBubbleLinkPreview()

@PreviewTest
@ComponentShots
@Composable
fun MessageBubbleFormatting() = MessageBubbleFormattingPreview()

@PreviewTest
@ScreenShots
@Composable
fun ChatFullscreenImageViewer() = ChatFullscreenImageViewerPreview()

@PreviewTest
@ComponentShots
@Composable
fun ChatDaySeparators() = ChatDaySeparatorsPreview()

@PreviewTest
@ScreenShots
@Composable
fun ChatScreenDm() = ChatScreenDmPreview()

@PreviewTest
@ScreenShots
@Composable
fun ChatScreenGroupTyping() = ChatScreenGroupTypingPreview()

@PreviewTest
@ScreenShots
@Composable
fun ChatScreenRoomEmpty() = ChatScreenRoomEmptyPreview()

@PreviewTest
@Preview(name = "Light", showBackground = true, device = "spec:width=411dp,height=891dp", locale = ENGLISH)
@Preview(name = "LongText", showBackground = true, device = "spec:width=411dp,height=891dp", locale = LONG_TEXT)
@Preview(name = "Rtl", showBackground = true, device = "spec:width=411dp,height=891dp", locale = RIGHT_TO_LEFT)
@Preview(name = "Small", showBackground = true, device = "spec:width=360dp,height=640dp", locale = ENGLISH)
@Preview(name = "SmallLongText", showBackground = true, device = "spec:width=360dp,height=640dp", locale = LONG_TEXT)
@Composable
fun ChatScreenComposerCrowded() = ChatScreenComposerCrowdedPreview()

@PreviewTest
@Preview(name = "Light", showBackground = true, device = "spec:width=411dp,height=891dp", locale = ENGLISH)
@Preview(name = "LongText", showBackground = true, device = "spec:width=411dp,height=891dp", locale = LONG_TEXT)
@Preview(name = "Rtl", showBackground = true, device = "spec:width=411dp,height=891dp", locale = RIGHT_TO_LEFT)
@Preview(name = "Small", showBackground = true, device = "spec:width=360dp,height=640dp", locale = ENGLISH)
@Preview(name = "SmallLongText", showBackground = true, device = "spec:width=360dp,height=640dp", locale = LONG_TEXT)
@Composable
fun ChatScreenComposerEditing() = ChatScreenComposerEditingPreview()

@PreviewTest
@ScreenShots
@Composable
fun ChatScreenReplyDraft() = ChatScreenReplyDraftPreview()

@PreviewTest
@ComponentShots
@Composable
fun DirectSendChooser() = DirectSendChooserPreview()

@PreviewTest
@ComponentShots
@Composable
fun TranslationModels() = TranslationModelsPreview()

@PreviewTest
@ComponentShots
@Composable
fun EmojiPickerSheet() = EmojiPickerSheetPreview()

@PreviewTest
@ComponentShots
@Composable
fun EmojiPickerSheetLoading() = EmojiPickerSheetLoadingPreview()

@PreviewTest
@ComponentShots
@Composable
fun EmojiPickerSheetEmptySearch() = EmojiPickerSheetEmptySearchPreview()

@PreviewTest
@ComponentShots
@Composable
fun FileAttachmentArriving() = FileAttachmentArrivingPreview()

@PreviewTest
@ComponentShots
@Composable
fun GroupCallCardLive() = GroupCallCardLivePreview()

@PreviewTest
@ComponentShots
@Composable
fun GroupCallCardInIt() = GroupCallCardInItPreview()

@PreviewTest
@ComponentShots
@Composable
fun GroupCallCardLeft() = GroupCallCardLeftPreview()

@PreviewTest
@ComponentShots
@Composable
fun GroupCallCardEnded() = GroupCallCardEndedPreview()

@PreviewTest
@ComponentShots
@Composable
fun GroupCallCardMissed() = GroupCallCardMissedPreview()

@PreviewTest
@ComponentShots
@Composable
fun LinkPreviewCard() = LinkPreviewCardPreview()

@PreviewTest
@ComponentShots
@Composable
fun LinkPreviewCardHidden() = LinkPreviewCardHiddenPreview()

@PreviewTest
@ComponentShots
@Composable
fun StagedLinkTile() = StagedLinkTilePreview()

@PreviewTest
@ComponentShots
@Composable
fun LinkPreviewLoadingRow() = LinkPreviewLoadingRowPreview()

@PreviewTest
@ComponentShots
@Composable
fun LocationCard() = LocationCardPreview()

@PreviewTest
@ComponentShots
@Composable
fun StagedLocationTileReady() = StagedLocationTileReadyPreview()

@PreviewTest
@ComponentShots
@Composable
fun StagedLocationTileFailed() = StagedLocationTileFailedPreview()

@PreviewTest
@ScreenShots
@Composable
fun MessageDetailsScreen() = MessageDetailsScreenPreview()

@PreviewTest
@ScreenShots
@Composable
fun MessageDetailsScreenReadBy() = MessageDetailsScreenReadByPreview()

@PreviewTest
@ScreenShots
@Composable
fun MessageDetailsScreenDmRead() = MessageDetailsScreenDmReadPreview()

@PreviewTest
@ScreenShots
@Composable
fun MessageDetailsScreenLoraReached() = MessageDetailsScreenLoraReachedPreview()

@PreviewTest
@ScreenShots
@Composable
fun MessageDetailsScreenEmpty() = MessageDetailsScreenEmptyPreview()

@PreviewTest
@ScreenShots
@Composable
fun MessageDetailsScreenDirectLink() = MessageDetailsScreenDirectLinkPreview()

@PreviewTest
@ComponentShots
@Composable
fun StickerTrayEmpty() = StickerTrayEmptyPreview()

@PreviewTest
@ComponentShots
@Composable
fun StickerTraySaved() = StickerTraySavedPreview()

@PreviewTest
@ComponentShots
@Composable
fun StickerTrayPack() = StickerTrayPackPreview()

@PreviewTest
@ComponentShots
@Composable
fun TapToDownloadFile() = TapToDownloadFilePreview()

@PreviewTest
@ComponentShots
@Composable
fun TapToDownloadPhoto() = TapToDownloadPhotoPreview()

@PreviewTest
@ComponentShots
@Composable
fun TapToDownloadBluetoothOnly() = TapToDownloadBluetoothOnlyPreview()

@PreviewTest
@ComponentShots
@Composable
fun TransferCardModelsOffer() = TransferCardModelsOfferPreview()

@PreviewTest
@ComponentShots
@Composable
fun VideoEncodingTile() = VideoEncodingTilePreview()

@PreviewTest
@ComponentShots
@Composable
fun VideoBubbleHeld() = VideoBubbleHeldPreview()

@PreviewTest
@ComponentShots
@Composable
fun VideoBubbleTapToDownload() = VideoBubbleTapToDownloadPreview()
