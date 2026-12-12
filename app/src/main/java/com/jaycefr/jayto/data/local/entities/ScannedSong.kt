package com.jaycefr.jayto.data.local.entities

/**
 * The part of a song that comes from the phone's MediaStore. Used as a Room partial entity, so a
 * rescan can never touch what belongs to the user: play counts, favourites, hidden and order.
 */
data class ScannedSong(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val duration: Long,
    val fileUri: String,
    val artworkUri: String?,
    val trackNumber: Int?,
    val discNumber: Int?,
    val dateAdded: Long,
    val dateModified: Long
)

fun ScannedSong.toNewEntity(customOrder: Int) = SongEntity(
    id = id,
    title = title,
    artist = artist,
    album = album,
    duration = duration,
    fileUri = fileUri,
    artworkUri = artworkUri,
    trackNumber = trackNumber,
    discNumber = discNumber,
    dateAdded = dateAdded,
    dateModified = dateModified,
    customOrder = customOrder
)

fun SongEntity.toScanned() = ScannedSong(
    id = id,
    title = title,
    artist = artist,
    album = album,
    duration = duration,
    fileUri = fileUri,
    artworkUri = artworkUri,
    trackNumber = trackNumber,
    discNumber = discNumber,
    dateAdded = dateAdded,
    dateModified = dateModified
)
