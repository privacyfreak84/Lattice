package org.lattice.ui.stickers

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.lattice.data.AttachmentStore
import org.lattice.data.sticker.Replaced
import org.lattice.data.sticker.StickerPackCaller
import org.lattice.data.sticker.StickerPackContract
import org.lattice.data.sticker.StickerPackContract.Result
import org.lattice.data.sticker.StickerPackEntity
import org.lattice.data.sticker.StickerPackImporter
import org.lattice.data.sticker.StickerPackItemEntity
import org.lattice.data.sticker.StickerPackStore
import org.lattice.data.sticker.StickerSourceRead
import org.lattice.data.sticker.StickerSourceReader
import org.lattice.ui.StorageGate
import org.lattice.ui.stickers.StickerPackImportViewModel.State

/**
 * The consent's states (ADR 2026-12.xhy9): it asks only once storage is open, Add reads and keeps, and Back while a
 * provider stalls ends the request declined with nothing kept.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class StickerPackImportViewModelTest {
    private val main = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(main)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val caller = StickerPackCaller("com.example", certSha256 = "aa", label = "Example Stickers", lineage = setOf("aa"))
    private val request =
        StickerPackContract.Request(
            packId = "garden",
            version = 1,
            title = "Garden friends",
            publisher = "Example Studio",
            stickers = listOf(StickerPackContract.RequestedSticker("s0", "Sticker", "content://p/s0")),
        )

    private val stored = mutableListOf<StickerPackEntity>()
    private val store =
        object : StickerPackStore {
            override suspend fun held(packKey: String): StickerPackEntity? = null

            override suspend fun replace(
                pack: StickerPackEntity,
                items: List<StickerPackItemEntity>,
                veto: (held: StickerPackEntity?) -> StickerPackImporter.Outcome?,
            ): Replaced {
                stored += pack
                return Replaced.Stored(previous = null)
            }
        }

    private fun viewModel(
        store: StickerPackStore = this.store,
        reader: StickerSourceReader,
    ): StickerPackImportViewModel {
        val gate = StorageGate(scope = CoroutineScope(main), openStorage = {}, io = main)
        val importer =
            StickerPackImporter(
                store = store,
                reader = reader,
                door = { AttachmentStore.StickerBytes("image/webp", it, animated = false) },
                work = main,
            )
        return StickerPackImportViewModel(request, caller, gate, importer = { importer })
    }

    @Test
    fun itAsksOnceStorageIsOpenAndAddKeepsThePack() =
        runTest(main) {
            val vm = viewModel { _, _ -> StickerSourceRead.Bytes(byteArrayOf(1)) }
            assertEquals(State.Checking, vm.state.value)
            advanceUntilIdle()
            assertEquals(State.Asking(update = false), vm.state.value)

            vm.add()
            advanceUntilIdle()

            assertEquals(Result.Added, (vm.state.value as State.Done).outcome.result)
            assertEquals(listOf("com.example/garden"), stored.map { it.packKey })
        }

    @Test
    fun backWhileAProviderStallsStopsTheImportDeclinesAndKeepsNothing() =
        runTest(main) {
            val reading = CompletableDeferred<Unit>()
            val release = CompletableDeferred<ByteArray>()
            val vm =
                viewModel { _, _ ->
                    reading.complete(Unit)
                    StickerSourceRead.Bytes(release.await())
                }
            advanceUntilIdle()
            vm.add()
            // runCurrent, not advanceUntilIdle: the person presses Back now, long before the import's own deadline.
            runCurrent()
            assertTrue("the read started", reading.isCompleted)
            assertEquals(State.Adding, vm.state.value)

            vm.decline()
            advanceUntilIdle()
            // The slow provider answers after all: an import Back did not stop would keep the pack now.
            release.complete(byteArrayOf(1))
            advanceUntilIdle()

            assertEquals(Result.Declined, (vm.state.value as State.Done).outcome.result)
            assertTrue("nothing kept", stored.isEmpty())
        }

    @Test
    fun aBackThatLandsWhileThePackIsBeingStoredReportsThePackKept() =
        runTest(main) {
            val writing = CompletableDeferred<Unit>()
            val finish = CompletableDeferred<Unit>()
            val slowStore =
                object : StickerPackStore {
                    override suspend fun held(packKey: String): StickerPackEntity? = null

                    override suspend fun replace(
                        pack: StickerPackEntity,
                        items: List<StickerPackItemEntity>,
                        veto: (held: StickerPackEntity?) -> StickerPackImporter.Outcome?,
                    ): Replaced {
                        writing.complete(Unit)
                        finish.await()
                        stored += pack
                        return Replaced.Stored(previous = null)
                    }
                }
            val vm = viewModel(slowStore) { _, _ -> StickerSourceRead.Bytes(byteArrayOf(1)) }
            advanceUntilIdle()
            vm.add()
            advanceUntilIdle()
            assertTrue(writing.isCompleted)

            vm.decline()
            finish.complete(Unit)
            advanceUntilIdle()

            assertEquals("the write ran to its end", 1, stored.size)
            assertEquals("and the caller hears so", Result.Added, (vm.state.value as State.Done).outcome.result)
        }

    @Test
    fun aDecisionOnceMadeIsNotUndoneByALateDecline() =
        runTest(main) {
            val vm = viewModel { _, _ -> StickerSourceRead.Bytes(byteArrayOf(1)) }
            advanceUntilIdle()
            vm.add()
            advanceUntilIdle()
            vm.decline()
            assertEquals(Result.Added, (vm.state.value as State.Done).outcome.result)
        }
}
