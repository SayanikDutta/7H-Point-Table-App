package com.example.poster

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.TeamStanding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

object PosterRenderer {
    private const val CANVAS_SIZE = 1080
    private val ROW_Y = floatArrayOf(
        385f, 441f, 497f, 552f, 608f, 663f,
        719f, 773f, 828f, 883f, 938f, 992f,
    )
    private val PNG_SIGNATURE = byteArrayOf(
        137.toByte(), 80, 78, 71, 13, 10, 26, 10,
    )

    suspend fun renderPoster(
        context: Context,
        standings: List<TeamStanding>,
        customPosterPath: String?,
    ): Bitmap = withContext(Dispatchers.Default) {
        val output = Bitmap.createBitmap(CANVAS_SIZE, CANVAS_SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        val bgBitmap = loadBackgroundBitmap(context, customPosterPath)
        if (bgBitmap != null) {
            val dst = Rect(0, 0, CANVAS_SIZE, CANVAS_SIZE)
            val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
            canvas.drawBitmap(bgBitmap, null, dst, paint)
            if (bgBitmap !== output) {
                bgBitmap.recycle()
            }
        } else {
            canvas.drawColor(Color.parseColor("#180705"))
        }

        val baseTypeface = ResourcesCompat.getFont(context, R.font.teko) ?: Typeface.DEFAULT_BOLD
        val mediumTypeface = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Typeface.create(baseTypeface, 500, false)
        } else {
            Typeface.create(baseTypeface, Typeface.NORMAL)
        }

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = mediumTypeface
            textSize = 27f
            isSubpixelText = true
        }

        val fm = textPaint.fontMetrics
        val baselineOffset = -(fm.ascent + fm.descent) / 2f

        fun drawTextFitted(
            value: String,
            x: Float,
            y: Float,
            color: Int,
            maxWidth: Float,
            align: Paint.Align = Paint.Align.CENTER,
        ) {
            textPaint.color = color
            textPaint.textAlign = align
            textPaint.textScaleX = 1f
            val measured = textPaint.measureText(value)
            if (measured > maxWidth && measured > 0f) {
                textPaint.textScaleX = (maxWidth / measured).coerceAtLeast(0.45f)
            }
            canvas.drawText(value, x, y + 4f + baselineOffset, textPaint)
            textPaint.textScaleX = 1f
        }

        fun twoDigit(n: Int): String = n.toString().padStart(2, '0')

        standings.take(ROW_Y.size).forEachIndexed { idx, team ->
            val y = ROW_Y[idx]
            drawTextFitted(twoDigit(idx + 1), 301f, y, Color.WHITE, 44f)
            drawTextFitted(team.name, 390f, y, Color.parseColor("#111111"), 340f, Paint.Align.LEFT)
            if (team.booyahs > 0) {
                drawTextFitted(team.booyahs.toString(), 785f, y, Color.parseColor("#111111"), 44f)
            }
            drawTextFitted(twoDigit(team.kp), 854f, y, Color.WHITE, 48f)
            drawTextFitted(twoDigit(team.pp), 922f, y, Color.parseColor("#111111"), 46f)
            drawTextFitted(twoDigit(team.tp), 991f, y, Color.WHITE, 48f)
        }

        output
    }

    private fun loadBackgroundBitmap(context: Context, customPosterPath: String?): Bitmap? {
        if (!customPosterPath.isNullOrBlank()) {
            val file = File(customPosterPath)
            if (file.exists()) {
                val decoded = BitmapFactory.decodeFile(file.absolutePath)
                if (decoded != null) return decoded
            }
        }
        val opts = BitmapFactory.Options().apply { inScaled = false }
        return BitmapFactory.decodeResource(context.resources, R.drawable.poster_bg, opts)
    }

    /**
     * Loads a user-selected image or .des binary file (scanning for embedded PNG signature),
     * normalizes it to 1080x1080 JPEG in app filesDir, and returns the saved path.
     */
    suspend fun importCustomPoster(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            try {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: return@withContext null
                val pngOffset = findSignature(bytes, PNG_SIGNATURE)
                val decoded = if (pngOffset >= 0) {
                    BitmapFactory.decodeByteArray(bytes, pngOffset, bytes.size - pngOffset)
                } else {
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                } ?: return@withContext null

                val scaled = Bitmap.createScaledBitmap(decoded, CANVAS_SIZE, CANVAS_SIZE, true)
                if (scaled !== decoded) decoded.recycle()

                val outFile = File(context.filesDir, "custom_poster_bg.jpg")
                FileOutputStream(outFile).use { fos ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                }
                scaled.recycle()
                outFile.absolutePath
            } catch (_: Exception) {
                null
            }
        }

    private fun findSignature(data: ByteArray, signature: ByteArray): Int {
        if (data.size < signature.size) return -1
        val limit = data.size - signature.size
        for (i in 0..limit) {
            var match = true
            for (j in signature.indices) {
                if (data[i + j] != signature[j]) {
                    match = false
                    break
                }
            }
            if (match) return i
        }
        return -1
    }

    suspend fun savePosterToGallery(context: Context, bitmap: Bitmap): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val fileName = "7h-standings-${System.currentTimeMillis()}.png"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/7H Point Table")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        ?: error("MediaStore returned null URI")
                    resolver.openOutputStream(uri)?.use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    } ?: error("Unable to open output stream")
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    fileName
                } else {
                    val dir = File(
                        context.getExternalFilesDir(Environment.DIRECTORY_PICTURES),
                        "7H Point Table",
                    ).apply { mkdirs() }
                    val file = File(dir, fileName)
                    FileOutputStream(file).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                    file.absolutePath
                }
            }
        }

    suspend fun createShareIntent(context: Context, bitmap: Bitmap): Intent? =
        withContext(Dispatchers.IO) {
            try {
                val dir = File(context.cacheDir, "posters").apply { mkdirs() }
                val file = File(dir, "7h-standings.png")
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file,
                )
                Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            } catch (_: Exception) {
                null
            }
        }

    /**
     * Decodes a screenshot URI resized to at most maxDim px and JPEG-compressed so
     * inline multimodal AI payloads stay crisp, readable, and well under 20MB.
     */
    suspend fun decodeBitmapForAi(
        context: Context,
        uri: Uri,
        maxDim: Int = 1600,
    ): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxDim * 2) {
                sample *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val raw = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return@withContext null

            val rotated = rotateByExif(context, uri, raw)
            val maxSide = maxOf(rotated.width, rotated.height)
            val resized = if (maxSide > maxDim) {
                val scale = maxDim.toFloat() / maxSide.toFloat()
                val w = (rotated.width * scale).toInt().coerceAtLeast(1)
                val h = (rotated.height * scale).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(rotated, w, h, true).also {
                    if (it !== rotated) rotated.recycle()
                }
            } else {
                rotated
            }

            // Re-encode gently to JPEG to ensure consistent compact payload (< 1MB per shot)
            val baos = ByteArrayOutputStream()
            resized.compress(Bitmap.CompressFormat.JPEG, 86, baos)
            val bytes = baos.toByteArray()
            val finalBmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            if (finalBmp != null && finalBmp !== resized) {
                resized.recycle()
                finalBmp
            } else {
                resized
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun rotateByExif(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        return try {
            val orientation = context.contentResolver.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
            val degrees = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            if (degrees == 0f) {
                bitmap
            } else {
                val matrix = Matrix().apply { postRotate(degrees) }
                Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true).also {
                    if (it !== bitmap) bitmap.recycle()
                }
            }
        } catch (_: Exception) {
            bitmap
        }
    }
}
