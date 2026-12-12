package com.jaycefr.jayto.domain.repository

import com.jaycefr.jayto.domain.model.Song
import kotlinx.coroutines.flow.Flow

interface SongRepository {
    fun getAllSongs(): Flow<List<Song>>
    fun getPagedSongs(query: String = ""): Flow<androidx.paging.PagingData<Song>>
    suspend fun getSongsWindow(offset: Int, limit: Int, query: String = ""): List<Song>
    suspend fun getSongPosition(song: Song, query: String = ""): Int
    suspend fun moveSong(fromId: Long, toId: Long)
    fun getRecentlyPlayed(): Flow<List<Song>>
    fun getMostPlayed(): Flow<List<Song>>
    fun getFavoriteSongs(): Flow<List<Song>>
    fun getAllAlbums(): Flow<List<String>>
    fun getSongsByAlbum(albumName: String): Flow<List<Song>>
    fun getAllArtists(): Flow<List<String>>
    fun getSongsByArtist(artistName: String): Flow<List<Song>>
    
    suspend fun getSongById(id: Long): Song?
    /** True while there is at least one song to list. */
    fun hasVisibleSongs(): Flow<Boolean>

    /** Brings the saved library in line with the phone. Go through LibraryScanner rather than calling this. */
    suspend fun scanLocalSongs()
    suspend fun toggleFavorite(id: Long, isFavorite: Boolean)
    suspend fun toggleHidden(id: Long, isHidden: Boolean)
    suspend fun reorderSongs(songIds: List<Long>)
    suspend fun getArtUrls(song: Song): List<String>
    suspend fun downloadArt(songId: Long, imageUrl: String): String?
    suspend fun searchAndDownloadArt(song: Song): Boolean
    suspend fun incrementPlayCount(id: Long)
}
