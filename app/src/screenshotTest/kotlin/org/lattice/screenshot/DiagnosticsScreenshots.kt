package org.lattice.screenshot

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.diagnostics.AdvertDebugSectionPreview
import org.lattice.ui.diagnostics.BleLinkCapRowPreview
import org.lattice.ui.diagnostics.BlePhyModeRowPreview
import org.lattice.ui.diagnostics.CrashLogScreenEmptyPreview
import org.lattice.ui.diagnostics.CrashLogScreenPreview
import org.lattice.ui.diagnostics.CrashRowPreview
import org.lattice.ui.diagnostics.DiagnosticsRowsPreview
import org.lattice.ui.diagnostics.DiagnosticsScreenEmptyDegradedPreview
import org.lattice.ui.diagnostics.DiagnosticsScreenPopulatedPreview
import org.lattice.ui.diagnostics.DiagnosticsScreenSelectingPreview
import org.lattice.ui.diagnostics.FieldLogScreenOffPreview
import org.lattice.ui.diagnostics.FieldLogScreenPreview
import org.lattice.ui.diagnostics.KnownActionsPreview
import org.lattice.ui.diagnostics.KnownRowSelectablePreview
import org.lattice.ui.diagnostics.KnownRowsSelectingPreview
import org.lattice.ui.diagnostics.MeshControlsSectionDegradedPreview
import org.lattice.ui.diagnostics.MeshControlsSectionHealthyPreview
import org.lattice.ui.diagnostics.MeshControlsSectionLocationOffPreview
import org.lattice.ui.diagnostics.MeshControlsSectionUnavailableBleOnlyPreview
import org.lattice.ui.diagnostics.MeshControlsSectionUnavailablePreview
import org.lattice.ui.diagnostics.MetricsSectionEmptyPreview
import org.lattice.ui.diagnostics.MetricsSectionPopulatedPreview
import org.lattice.ui.diagnostics.NodeRowAllChipsPreview
import org.lattice.ui.diagnostics.NodeRowCodedPreview
import org.lattice.ui.diagnostics.NodeRowDirectLinkPreview
import org.lattice.ui.diagnostics.NodeRowDirectPreview
import org.lattice.ui.diagnostics.NodeRowIndirectPreview
import org.lattice.ui.diagnostics.NodeRowPlainLinkPreview
import org.lattice.ui.diagnostics.NodeRowRelayPreview
import org.lattice.ui.diagnostics.SelfSectionPreview
import org.lattice.ui.diagnostics.TransportsSectionAbsentPreview
import org.lattice.ui.diagnostics.TransportsSectionPreview

// Screenshot tests over the previews in `ui.diagnostics`.

@PreviewTest
@ScreenShots
@Composable
fun CrashLogScreen() = CrashLogScreenPreview()

@PreviewTest
@ScreenShots
@Composable
fun CrashLogScreenEmpty() = CrashLogScreenEmptyPreview()

@PreviewTest
@ComponentShots
@Composable
fun SelfSection() = SelfSectionPreview()

@PreviewTest
@ComponentShots
@Composable
fun MeshControlsSectionHealthy() = MeshControlsSectionHealthyPreview()

@PreviewTest
@ComponentShots
@Composable
fun MeshControlsSectionDegraded() = MeshControlsSectionDegradedPreview()

@PreviewTest
@ComponentShots
@Composable
fun MeshControlsSectionLocationOff() = MeshControlsSectionLocationOffPreview()

@PreviewTest
@ComponentShots
@Composable
fun MeshControlsSectionUnavailable() = MeshControlsSectionUnavailablePreview()

@PreviewTest
@ComponentShots
@Composable
fun MeshControlsSectionUnavailableBleOnly() = MeshControlsSectionUnavailableBleOnlyPreview()

@PreviewTest
@ComponentShots
@Composable
fun MetricsSectionPopulated() = MetricsSectionPopulatedPreview()

@PreviewTest
@ComponentShots
@Composable
fun AdvertDebugSection() = AdvertDebugSectionPreview()

@PreviewTest
@ComponentShots
@Composable
fun MetricsSectionEmpty() = MetricsSectionEmptyPreview()

@PreviewTest
@ComponentShots
@Composable
fun TransportsSection() = TransportsSectionPreview()

@PreviewTest
@ComponentShots
@Composable
fun TransportsSectionAbsent() = TransportsSectionAbsentPreview()

@PreviewTest
@ComponentShots
@Composable
fun NodeRowDirect() = NodeRowDirectPreview()

@PreviewTest
@ComponentShots
@Composable
fun NodeRowPlainLink() = NodeRowPlainLinkPreview()

@PreviewTest
@ComponentShots
@Composable
fun NodeRowAllChips() = NodeRowAllChipsPreview()

@PreviewTest
@ComponentShots
@Composable
fun NodeRowDirectLink() = NodeRowDirectLinkPreview()

@PreviewTest
@ComponentShots
@Composable
fun NodeRowCoded() = NodeRowCodedPreview()

@PreviewTest
@ComponentShots
@Composable
fun NodeRowIndirect() = NodeRowIndirectPreview()

@PreviewTest
@ComponentShots
@Composable
fun NodeRowRelay() = NodeRowRelayPreview()

@PreviewTest
@ComponentShots
@Composable
fun KnownRowSelectable() = KnownRowSelectablePreview()

@PreviewTest
@ComponentShots
@Composable
fun KnownRowsSelecting() = KnownRowsSelectingPreview()

@PreviewTest
@ComponentShots
@Composable
fun KnownActions() = KnownActionsPreview()

@PreviewTest
@ScreenShots
@Composable
fun DiagnosticsScreenSelecting() = DiagnosticsScreenSelectingPreview()

@PreviewTest
@ComponentShots
@Composable
fun DiagnosticsRows() = DiagnosticsRowsPreview()

@PreviewTest
@ComponentShots
@Composable
fun CrashRow() = CrashRowPreview()

@PreviewTest
@ScreenShots
@Composable
fun DiagnosticsScreenPopulated() = DiagnosticsScreenPopulatedPreview()

@PreviewTest
@ScreenShots
@Composable
fun DiagnosticsScreenEmptyDegraded() = DiagnosticsScreenEmptyDegradedPreview()

@PreviewTest
@ComponentShots
@Composable
fun BleLinkCapRow() = BleLinkCapRowPreview()

@PreviewTest
@ComponentShots
@Composable
fun BlePhyModeRow() = BlePhyModeRowPreview()

@PreviewTest
@ScreenShots
@Composable
fun FieldLogScreen() = FieldLogScreenPreview()

@PreviewTest
@ScreenShots
@Composable
fun FieldLogScreenOff() = FieldLogScreenOffPreview()
