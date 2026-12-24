package org.lattice.screenshot

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.translate.DraftTranslateHintPreview
import org.lattice.ui.translate.DraftTranslateReadsHintPreview
import org.lattice.ui.translate.DraftTranslatedGuessedPreview
import org.lattice.ui.translate.DraftTranslatedPreview
import org.lattice.ui.translate.TranslateIntoRowPreview
import org.lattice.ui.translate.TranslationBlockNeedsModelPreview
import org.lattice.ui.translate.TranslationBlockTranslatingPreview
import org.lattice.ui.translate.TranslationToggleGuessedPreview
import org.lattice.ui.translate.TranslationToggleOriginalPreview
import org.lattice.ui.translate.TranslationToggleTranslatedPreview

// Screenshot tests over the previews in `ui.translate`.

@PreviewTest
@ComponentShots
@Composable
fun DraftTranslateHint() = DraftTranslateHintPreview()

@PreviewTest
@ComponentShots
@Composable
fun DraftTranslateReadsHint() = DraftTranslateReadsHintPreview()

@PreviewTest
@ComponentShots
@Composable
fun DraftTranslatedGuessed() = DraftTranslatedGuessedPreview()

@PreviewTest
@ComponentShots
@Composable
fun DraftTranslated() = DraftTranslatedPreview()

@PreviewTest
@ComponentShots
@Composable
fun TranslateIntoRow() = TranslateIntoRowPreview()

@PreviewTest
@ComponentShots
@Composable
fun TranslationToggleTranslated() = TranslationToggleTranslatedPreview()

@PreviewTest
@ComponentShots
@Composable
fun TranslationToggleGuessed() = TranslationToggleGuessedPreview()

@PreviewTest
@ComponentShots
@Composable
fun TranslationToggleOriginal() = TranslationToggleOriginalPreview()

@PreviewTest
@ComponentShots
@Composable
fun TranslationBlockTranslating() = TranslationBlockTranslatingPreview()

@PreviewTest
@ComponentShots
@Composable
fun TranslationBlockNeedsModel() = TranslationBlockNeedsModelPreview()
