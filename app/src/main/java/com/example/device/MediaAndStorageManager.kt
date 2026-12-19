package com.example.device

import android.app.DownloadManager
import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.PI
import kotlin.math.sin

private const val TAG = "MediaAndStorageManager"

data class MediaPlaybackState(
    val isPlaying: Boolean = false,
    val trackTitle: String = "No track active",
    val isAmbientSynth: Boolean = false
)

data class StorageUsageInfo(
    val cacheBytes: Long,
    val mediaBytes: Long
) {
    val totalKb: Long get() = (cacheBytes + mediaBytes) / 1024L
}

class MediaAndStorageManager(private val context: Context) {

    private var mediaPlayer: MediaPlayer? = null
    private var synthTrack: AudioTrack? = null
    private var synthJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default)

    private val _playbackState = MutableStateFlow(MediaPlaybackState())
    val playbackState: StateFlow<MediaPlaybackState> = _playbackState.asStateFlow()

    private val _storageInfo = MutableStateFlow(readStorageUsage())
    val storageInfo: StateFlow<StorageUsageInfo> = _storageInfo.asStateFlow()

    fun playAudioUri(uri: Uri, label: String = "Selected Audio"): String {
        stopAllAudio()
        return try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(context, uri)
                setOnCompletionListener {
                    _playbackState.value = MediaPlaybackState(isPlaying = false, trackTitle = label)
                }
                prepare()
                start()
            }
            mediaPlayer = player
            _playbackState.value = MediaPlaybackState(
                isPlaying = true,
                trackTitle = label,
                isAmbientSynth = false
            )
            "Playing $label."
        } catch (e: Exception) {
            Log.e(TAG, "Unable to play selected audio", e)
            "Could not play that audio file. Try another track or Ambient Focus Audio."
        }
    }

    fun playAmbientFocusAudio(): String {
        stopAllAudio()
        return try {
            val sampleRate = 22050
            val minBuffer = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuffer)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            track.play()
            synthTrack = track
            _playbackState.value = MediaPlaybackState(
                isPlaying = true,
                trackTitle = "Kairo Focus Soundscape (0 KB)",
                isAmbientSynth = true
            )

            synthJob = scope.launch {
                val chunk = ShortArray(1024)
                var phase1 = 0.0
                var phase2 = 0.0
                val step1 = 2.0 * PI * 220.0 / sampleRate
                val step2 = 2.0 * PI * 329.63 / sampleRate
                while (isActive) {
                    for (i in chunk.indices) {
                        val sample = (sin(phase1) * 0.55 + sin(phase2) * 0.35) * 2600.0
                        chunk[i] = sample.toInt().toShort()
                        phase1 += step1
                        phase2 += step2
                        if (phase1 > 2.0 * PI) phase1 -= 2.0 * PI
                        if (phase2 > 2.0 * PI) phase2 -= 2.0 * PI
                    }
                    try {
                        track.write(chunk, 0, chunk.size)
                    } catch (_: Exception) {
                        break
                    }
                }
            }
            "Playing Kairo Focus Soundscape (synthesized live using zero storage)."
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start ambient audio", e)
            "Ambient audio unavailable on this device."
        }
    }

    fun pauseOrResume(): String {
        val player = mediaPlayer
        if (player != null) {
            return if (player.isPlaying) {
                player.pause()
                _playbackState.value = _playbackState.value.copy(isPlaying = false)
                "Music paused."
            } else {
                player.start()
                _playbackState.value = _playbackState.value.copy(isPlaying = true)
                "Resumed playback."
            }
        }
        return if (_playbackState.value.isAmbientSynth && _playbackState.value.isPlaying) {
            stopAllAudio()
            "Focus soundscape stopped."
        } else {
            playAmbientFocusAudio()
        }
    }

    fun stopAllAudio(): String {
        synthJob?.cancel()
        synthJob = null
        try {
            synthTrack?.stop()
            synthTrack?.release()
        } catch (_: Exception) {
        }
        synthTrack = null

        try {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.stop()
            }
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        _playbackState.value = MediaPlaybackState(isPlaying = false, trackTitle = "No track active")
        return "Stopped audio playback."
    }

    fun searchExternalMusic(query: String): String {
        return try {
            val intent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
                putExtra(SearchManager.QUERY, query)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            "Opened music player for \"$query\"."
        } catch (_: Exception) {
            openVideoStreamSearch("$query music")
        }
    }

    fun openVideoStreamSearch(query: String): String {
        return try {
            val encoded = Uri.encode(query.trim().ifBlank { "trending videos" })
            val intent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.youtube.com/results?search_query=$encoded")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            "Opened video stream search for \"$query\" (uses zero device storage)."
        } catch (e: Exception) {
            "No browser or video player app available to stream \"$query\"."
        }
    }

    fun downloadDirectVideoUrl(rawUrl: String): String {
        val url = rawUrl.trim()
        if (!url.startsWith("https://") && !url.startsWith("http://")) {
            return openVideoStreamSearch(rawUrl)
        }
        return try {
            purgeOldDownloadsIfOverBudget(maxBytes = 50L * 1024L * 1024L)
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
                ?: return "Download manager unavailable."
            val fileName = "kairo_clip_${System.currentTimeMillis()}.mp4"
            val request = DownloadManager.Request(Uri.parse(url))
                .setTitle("Kairo Storage-Light Video")
                .setDescription("Auto-managed within 50 MB budget")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_MOVIES, fileName)
            dm.enqueue(request)
            refreshStorageUsage()
            "Started storage-light video download ($fileName). Kairo caps cache at 50 MB so your device stays free."
        } catch (e: Exception) {
            Log.e(TAG, "Video download failed", e)
            "Could not start download. Check that it is a direct HTTPS video link."
        }
    }

    fun readStorageUsage(): StorageUsageInfo {
        val cacheBytes = dirSize(context.cacheDir)
        val moviesDir = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)
        val mediaBytes = if (moviesDir != null) dirSize(moviesDir) else 0L
        return StorageUsageInfo(cacheBytes = cacheBytes, mediaBytes = mediaBytes)
    }

    fun refreshStorageUsage() {
        _storageInfo.value = readStorageUsage()
    }

    fun clearKairoCacheAndDownloads(): String {
        var freed = 0L
        context.cacheDir?.listFiles()?.forEach { file ->
            freed += dirSize(file)
            file.deleteRecursively()
        }
        context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)?.listFiles()?.forEach { file ->
            freed += dirSize(file)
            file.deleteRecursively()
        }
        refreshStorageUsage()
        val kb = freed / 1024L
        return "Cleaned Kairo temporary cache and downloads (${kb} KB freed)."
    }

    private fun purgeOldDownloadsIfOverBudget(maxBytes: Long) {
        val moviesDir = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: return
        val files = moviesDir.listFiles()?.sortedBy { it.lastModified() } ?: return
        var total = files.sumOf { dirSize(it) }
        for (file in files) {
            if (total <= maxBytes) break
            val size = dirSize(file)
            if (file.deleteRecursively()) {
                total -= size
            }
        }
    }

    private fun dirSize(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) return file.length()
        return file.listFiles()?.sumOf { dirSize(it) } ?: 0L
    }

    fun release() {
        stopAllAudio()
    }
}
