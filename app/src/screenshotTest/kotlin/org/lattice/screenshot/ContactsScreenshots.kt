package org.lattice.screenshot

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import org.lattice.ui.contacts.ContactRowSelectedOnlinePreview
import org.lattice.ui.contacts.ContactRowUnselectedOfflinePreview
import org.lattice.ui.contacts.ContactsScreenEmptyPreview
import org.lattice.ui.contacts.ContactsScreenLoadingPreview
import org.lattice.ui.contacts.ContactsScreenPreview

// Screenshot tests over the previews in `ui.contacts`.

@PreviewTest
@ScreenShots
@Composable
fun ContactsScreen() = ContactsScreenPreview()

@PreviewTest
@ScreenShots
@Composable
fun ContactsScreenEmpty() = ContactsScreenEmptyPreview()

@PreviewTest
@ScreenShots
@Composable
fun ContactsScreenLoading() = ContactsScreenLoadingPreview()

@PreviewTest
@ComponentShots
@Composable
fun ContactRowSelectedOnline() = ContactRowSelectedOnlinePreview()

@PreviewTest
@ComponentShots
@Composable
fun ContactRowUnselectedOffline() = ContactRowUnselectedOfflinePreview()
