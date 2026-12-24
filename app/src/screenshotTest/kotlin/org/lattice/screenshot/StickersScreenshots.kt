package org.lattice.screenshot

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.stickers.StickerPackImportAddingPreview
import org.lattice.ui.stickers.StickerPackImportAskPreview
import org.lattice.ui.stickers.StickerPackImportCheckingPreview
import org.lattice.ui.stickers.StickerPackImportLandscapePreview
import org.lattice.ui.stickers.StickerPackImportLongestPreview
import org.lattice.ui.stickers.StickerPacksEmptyPreview
import org.lattice.ui.stickers.StickerPacksScreenPreview

// Screenshot tests over the previews in `ui.stickers`.

@PreviewTest
@ScreenShots
@Composable
fun StickerPackImportAsk() = StickerPackImportAskPreview()

@PreviewTest
@Preview(name = "Light", showBackground = true, device = "spec:width=411dp,height=891dp", locale = ENGLISH)
@Preview(name = "LongText", showBackground = true, device = "spec:width=411dp,height=891dp", locale = LONG_TEXT)
@Preview(name = "Rtl", showBackground = true, device = "spec:width=411dp,height=891dp", locale = RIGHT_TO_LEFT)
@Preview(name = "Small", showBackground = true, device = "spec:width=360dp,height=640dp", locale = ENGLISH)
@Preview(name = "SmallLongText", showBackground = true, device = "spec:width=360dp,height=640dp", locale = LONG_TEXT)
@Composable
fun StickerPackImportLongest() = StickerPackImportLongestPreview()

@PreviewTest
@Preview(name = "Light", showBackground = true, device = "spec:width=640dp,height=360dp", locale = ENGLISH)
@Preview(name = "LongText", showBackground = true, device = "spec:width=640dp,height=360dp", locale = LONG_TEXT)
@Preview(name = "Rtl", showBackground = true, device = "spec:width=640dp,height=360dp", locale = RIGHT_TO_LEFT)
@Composable
fun StickerPackImportLandscape() = StickerPackImportLandscapePreview()

@PreviewTest
@ScreenShots
@Composable
fun StickerPackImportChecking() = StickerPackImportCheckingPreview()

@PreviewTest
@ScreenShots
@Composable
fun StickerPackImportAdding() = StickerPackImportAddingPreview()

@PreviewTest
@ScreenShots
@Composable
fun StickerPacksScreen() = StickerPacksScreenPreview()

@PreviewTest
@ScreenShots
@Composable
fun StickerPacksEmpty() = StickerPacksEmptyPreview()
