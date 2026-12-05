package com.example.audio

import android.content.Context
import android.util.Log
import com.example.data.model.ReciterInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer

data class AudioPakSlice(
    val surahNumber: Int,
    val ayahNumber: Int,
    val chunkIndex: Int = -1,
    val offset: Long,
    val length: Int
)

sealed interface AudioFetchResult {
    data class Success(val file: File, val wasAlreadyOffline: Boolean) : AudioFetchResult
    data class Failure(val reasonArabic: String) : AudioFetchResult
}

/**
 * Provides instant 100% offline access to the complete 114-Surah, 6,236-Ayah
 * Sheikh Mahmoud Khalil Al-Husary Ogg/Opus audio pack
 * (`assets/husary_pak/chunk_XX.pak` + `assets/quran_husary.idx`).
 */
class QuranAudioArchiveManager(private val context: Context) {

    companion object {
        const val PAK_ASSET_NAME = "quran_husary.pak"
        const val CHUNK_DIR_NAME = "husary_pak"
        const val IDX_ASSET_NAME = "quran_husary.idx"
        private const val MAX_CACHED_AYAH_FILES = 400
    }

    private val sliceCacheDir = File(context.cacheDir, "husary_ogg").apply { mkdirs() }
    private val extractMutex = Mutex()

    private val sliceIndex: Map<Int, AudioPakSlice> by lazy { loadIndex() }

    private fun keyFor(surahNumber: Int, ayahNumber: Int): Int = surahNumber * 1000 + ayahNumber

    private fun assetNameForSlice(slice: AudioPakSlice): String {
        return if (slice.chunkIndex >= 0) {
            "$CHUNK_DIR_NAME/chunk_${slice.chunkIndex.toString().padStart(2, '0')}.pak"
        } else {
            PAK_ASSET_NAME
        }
    }

