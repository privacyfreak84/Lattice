package org.lattice.screenshot

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.group.GroupDetailsScreenPreview
import org.lattice.ui.group.MemberRowOnlinePreview
import org.lattice.ui.group.MemberRowSelfPreview
import org.lattice.ui.group.RenameGroupDialogPreview

// Screenshot tests over the previews in `ui.group`.

@PreviewTest
@ScreenShots
@Composable
fun GroupDetailsScreen() = GroupDetailsScreenPreview()

@PreviewTest
@ComponentShots
@Composable
fun MemberRowSelf() = MemberRowSelfPreview()

@PreviewTest
@ComponentShots
@Composable
fun MemberRowOnline() = MemberRowOnlinePreview()

@PreviewTest
@ComponentShots
@Composable
fun RenameGroupDialog() = RenameGroupDialogPreview()
