package org.lattice.screenshot

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.call.CallBarConnectedPreview
import org.lattice.ui.call.CallBarIncomingPreview
import org.lattice.ui.call.CallBarRingingPreview
import org.lattice.ui.call.CallScreenCallerContextPreview
import org.lattice.ui.call.CallScreenCallerLockedPreview
import org.lattice.ui.call.CallScreenCaptionsBehindPreview
import org.lattice.ui.call.CallScreenCaptionsEarpiecePreview
import org.lattice.ui.call.CallScreenCaptionsNoModelPreview
import org.lattice.ui.call.CallScreenCaptionsOffPreview
import org.lattice.ui.call.CallScreenCaptionsPreview
import org.lattice.ui.call.CallScreenConnectedPreview
import org.lattice.ui.call.CallScreenDiagnosticsPreview
import org.lattice.ui.call.CallScreenDroppedPreview
import org.lattice.ui.call.CallScreenEndedPreview
import org.lattice.ui.call.CallScreenHeadsetPreview
import org.lattice.ui.call.CallScreenIncomingPreview
import org.lattice.ui.call.CallScreenLongNameCallerPreview
import org.lattice.ui.call.CallScreenLongNamePreview
import org.lattice.ui.call.CallScreenPoorPreview
import org.lattice.ui.call.CallScreenReconnectingPreview
import org.lattice.ui.call.CallScreenRelayDiagnosticsPreview
import org.lattice.ui.call.CallScreenRingingPreview
import org.lattice.ui.call.CallScreenStrangerPreview
import org.lattice.ui.call.CallScreenUnreachablePreview
import org.lattice.ui.call.CallScreenWalkieCrowdedPreview
import org.lattice.ui.call.CallScreenWalkieDiagnosticsPreview
import org.lattice.ui.call.CallScreenWalkieDirectLinkPreview
import org.lattice.ui.call.CallScreenWalkieGroupMeshPreview
import org.lattice.ui.call.CallScreenWalkieGroupPreview
import org.lattice.ui.call.CallScreenWalkieGroupRelayGapInRangePreview
import org.lattice.ui.call.CallScreenWalkieGroupRelayLockedPreview
import org.lattice.ui.call.CallScreenWalkieGroupTranscriptPreview
import org.lattice.ui.call.CallScreenWalkieGroupUnlinkedPreview
import org.lattice.ui.call.CallScreenWalkieHandsFreePreview
import org.lattice.ui.call.CallScreenWalkieHandsFreeTalkingPreview
import org.lattice.ui.call.CallScreenWalkieHeadsetPreview
import org.lattice.ui.call.CallScreenWalkieMeshPreview
import org.lattice.ui.call.CallScreenWalkiePreview
import org.lattice.ui.call.CallScreenWalkieTranscriptDownloadingPreview
import org.lattice.ui.call.CallScreenWalkieTranscriptNoModelPreview
import org.lattice.ui.call.CallScreenWalkieTranscriptPreview
import org.lattice.ui.call.CallScreenWalkieUnlinkedPreview
import org.lattice.ui.call.ParticipantStripCrowdedPreview
import org.lattice.ui.call.ParticipantStripPreview

// Screenshot tests over the previews in `ui.call`.

@PreviewTest
@ScreenShots
@Composable
fun CallScreenIncoming() = CallScreenIncomingPreview()

@PreviewTest
@ScreenShots
@Composable
fun CallScreenLongName() = CallScreenLongNamePreview()

