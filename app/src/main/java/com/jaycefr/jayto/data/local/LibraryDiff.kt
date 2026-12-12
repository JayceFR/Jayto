package com.jaycefr.jayto.data.local

import com.jaycefr.jayto.data.local.entities.ScannedSong
import com.jaycefr.jayto.data.local.entities.SongEntity
import com.jaycefr.jayto.data.local.entities.toNewEntity
import com.jaycefr.jayto.data.local.entities.toScanned

/** The writes needed to bring the saved library in line with a scan. */
data class LibraryDiff(
    val added: List<SongEntity>,
    val changed: List<ScannedSong>,
    val removedIds: List<Long>
)

/** Compares the saved library with what is on the phone. New songs go to the end of the list. */
fun diffLibrary(saved: List<SongEntity>, found: List<ScannedSong>): LibraryDiff {
    val savedById = saved.associateBy { it.id }
    var nextOrder = (saved.maxOfOrNull { it.customOrder } ?: -1) + 1

    val added = mutableListOf<SongEntity>()
    val changed = mutableListOf<ScannedSong>()
    for (song in found) {
        val existing = savedById[song.id]
        if (existing == null) {
            added += song.toNewEntity(customOrder = nextOrder++)
        } else {
            val update = if (existing.hasDownloadedArt) song.copy(artworkUri = existing.artworkUri) else song
            if (update != existing.toScanned()) changed += update
        }
    }

    val foundIds = found.mapTo(HashSet()) { it.id }
    return LibraryDiff(added, changed, saved.map { it.id }.filterNot { it in foundIds })
}

/** Art the user picked is saved as a file; art from the phone's library is a content:// uri. */
private val SongEntity.hasDownloadedArt: Boolean
    get() = artworkUri?.startsWith("file:") == true
