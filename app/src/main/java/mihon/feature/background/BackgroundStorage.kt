package mihon.feature.background

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import mihon.feature.profile.ProfileRuntime
import java.io.File

/**
 * Imports background images into app storage so they survive restarts and permission changes.
 * Oversized or broken files are rejected, and large stills are downscaled to keep decoding cheap.
 */
class BackgroundStorage(private val context: Context) {

    private val directory: File
        // KMK -->
        get() = ProfileRuntime.current(context).backgroundDir.apply { mkdirs() }
    // KMK <--

    sealed interface Result {
        data class Success(val file: File) : Result
        data class Failure(val reason: Reason) : Result
    }

    enum class Reason { TOO_LARGE, BROKEN, IO_ERROR }

    suspend fun import(uri: Uri, animated: Boolean): Result = withContext(Dispatchers.IO) {
        val target = File(directory, "background.${if (animated) "gif" else "jpg"}")
        val staged = File(directory, "background.part")
        try {
            val size = context.contentResolver.openInputStream(uri)?.use { input ->
                staged.outputStream().use { output -> input.copyTo(output) }
            } ?: return@withContext Result.Failure(Reason.IO_ERROR)

            if (staged.length() > if (animated) MAX_ANIMATED_BYTES else MAX_IMAGE_BYTES) {
                return@withContext Result.Failure(Reason.TOO_LARGE)
            }

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(staged.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return@withContext Result.Failure(Reason.BROKEN)
            }

            if (animated) {
                if (!staged.renameTo(target)) throw IllegalStateException("rename failed")
            } else {
                val sample = sampleSize(bounds.outWidth, bounds.outHeight)
                val options = BitmapFactory.Options().apply { inSampleSize = sample }
                val bitmap = BitmapFactory.decodeFile(staged.absolutePath, options)
                    ?: return@withContext Result.Failure(Reason.BROKEN)
                val scaled = downscale(bitmap)
                target.outputStream().use { scaled.compress(Bitmap.CompressFormat.JPEG, 90, it) }
                if (scaled !== bitmap) bitmap.recycle()
                scaled.recycle()
            }
            deleteOld(target)
            Result.Success(target)
        } catch (e: Exception) {
            Result.Failure(Reason.IO_ERROR)
        } finally {
            staged.delete()
        }
    }

    fun fileFor(path: String): File? = path.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.isFile }

    fun delete(path: String?) {
        path?.takeIf { it.isNotBlank() }?.let { File(it).delete() }
    }

    private fun sampleSize(width: Int, height: Int): Int {
        var sample = 1
        while (width / sample > MAX_SIDE * 2 || height / sample > MAX_SIDE * 2) sample *= 2
        return sample
    }

    private fun downscale(bitmap: Bitmap): Bitmap {
        val largest = maxOf(bitmap.width, bitmap.height)
        if (largest <= MAX_SIDE) return bitmap
        val scale = MAX_SIDE.toFloat() / largest
        return Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1),
            true,
        ).also { if (it !== bitmap) bitmap.recycle() }
    }

    private fun deleteOld(keep: File) {
        directory.listFiles()?.filter { it != keep }?.forEach { it.delete() }
    }

    private companion object {
        const val MAX_SIDE = 2048
        const val MAX_IMAGE_BYTES = 20L * 1024 * 1024
        const val MAX_ANIMATED_BYTES = 12L * 1024 * 1024
    }
}
