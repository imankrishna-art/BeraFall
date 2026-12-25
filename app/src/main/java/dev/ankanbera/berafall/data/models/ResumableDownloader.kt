package dev.ankanbera.berafall.data.models

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

sealed interface DownloadState {
    data object Idle : DownloadState
    data class Downloading(val fileName: String, val receivedBytes: Long, val totalBytes: Long) : DownloadState
    data class Verifying(val fileName: String) : DownloadState
    data class Paused(val fileName: String, val receivedBytes: Long, val totalBytes: Long) : DownloadState
    data class Completed(val modePackage: ModePackageSpec) : DownloadState
    data class Failed(val message: String) : DownloadState
}

/**
 * Resumable HTTP Range downloader for paired base GGUF + mmproj files with SHA-256 verification.
 */
interface ResumableDownloader {
    fun downloadModePackage(spec: ModePackageSpec): Flow<DownloadState>
    fun pause()
    fun cancel()
}

class OkHttpResumableDownloader(
    private val storage: ModelStorageManager,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) : ResumableDownloader {

    @Volatile private var paused = false
    @Volatile private var cancelled = false
    @Volatile private var activeCall: Call? = null
    @Volatile private var activeSpec: ModePackageSpec? = null

    override fun downloadModePackage(spec: ModePackageSpec): Flow<DownloadState> = flow {
        paused = false
        cancelled = false
        activeSpec = spec

        val files = listOfNotNull(spec.mainModel, spec.mmproj)
        for (fileSpec in files) {
            if (fileSpec.downloadUrl.isBlank()) {
                emit(
                    DownloadState.Failed(
                        "${fileSpec.fileName}-এর Verified Direct URL এখনো ModelCatalog.kt-এ সেট করা হয়নি। এখন 'Folder থেকে Select করো' ব্যবহার করুন।"
                    )
                )
                return@flow
            }
            if (fileSpec.downloadUrl.startsWith("http://")) {
                emit(DownloadState.Failed("নিরাপত্তার জন্য শুধু HTTPS ডাউনলোড অনুমোদিত।"))
                return@flow
            }

            val finalFile = storage.modelFile(fileSpec)
            if (finalFile.isFile && finalFile.length() > 1_000_000L) {
                if (fileSpec.expectedSha256.isBlank() ||
                    storage.computeSha256(finalFile).equals(fileSpec.expectedSha256, ignoreCase = true)
                ) {
                    continue
                }
                finalFile.delete()
            }

            if (!storage.hasEnoughSpaceForCopy(fileSpec.approxBytes)) {
                emit(DownloadState.Failed("পর্যাপ্ত স্টোরেজ নেই (${fileSpec.fileName})।"))
                return@flow
            }

            val part = storage.partialFile(fileSpec)
            var existing = if (part.exists()) part.length() else 0L

            val reqBuilder = Request.Builder().url(fileSpec.downloadUrl)
            if (existing > 0L) {
                reqBuilder.header("Range", "bytes=$existing-")
            }
            val call = client.newCall(reqBuilder.build())
            activeCall = call

            val response = try {
                call.execute()
            } catch (e: Exception) {
                if (paused) {
                    emit(DownloadState.Paused(fileSpec.fileName, existing, fileSpec.approxBytes))
                } else if (cancelled) {
                    part.delete()
                    emit(DownloadState.Idle)
                } else {
                    emit(DownloadState.Failed(e.message ?: "ডাউনলোড ব্যর্থ"))
                }
                return@flow
            }

            response.use { res ->
                if (!res.isSuccessful && res.code != 206) {
                    emit(DownloadState.Failed("HTTP ${res.code} (${fileSpec.fileName})"))
                    return@flow
                }
                val append = res.code == 206 && existing > 0L
                if (!append) existing = 0L

                val body = res.body ?: run {
                    emit(DownloadState.Failed("Empty response body (${fileSpec.fileName})"))
                    return@flow
                }
                val total = if (body.contentLength() > 0L) existing + body.contentLength() else fileSpec.approxBytes

                body.byteStream().buffered(256 * 1024).use { input ->
                    FileOutputStream(part, append).buffered(256 * 1024).use { output ->
                        val buf = ByteArray(256 * 1024)
                        var received = existing
                        var lastEmit = 0L
                        while (true) {
                            if (paused) {
                                output.flush()
                                emit(DownloadState.Paused(fileSpec.fileName, received, total))
                                return@flow
                            }
                            if (cancelled) {
                                part.delete()
                                emit(DownloadState.Idle)
                                return@flow
                            }
                            val read = input.read(buf)
                            if (read <= 0) break
                            output.write(buf, 0, read)
                            received += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmit >= 180L || received >= total) {
                                lastEmit = now
                                emit(DownloadState.Downloading(fileSpec.fileName, received, total))
                            }
                        }
                        output.flush()
                    }
                }
            }

            emit(DownloadState.Verifying(fileSpec.fileName))
            if (fileSpec.expectedSha256.isNotBlank()) {
                val actual = storage.computeSha256(part)
                if (!actual.equals(fileSpec.expectedSha256, ignoreCase = true)) {
                    part.delete()
                    emit(DownloadState.Failed("SHA-256 মিলেনি (${fileSpec.fileName}) — ফাইল মুছে ফেলা হয়েছে।"))
                    return@flow
                }
            }

            if (finalFile.exists()) finalFile.delete()
            if (!part.renameTo(finalFile)) {
                part.copyTo(finalFile, overwrite = true)
                part.delete()
            }
        }
        emit(DownloadState.Completed(spec))
    }.flowOn(Dispatchers.IO)

    override fun pause() {
        paused = true
        activeCall?.cancel()
    }

    override fun cancel() {
        cancelled = true
        activeCall?.cancel()
        activeSpec?.let { spec ->
            storage.partialFile(spec.mainModel).delete()
            spec.mmproj?.let { storage.partialFile(it).delete() }
        }
    }
}