    private fun hasValidOggHeader(file: File, expectedLength: Long): Boolean {
        if (!file.exists() || file.length() != expectedLength || expectedLength < 32L) return false
        return try {
            FileInputStream(file).use { fis ->
                val magic = ByteArray(4)
                val read = fis.read(magic)
                read == 4 &&
                    magic[0] == 'O'.code.toByte() &&
                    magic[1] == 'g'.code.toByte() &&
                    magic[2] == 'g'.code.toByte() &&
                    magic[3] == 'S'.code.toByte()
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun loadIndex(): Map<Int, AudioPakSlice> {
        val map = HashMap<Int, AudioPakSlice>(6300)
        try {
            context.assets.open(IDX_ASSET_NAME).bufferedReader(Charsets.UTF_8).useLines { lines ->
                lines.forEach { rawLine ->
                    val line = rawLine.trim()
                    if (line.isNotEmpty()) {
                        val parts = line.split(':')
                        when (parts.size) {
                            5 -> {
                                val s = parts[0].toIntOrNull()
                                val a = parts[1].toIntOrNull()
                                val chunk = parts[2].toIntOrNull()
                                val off = parts[3].toLongOrNull()
                                val len = parts[4].toIntOrNull()
                                if (s != null && a != null && chunk != null && chunk >= 0 && off != null && off >= 0L && len != null && len > 0) {
                                    map[keyFor(s, a)] = AudioPakSlice(
                                        surahNumber = s,
                                        ayahNumber = a,
                                        chunkIndex = chunk,
                                        offset = off,
                                        length = len
                                    )
                                }
                            }
                            4 -> {
                                val s = parts[0].toIntOrNull()
                                val a = parts[1].toIntOrNull()
                                val off = parts[2].toLongOrNull()
                                val len = parts[3].toIntOrNull()
                                if (s != null && a != null && off != null && off >= 0L && len != null && len > 0) {
                                    map[keyFor(s, a)] = AudioPakSlice(
                                        surahNumber = s,
                                        ayahNumber = a,
                                        chunkIndex = -1,
                                        offset = off,
                                        length = len
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("QuranAudioArchive", "Failed to load audio index $IDX_ASSET_NAME", e)
        }
        return map
    }

    fun getAyahSlice(surahNumber: Int, ayahNumber: Int): AudioPakSlice? {
        return sliceIndex[keyFor(surahNumber, ayahNumber)]
    }

    fun indexedAyahCount(): Int = sliceIndex.size

    fun readSliceBytes(slice: AudioPakSlice): ByteArray? {
        val assetName = assetNameForSlice(slice)
        return try {
            val afd = context.assets.openFd(assetName)
            try {
                FileInputStream(afd.fileDescriptor).use { fis ->
                    val channel = fis.channel
                    val buf = ByteBuffer.allocate(slice.length)
                    var pos = afd.startOffset + slice.offset
                    while (buf.hasRemaining()) {
                        val n = channel.read(buf, pos)
                        if (n <= 0) break
                        pos += n
                    }
                    if (!buf.hasRemaining()) buf.array() else null
                }
            } finally {
                runCatching { afd.close() }
            }
        } catch (_: Exception) {
            try {
                context.assets.open(assetName).use { stream ->
                    var toSkip = slice.offset
                    while (toSkip > 0L) {
                        val skipped = stream.skip(toSkip)
                        if (skipped <= 0L) {
                            if (stream.read() == -1) break
                            toSkip -= 1L
                        } else {
                            toSkip -= skipped
                        }
                    }
                    val out = ByteArray(slice.length)
                    var readTotal = 0
                    while (readTotal < slice.length) {
                        val n = stream.read(out, readTotal, slice.length - readTotal)
                        if (n <= 0) break
                        readTotal += n
                    }
                    if (readTotal == slice.length) out else null
                }
            } catch (e: Exception) {
                Log.w("QuranAudioArchive", "Failed reading slice ${slice.surahNumber}:${slice.ayahNumber} from $assetName", e)
                null
            }
        }
    }

    private fun pruneCacheIfNeeded() {
        val files = sliceCacheDir.listFiles()?.filter { it.extension == "ogg" } ?: return
        if (files.size <= MAX_CACHED_AYAH_FILES) return
        files.sortedBy { it.lastModified() }
            .take(files.size - (MAX_CACHED_AYAH_FILES - 60))
            .forEach { it.delete() }
    }

    suspend fun resolveOfflineAudioFile(reciterId: String, surahNumber: Int, ayahNumber: Int): File? =
        withContext(Dispatchers.IO) {
            val slice = getAyahSlice(surahNumber, ayahNumber) ?: return@withContext null
            val name = "${surahNumber.toString().padStart(3, '0')}${ayahNumber.toString().padStart(3, '0')}.ogg"
            if (!sliceCacheDir.exists()) sliceCacheDir.mkdirs()
            val outFile = File(sliceCacheDir, name)
            if (hasValidOggHeader(outFile, slice.length.toLong())) {
                outFile.setLastModified(System.currentTimeMillis())
                return@withContext outFile
            }
            extractMutex.withLock {
                if (hasValidOggHeader(outFile, slice.length.toLong())) {
                    return@withLock outFile
                }
                val bytes = readSliceBytes(slice) ?: run {
                    Log.e("QuranAudioArchive", "Offline audio archive slice unreadable for ${surahNumber}:${ayahNumber}")
                    return@withLock null
                }
                val tmp = File(sliceCacheDir, "$name.tmp")
                try {
                    FileOutputStream(tmp).use { it.write(bytes) }
                    if (outFile.exists()) outFile.delete()
                    if (!tmp.renameTo(outFile)) {
                        FileOutputStream(outFile).use { it.write(bytes) }
                        tmp.delete()
                    }
                    pruneCacheIfNeeded()
                    outFile
                } catch (e: Exception) {
                    Log.w("QuranAudioArchive", "Failed writing slice $name", e)
                    tmp.delete()
                    null
                }
            }
        }

    suspend fun resolveOrFetchAudioFile(
        reciter: ReciterInfo,
        surahNumber: Int,
        ayahNumber: Int
    ): AudioFetchResult = withContext(Dispatchers.IO) {
        val file = resolveOfflineAudioFile("husary", surahNumber, ayahNumber)
        if (file != null) {
            AudioFetchResult.Success(file, wasAlreadyOffline = true)
        } else {
            AudioFetchResult.Failure("تعذّر تجهيز تلاوة هذه الآية في الوقت الحالي.")
        }
    }
}
