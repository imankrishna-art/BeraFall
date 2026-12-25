package dev.ankanbera.berafall.data.models

import android.content.Context
import android.net.Uri
import android.os.StatFs
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

/**
 * Manages on-device GGUF + paired mmproj files.
 *
 * SAF Import Warning:
 * Copying a 1.5–3.2 GB file from a content:// URI into app storage temporarily requires
 * 2x free disk space. Check availableBytes() before copying, and inform the user clearly.
 */
class ModelStorageManager(private val context: Context) {

    val modelsDir: File
        get() = File(context.getExternalFilesDir("models") ?: context.filesDir, "").apply {
            if (!exists()) mkdirs()
        }

    fun availableBytes(): Long {
        val stat = StatFs(modelsDir.path)
        return stat.availableBytes
    }

    fun hasEnoughSpaceForCopy(sourceBytes: Long): Boolean {
        val safetyMarginBytes = 256L * 1024L * 1024L
        return availableBytes() > sourceBytes + safetyMarginBytes
    }

    fun modelFile(spec: ModelFileSpec): File = File(modelsDir, spec.fileName)

    fun partialFile(spec: ModelFileSpec): File = File(modelsDir, "${spec.fileName}.part")

    fun isModeReady(spec: ModePackageSpec): Boolean {
        val mainOk = modelFile(spec.mainModel).let { it.isFile && it.length() > 1_000_000L }
        val mmprojOk = spec.mmproj?.let { m ->
            modelFile(m).let { it.isFile && it.length() > 1_000_000L }
        } ?: true
        return mainOk && mmprojOk
    }

    fun totalUsedBytes(): Long =
        modelsDir.listFiles()?.sumOf { if (it.isFile) it.length() else 0L } ?: 0L

    fun deleteModeFiles(spec: ModePackageSpec) {
        modelFile(spec.mainModel).delete()
        partialFile(spec.mainModel).delete()
        spec.mmproj?.let {
            modelFile(it).delete()
            partialFile(it).delete()
        }
    }

    fun queryUriDisplayInfo(uri: Uri): Pair<String, Long> {
        var name = "model.gguf"
        var size = -1L
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
            }
        }
        return name to size
    }

    fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered(1024 * 1024).use { input ->
            val buf = ByteArray(1024 * 1024)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    suspend fun importFromSafUri(
        sourceUri: Uri,
        targetSpec: ModelFileSpec,
        onProgress: (copiedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val (displayName, reportedSize) = queryUriDisplayInfo(sourceUri)
            val expectedBytes = if (reportedSize > 0L) reportedSize else targetSpec.approxBytes
            if (!hasEnoughSpaceForCopy(expectedBytes)) {
                error("পর্যাপ্ত স্টোরেজ নেই। SAF কপি করতে ~${(expectedBytes / (1024 * 1024))} MB+ খালি জায়গা লাগবে (২× স্টোরেজ সতর্কতা)।")
            }

            if (!displayName.lowercase().endsWith(".gguf")) {
                error("শুধু .gguf ফাইল সিলেক্ট করুন ($displayName)")
            }

            val part = partialFile(targetSpec)
            val finalFile = modelFile(targetSpec)
            var copied = 0L

            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                part.outputStream().buffered(1024 * 1024).use { output ->
                    val buf = ByteArray(1024 * 1024)
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        output.write(buf, 0, read)
                        copied += read
                        onProgress(copied, expectedBytes)
                    }
                    output.flush()
                }
            } ?: error("ফাইল খোলা যায়নি ($displayName)")

            if (targetSpec.expectedSha256.isNotBlank()) {
                val actualHash = computeSha256(part)
                if (!actualHash.equals(targetSpec.expectedSha256, ignoreCase = true)) {
                    part.delete()
                    error("SHA-256 মিলেনি — ফাইলটি ক্ষতিগ্রস্ত বা ভুল।")
                }
            }

            if (finalFile.exists()) finalFile.delete()
            if (!part.renameTo(finalFile)) {
                part.copyTo(finalFile, overwrite = true)
                part.delete()
            }
            finalFile
        }
    }
}
