package com.jaycefr.jayto.data.local

import com.jaycefr.jayto.data.local.entities.ScannedSong
import com.jaycefr.jayto.data.local.entities.toNewEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryDiffTest {

    private fun scanned(id: Long, title: String = "Song $id") = ScannedSong(
        id = id, title = title, artist = "Artist", album = "Album", duration = 1_000,
        fileUri = "/music/$id.mp3", artworkUri = "content://media/external/audio/albumart/1",
        trackNumber = 1, discNumber = 0, dateAdded = 1, dateModified = 1
    )

    @Test
    fun `first scan adds everything in scan order`() {
        val diff = diffLibrary(saved = emptyList(), found = listOf(scanned(7), scanned(3)))

        assertEquals(listOf(7L to 0, 3L to 1), diff.added.map { it.id to it.customOrder })
        assertTrue(diff.changed.isEmpty())
        assertTrue(diff.removedIds.isEmpty())
    }

    @Test
    fun `unchanged library needs no writes even when the user has edited their data`() {
        val saved = listOf(
            scanned(1).toNewEntity(4).copy(playCount = 9, lastPlayed = 5, isFavorite = true),
            scanned(2).toNewEntity(0).copy(isHidden = true)
        )

        val diff = diffLibrary(saved, listOf(scanned(1), scanned(2)))

        assertEquals(LibraryDiff(emptyList(), emptyList(), emptyList()), diff)
    }

    @Test
    fun `only new, edited and deleted songs are written`() {
        val saved = listOf(1L, 2L, 3L).mapIndexed { i, id -> scanned(id).toNewEntity(i) }

        val diff = diffLibrary(saved, listOf(scanned(1), scanned(2, "Renamed"), scanned(4)))

        assertEquals(listOf(4L to 3), diff.added.map { it.id to it.customOrder })
        assertEquals(listOf(scanned(2, "Renamed")), diff.changed)
        assertEquals(listOf(3L), diff.removedIds)
    }

    @Test
    fun `downloaded art survives a rescan`() {
        val art = "file:///storage/album_art_1.jpg"
        val saved = listOf(scanned(1).toNewEntity(0).copy(artworkUri = art))

        assertTrue(diffLibrary(saved, listOf(scanned(1))).changed.isEmpty())
        assertEquals(art, diffLibrary(saved, listOf(scanned(1, "Renamed"))).changed.single().artworkUri)
    }

    @Test
    fun `phone art is refreshed when it changes`() {
        val saved = listOf(scanned(1).toNewEntity(0))
        val found = scanned(1).copy(artworkUri = "content://media/external/audio/albumart/2")

        assertEquals(listOf(found), diffLibrary(saved, listOf(found)).changed)
    }
}
