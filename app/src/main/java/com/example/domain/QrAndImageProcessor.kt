package com.example.domain

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.TimePicConfig
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import java.io.File
import java.io.FileOutputStream

object QrAndImageProcessor {

    val FILTER_COLORS = mapOf(
        "red" to Color.rgb(255, 0, 0),
        "green" to Color.rgb(0, 255, 0),
        "blue" to Color.rgb(0, 0, 255),
        "yellow" to Color.rgb(255, 255, 0),
        "purple" to Color.rgb(128, 0, 128),
        "orange" to Color.rgb(255, 165, 0),
        "pink" to Color.rgb(255, 192, 203)
    )

    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap {
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        for (x in 0 until sizePx) {
            for (y in 0 until sizePx) {
                bitmap.setPixel(x, y, if (matrix[x, y]) Color.BLACK else Color.WHITE)
            }
        }
        return bitmap
    }

    fun decodeQrFromUri(context: Context, uri: Uri): String? {
        val bitmap = loadBitmapFromUri(context, uri) ?: return null
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val source = RGBLuminanceSource(width, height, pixels)
        val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
        return runCatching {
            MultiFormatReader().decode(binaryBitmap).text
        }.getOrNull()
    }

    fun loadBitmapFromUri(context: Context, uri: Uri): Bitmap? {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }.getOrNull()
    }

    fun renderTimePicBitmap(
        context: Context,
        config: TimePicConfig,
        overlayText: String
    ): Bitmap {
        val baseBitmap = config.customImageUri
            ?.let { runCatching { loadBitmapFromUri(context, Uri.parse(it)) }.getOrNull() }
            ?: BitmapFactory.decodeResource(context.resources, R.drawable.img_default_profile)

        val mutable = baseBitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(mutable)
        val typeface = ResourcesCompat.getFont(context, R.font.freshman)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = config.size.coerceIn(14, 240).toFloat()
            color = parseColorSafe(config.color)
            setShadowLayer(4f, 2f, 2f, Color.argb(140, 0, 0, 0))
        }
        val x = config.cordX.toFloat().coerceIn(0f, (mutable.width - 20).coerceAtLeast(0).toFloat())
        val y = config.cordY.toFloat().coerceIn(config.size.toFloat(), mutable.height.toFloat())
        canvas.drawText(overlayText, x, y, paint)
        return mutable
    }

    fun applyColorFilter(source: Bitmap, colorName: String): Bitmap {
        val rgb = FILTER_COLORS[colorName.lowercase()] ?: Color.rgb(0, 255, 0)
        val result = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawBitmap(source, 0f, 0f, null)
        val overlayPaint = Paint().apply {
            color = Color.argb(128, Color.red(rgb), Color.green(rgb), Color.blue(rgb))
            colorFilter = PorterDuffColorFilter(color, PorterDuff.Mode.SRC_OVER)
        }
        canvas.drawRect(0f, 0f, source.width.toFloat(), source.height.toFloat(), overlayPaint)
        return result
    }

    fun parseColorSafe(colorString: String): Int {
        return when (colorString.trim().lowercase()) {
            "white" -> Color.WHITE
            "black" -> Color.BLACK
            "red" -> Color.RED
            "green" -> Color.GREEN
            "blue" -> Color.BLUE
            "yellow" -> Color.YELLOW
            "cyan" -> Color.CYAN
            "magenta", "pink" -> Color.MAGENTA
            "orange" -> Color.rgb(255, 165, 0)
            "purple" -> Color.rgb(160, 32, 240)
            else -> runCatching { Color.parseColor(colorString.trim()) }.getOrDefault(Color.WHITE)
        }
    }

    fun shareBitmap(context: Context, bitmap: Bitmap, fileName: String, shareTitle: String) {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, shareTitle))
    }
}
