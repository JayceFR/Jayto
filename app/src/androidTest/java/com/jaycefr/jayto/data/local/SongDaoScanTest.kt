package com.jaycefr.jayto.data.local

import androidx.room.InvalidationTracker
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jaycefr.jayto.data.local.entities.ScannedSong
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.atomic.AtomicInteger

/** Checks against real Room/SQLite that a scan reloads the lists only when something changed. */
@RunWith(AndroidJUnit4::class)
class SongDaoScanTest {

    private lateinit var db: JaytoDatabase
    private val dao get() = db.songDao()
    private val reloads = AtomicInteger()

    private fun scanned(id: Long, title: String = "Song $id") = ScannedSong(
        id = id, title = title, artist = "Artist", album = "Album", duration = 1_000,
        fileUri = "/music/$id.mp3", artworkUri = null,
        trackNumber = 1, discNumber = 0, dateAdded = 1, dateModified = 1
    )

    /** Room reports changes asynchronously, shortly after the commit. */
    private suspend fun reloadsDuring(block: suspend () -> Unit): Int {
        delay(SETTLE_MS)
        reloads.set(0)
        block()
        delay(SETTLE_MS)
        return reloads.get()
    }

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, JaytoDatabase::class.java).build()
        db.invalidationTracker.addObserver(object : InvalidationTracker.Observer("songs") {
            override fun onInvalidated(tables: Set<String>) {
                reloads.incrementAndGet()
            }
        })
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun unchangedScanDoesNotReload() = runBlocking {
        val library = (1L..2_000L).map { scanned(it) }
        assertEquals(1, reloadsDuring { dao.applyScan(library) })
        assertEquals(0, reloadsDuring { dao.applyScan(library) })
    }

    @Test
    fun mixedChangesReloadOnceAndKeepUserData() = runBlocking {
        dao.applyScan((1L..2_000L).map { scanned(it) })
        dao.updateFavorite(1, true)
        dao.incrementPlayCount(1, 42)

        val next = listOf(scanned(1, "Renamed"), scanned(5_000))
        assertEquals(1, reloadsDuring { dao.applyScan(next) })

        val saved = dao.getAllSongsList().associateBy { it.id }
        assertEquals(setOf(1L, 5_000L), saved.keys)
        val song = saved.getValue(1)
        assertEquals("Renamed", song.title)
        assertTrue(song.isFavorite)
        assertEquals(1, song.playCount)
        assertEquals(0, song.customOrder)
    }

    private companion object {
        const val SETTLE_MS = 500L
    }
}
