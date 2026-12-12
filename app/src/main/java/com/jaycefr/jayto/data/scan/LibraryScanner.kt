package com.jaycefr.jayto.data.scan

import android.content.Context
import android.database.ContentObserver
import android.provider.MediaStore
import android.util.Log
import androidx.annotation.MainThread
import com.jaycefr.jayto.domain.repository.SongRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

enum class ScanState { NOT_STARTED, SCANNING, FINISHED, FAILED }

/**
 * Keeps the saved library in step with the music on the phone: one scan per process, then again
 * whenever MediaStore reports a change. Scans never overlap; requests made during a scan collapse
 * into a single follow-up.
 */
@OptIn(FlowPreview::class)
@Singleton
class LibraryScanner @Inject constructor(
    @ApplicationContext private val context: Context,
    private val songRepository: SongRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val requests = Channel<Unit>(Channel.CONFLATED)
    private val mediaChanges = MutableSharedFlow<Unit>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    private val _state = MutableStateFlow(ScanState.NOT_STARTED)
    val state: StateFlow<ScanState> = _state.asStateFlow()

    private var started = false

    /** Call once the audio permission is granted. Later calls do nothing. */
    @MainThread
    fun start() {
        if (started) return
        started = true

        scope.launch {
            for (request in requests) scan()
        }
        scope.launch {
            // Copying an album or a download fires many events; wait for them to settle.
            mediaChanges.debounce(CHANGE_SETTLE_MS).collect { rescan() }
        }
        // Registered before the first scan so a change made during it isn't missed.
        context.contentResolver.registerContentObserver(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            true,
            object : ContentObserver(null) {
                override fun onChange(selfChange: Boolean) {
                    mediaChanges.tryEmit(Unit)
                }
            }
        )
        rescan()
    }

    fun rescan() {
        requests.trySend(Unit)
    }

    private suspend fun scan() {
        _state.value = ScanState.SCANNING
        _state.value = try {
            songRepository.scanLocalSongs()
            ScanState.FINISHED
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Library scan failed", e)
            ScanState.FAILED
        }
    }

    private companion object {
        const val TAG = "LibraryScanner"
        const val CHANGE_SETTLE_MS = 1_500L
    }
}
