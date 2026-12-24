package org.lattice.screenshot

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.voice.VoiceNoteArrivingPreview
import org.lattice.ui.voice.VoiceNoteBubblePreview
import org.lattice.ui.voice.VoiceNoteLoadingPreview
import org.lattice.ui.voice.VoiceNoteTranscribeOfferPreview
import org.lattice.ui.voice.VoiceNoteTranscribedPreview
import org.lattice.ui.voice.VoiceNoteTranscribingPreview
import org.lattice.ui.voice.VoiceRecordingBarFinishingPreview
import org.lattice.ui.voice.VoiceRecordingBarLockedPreview
import org.lattice.ui.voice.VoiceRecordingBarPreview
import org.lattice.ui.voice.VoiceRecordingBarStartingPreview

// Screenshot tests over the previews in `ui.voice`.

@PreviewTest
@ComponentShots
@Composable
fun VoiceNoteBubble() = VoiceNoteBubblePreview()

@PreviewTest
@ComponentShots
@Composable
fun VoiceNoteLoading() = VoiceNoteLoadingPreview()

@PreviewTest
@ComponentShots
@Composable
fun VoiceNoteArriving() = VoiceNoteArrivingPreview()

@PreviewTest
@ComponentShots
@Composable
fun VoiceRecordingBar() = VoiceRecordingBarPreview()

@PreviewTest
@ComponentShots
@Composable
fun VoiceRecordingBarStarting() = VoiceRecordingBarStartingPreview()

@PreviewTest
@ComponentShots
@Composable
fun VoiceRecordingBarFinishing() = VoiceRecordingBarFinishingPreview()

@PreviewTest
@ComponentShots
@Composable
fun VoiceRecordingBarLocked() = VoiceRecordingBarLockedPreview()

@PreviewTest
@ComponentShots
@Composable
fun VoiceNoteTranscribed() = VoiceNoteTranscribedPreview()

@PreviewTest
@ComponentShots
@Composable
fun VoiceNoteTranscribing() = VoiceNoteTranscribingPreview()

@PreviewTest
@ComponentShots
@Composable
fun VoiceNoteTranscribeOffer() = VoiceNoteTranscribeOfferPreview()