@PreviewTest
@Preview(name = "Light", showBackground = true, device = "spec:width=411dp,height=891dp", locale = ENGLISH)
@Preview(
    name = "Dark",
    showBackground = true,
    device = "spec:width=411dp,height=891dp",
    locale = ENGLISH,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Preview(name = "LongText", showBackground = true, device = "spec:width=411dp,height=891dp", locale = LONG_TEXT)
@Preview(name = "Rtl", showBackground = true, device = "spec:width=411dp,height=891dp", locale = RIGHT_TO_LEFT)
@Preview(name = "Small", showBackground = true, device = "spec:width=360dp,height=640dp", locale = ENGLISH)
@Preview(name = "SmallLongText", showBackground = true, device = "spec:width=360dp,height=640dp", locale = LONG_TEXT)
@Composable
fun CallScreenCallerContext() = CallScreenCallerContextPreview()

@PreviewTest
@ScreenShots
@Composable
fun CallScreenCallerLocked() = CallScreenCallerLockedPreview()

@PreviewTest
@ScreenShots
@Composable
fun CallScreenStranger() = CallScreenStrangerPreview()

@PreviewTest
@ScreenShots
@Composable
fun CallScreenRinging() = CallScreenRingingPreview()

@PreviewTest
@ScreenShots
@Composable
fun CallScreenConnected() = CallScreenConnectedPreview()

@PreviewTest
@ScreenShots
@Composable
fun CallScreenHeadset() = CallScreenHeadsetPreview()

@PreviewTest
@ScreenShots
@Composable
fun CallScreenPoor() = CallScreenPoorPreview()

@PreviewTest
@Preview(name = "Light", showBackground = true, device = "spec:width=411dp,height=810dp", locale = ENGLISH)
@Preview(name = "LongText", showBackground = true, device = "spec:width=411dp,height=810dp", locale = LONG_TEXT)
@Preview(name = "Rtl", showBackground = true, device = "spec:width=411dp,height=810dp", locale = RIGHT_TO_LEFT)
@Composable
fun CallScreenLongNameCaller() = CallScreenLongNameCallerPreview()

@PreviewTest
@ScreenShots
@Composable
fun CallScreenRelayDiagnostics() = CallScreenRelayDiagnosticsPreview()

@PreviewTest
@ScreenShots
@Composable
fun CallScreenDiagnostics() = CallScreenDiagnosticsPreview()

@PreviewTest
@ScreenShots
@Composable
fun CallScreenUnreachable() = CallScreenUnreachablePreview()

@PreviewTest
@ScreenShots
@Composable
fun CallScreenEnded() = CallScreenEndedPreview()

@PreviewTest
@ScreenShots
@Composable
fun CallScreenReconnecting() = CallScreenReconnectingPreview()

@PreviewTest
@ScreenShots
@Composable
fun CallScreenDropped() = CallScreenDroppedPreview()

@PreviewTest
@ScreenShots
@Composable
fun CallScreenWalkie() = CallScreenWalkiePreview()

@PreviewTest
@ScreenShots
@Composable
fun CallScreenWalkieHandsFree() = CallScreenWalkieHandsFreePreview()

@PreviewTest
@ScreenShots
@Composable
fun CallScreenWalkieHandsFreeTalking() = CallScreenWalkieHandsFreeTalkingPreview()

@PreviewTest
@ScreenShots
@Composable
fun CallScreenWalkieHeadset() = CallScreenWalkieHeadsetPreview()

@PreviewTest
@ScreenShots
@Composable
fun CallScreenWalkieUnlinked() = CallScreenWalkieUnlinkedPreview()

@PreviewTest
@ScreenShots
@Composable
fun CallScreenWalkieMesh() = CallScreenWalkieMeshPreview()

@PreviewTest
@ScreenShots
@Composable
fun CallScreenWalkieDirectLink() = CallScreenWalkieDirectLinkPreview()

@PreviewTest
@Preview(name = "Light", showBackground = true, device = "spec:width=411dp,height=891dp", locale = ENGLISH)
@Preview(name = "LongText", showBackground = true, device = "spec:width=411dp,height=891dp", locale = LONG_TEXT)
@Preview(name = "Rtl", showBackground = true, device = "spec:width=411dp,height=891dp", locale = RIGHT_TO_LEFT)
@Preview(name = "Small", showBackground = true, device = "spec:width=360dp,height=640dp", locale = ENGLISH)
@Preview(name = "SmallLongText", showBackground = true, device = "spec:width=360dp,height=640dp", locale = LONG_TEXT)
@Composable
fun CallScreenWalkieCrowded() = CallScreenWalkieCrowdedPreview()

@PreviewTest
@ScreenShots
@Composable
fun CallScreenWalkieGroup() = CallScreenWalkieGroupPreview()

@PreviewTest
@Preview(name = "Light", showBackground = true, device = "spec:width=411dp,height=891dp", locale = ENGLISH)
@Preview(name = "LongText", showBackground = true, device = "spec:width=411dp,height=891dp", locale = LONG_TEXT)
@Preview(name = "Rtl", showBackground = true, device = "spec:width=411dp,height=891dp", locale = RIGHT_TO_LEFT)
@Preview(name = "Small", showBackground = true, device = "spec:width=360dp,height=640dp", locale = ENGLISH)
@Preview(name = "SmallLongText", showBackground = true, device = "spec:width=360dp,height=640dp", locale = LONG_TEXT)
@Composable
fun CallScreenWalkieGroupUnlinked() = CallScreenWalkieGroupUnlinkedPreview()

@PreviewTest
@Preview(name = "Light", showBackground = true, device = "spec:width=411dp,height=891dp", locale = ENGLISH)
@Preview(name = "LongText", showBackground = true, device = "spec:width=411dp,height=891dp", locale = LONG_TEXT)
@Preview(name = "Rtl", showBackground = true, device = "spec:width=411dp,height=891dp", locale = RIGHT_TO_LEFT)
@Preview(name = "Small", showBackground = true, device = "spec:width=360dp,height=640dp", locale = ENGLISH)
@Preview(name = "SmallLongText", showBackground = true, device = "spec:width=360dp,height=640dp", locale = LONG_TEXT)
@Composable
fun CallScreenWalkieGroupTranscript() = CallScreenWalkieGroupTranscriptPreview()

@PreviewTest
@ScreenShots
@Composable
fun CallScreenWalkieGroupMesh() = CallScreenWalkieGroupMeshPreview()

@PreviewTest
@Preview(name = "Light", showBackground = true, device = "spec:width=411dp,height=891dp", locale = ENGLISH)
@Preview(name = "LongText", showBackground = true, device = "spec:width=411dp,height=891dp", locale = LONG_TEXT)
@Preview(name = "Rtl", showBackground = true, device = "spec:width=411dp,height=891dp", locale = RIGHT_TO_LEFT)
@Preview(name = "Small", showBackground = true, device = "spec:width=360dp,height=640dp", locale = ENGLISH)
@Preview(name = "SmallLongText", showBackground = true, device = "spec:width=360dp,height=640dp", locale = LONG_TEXT)
@Composable
fun CallScreenWalkieGroupRelayLocked() = CallScreenWalkieGroupRelayLockedPreview()

@PreviewTest
@ScreenShots
@Composable
fun CallScreenWalkieGroupRelayGapInRange() = CallScreenWalkieGroupRelayGapInRangePreview()

@PreviewTest
@ScreenShots
@Composable
fun CallScreenWalkieDiagnostics() = CallScreenWalkieDiagnosticsPreview()

@PreviewTest
@ScreenShots
@Composable
fun CallScreenWalkieTranscript() = CallScreenWalkieTranscriptPreview()

@PreviewTest
@ScreenShots
@Composable
fun CallScreenWalkieTranscriptNoModel() = CallScreenWalkieTranscriptNoModelPreview()

@PreviewTest
@ScreenShots
@Composable
fun CallScreenWalkieTranscriptDownloading() = CallScreenWalkieTranscriptDownloadingPreview()

@PreviewTest
@ScreenShots
@Composable
fun CallScreenCaptions() = CallScreenCaptionsPreview()

@PreviewTest
@ScreenShots
@Composable
fun CallScreenCaptionsOff() = CallScreenCaptionsOffPreview()

@PreviewTest
@ScreenShots
@Composable
fun CallScreenCaptionsEarpiece() = CallScreenCaptionsEarpiecePreview()

@PreviewTest
@ScreenShots
@Composable
fun CallScreenCaptionsNoModel() = CallScreenCaptionsNoModelPreview()

@PreviewTest
@ScreenShots
@Composable
fun CallScreenCaptionsBehind() = CallScreenCaptionsBehindPreview()

@PreviewTest
@ComponentShots
@Composable
fun CallBarConnected() = CallBarConnectedPreview()

@PreviewTest
@ComponentShots
@Composable
fun CallBarRinging() = CallBarRingingPreview()

@PreviewTest
@ComponentShots
@Composable
fun CallBarIncoming() = CallBarIncomingPreview()

@PreviewTest
@ComponentShots
@Composable
fun ParticipantStrip() = ParticipantStripPreview()

@PreviewTest
@ComponentShots
@Composable
fun ParticipantStripCrowded() = ParticipantStripCrowdedPreview()
