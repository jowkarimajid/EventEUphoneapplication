package online.eventeu.app.data.image

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

class ImageTooSmallException : Exception("image too small")

/** The file is no picture, or of a kind that Android cannot read. */
class ImageFormatException : Exception("unsupported image")

/**
 * Prepares a picked photo for upload (spec §10.2): honours EXIF orientation, scales the longest
 * side to at most [MAX_DIMENSION] px, and re-encodes as JPEG quality ~80. Re-encoding drops all
 * metadata, including GPS coordinates. The backend validates and re-encodes again.
 */
object ImagePreparer {
    const val MAX_DIMENSION = 1600
    const val MIN_DIMENSION = 200 // backend minimum
    private const val TARGET_BYTES = 400 * 1024

    suspend fun prepare(resolver: ContentResolver, uri: Uri): ByteArray = withContext(Dispatchers.IO) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw ImageFormatException()
        if (bounds.outWidth < MIN_DIMENSION || bounds.outHeight < MIN_DIMENSION) throw ImageTooSmallException()

        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION) }
        val decoded = resolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: throw ImageFormatException()
        val orientation = runCatching {
            resolver.openInputStream(uri)!!.use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) }
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val (w, h) = scaledSize(decoded.width, decoded.height, MAX_DIMENSION)
        val matrix = Matrix().apply {
            postScale(w.toFloat() / decoded.width, h.toFloat() / decoded.height)
            val fix = orientationFix(orientation)
            if (fix.degrees != 0) postRotate(fix.degrees.toFloat())
            if (fix.mirror) postScale(-1f, 1f)
        }
        val out = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        if (out != decoded) decoded.recycle()
        try {
            var quality = 82
            var bytes: ByteArray
            do {
                bytes = ByteArrayOutputStream().use { s -> out.compress(Bitmap.CompressFormat.JPEG, quality, s); s.toByteArray() }
                quality -= 8
            } while (bytes.size > TARGET_BYTES && quality >= 60)
            bytes
        } finally {
            out.recycle()
        }
    }

    /** How to turn a stored image upright: rotate clockwise by [degrees], then mirror left-right if [mirror]. */
    data class OrientationFix(val degrees: Int, val mirror: Boolean)

    /** All eight EXIF orientation values (1 to 8); anything else is treated as upright. */
    fun orientationFix(exifOrientation: Int): OrientationFix = when (exifOrientation) {
        2 -> OrientationFix(0, true) // FLIP_HORIZONTAL
        3 -> OrientationFix(180, false) // ROTATE_180
        4 -> OrientationFix(180, true) // FLIP_VERTICAL
        5 -> OrientationFix(90, true) // TRANSPOSE
        6 -> OrientationFix(90, false) // ROTATE_90
        7 -> OrientationFix(270, true) // TRANSVERSE
        8 -> OrientationFix(270, false) // ROTATE_270
        else -> OrientationFix(0, false) // NORMAL or UNDEFINED
    }

    /** Largest power-of-two subsampling that keeps the longest side >= [max]. */
    fun sampleSize(width: Int, height: Int, max: Int): Int {
        var sample = 1
        val longest = maxOf(width, height)
        while (longest / (sample * 2) >= max) sample *= 2
        return sample
    }

    /** Scales to fit within [max] x [max], keeping the aspect ratio. Never upscales. */
    fun scaledSize(width: Int, height: Int, max: Int): Pair<Int, Int> {
        val longest = maxOf(width, height)
        if (longest <= max) return width to height
        val f = max.toDouble() / longest
        return maxOf(1, Math.round(width * f).toInt()) to maxOf(1, Math.round(height * f).toInt())
    }
}
