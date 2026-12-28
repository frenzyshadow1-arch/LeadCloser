package com.leadcloser.app

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID
import kotlin.random.Random

object ImageGenClient {

    private const val MEDIA_DIR_NAME = "media_library"

    val STYLES = listOf("Boutique Product", "Catalog", "Model Wear", "Promo Graphics")
    val CATEGORIES = listOf("All", "Product Shoots", "Catalog", "Promo Graphics", "AI Generated")
    val MODEL_OPTIONS = listOf("flux" to "FLUX-Free", "turbo" to "Turbo-Free")
    val ASPECT_OPTIONS = listOf("3:4", "1:1")

    private fun mediaDir(context: Context): File {
        val dir = File(context.filesDir, MEDIA_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun styleEnhancer(style: String): String = when (style) {
        "Boutique Product" -> "luxury Indian boutique studio product photography, soft warm lighting, clean ivory background, crisp fabric texture, high resolution"
        "Catalog" -> "e-commerce catalog photography, centered composition, sharp details, neutral studio backdrop, commercial look"
        "Model Wear" -> "editorial fashion model wearing the outfit, natural lighting, graceful pose, soft bokeh background, photorealistic"
        "Promo Graphics" -> "minimalist luxury promotional graphic layout, warm ivory and bronze accents, clean composition, no text overlays"
        else -> "high quality commercial photography, crisp details, soft studio lighting"
    }

    private fun dimensionsFor(aspect: String): Pair<Int, Int> = when (aspect) {
        "1:1" -> 1024 to 1024
        else -> 768 to 1024
    }

    suspend fun generateFreePhoto(
        context: Context,
        prompt: String,
        style: String = "Boutique Product",
        modelId: String = "flux",
        aspect: String = "3:4",
        category: String = "AI Generated"
    ): Result<MediaAsset> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanPrompt = prompt.trim()
            require(cleanPrompt.isNotEmpty()) { "Prompt cannot be empty" }

            val (width, height) = dimensionsFor(aspect)
            val safeModel = if (modelId == "turbo") "turbo" else "flux"
            val seed = Random.nextInt(1, 9_999_999)
            val fullPrompt = "$cleanPrompt, ${styleEnhancer(style)}"
            val encoded = URLEncoder.encode(fullPrompt, "UTF-8")

            val url = "https://image.pollinations.ai/prompt/$encoded?width=$width&height=$height&model=$safeModel&nologo=true&seed=$seed"

            var connection: HttpURLConnection? = null
            val bytes = try {
                connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 20_000
                    readTimeout = 60_000
                    setRequestProperty("Accept", "image/*")
                }
                val code = connection.responseCode
                if (code !in 200..299) {
                    throw IllegalStateException("Image generator returned HTTP $code")
                }
                connection.inputStream.use { it.readBytes() }
            } finally {
                connection?.disconnect()
            }

            if (bytes.isEmpty()) {
                throw IllegalStateException("Empty image response")
            }

            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                ?: throw IllegalStateException("Could not decode generated image")

            val id = UUID.randomUUID().toString()
            val outFile = File(mediaDir(context), "$id.jpg")
            FileOutputStream(outFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                out.flush()
            }
            bitmap.recycle()

            val asset = MediaAsset(
                id = id,
                prompt = cleanPrompt,
                category = category,
                style = style,
                aspect = aspect,
                filePath = outFile.absolutePath,
                createdAt = System.currentTimeMillis()
            )
            LeadStore.addMedia(context, asset)
            asset
        }
    }

    suspend fun importFromGallery(
        context: Context,
        uri: Uri,
        category: String = "Product Shoots",
        label: String = "Imported photo"
    ): Result<MediaAsset> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: throw IllegalStateException("Unable to decode selected image")

            val aspect = if (bitmap.width > 0 && bitmap.height > 0) {
                val ratio = bitmap.width.toFloat() / bitmap.height.toFloat()
                if (ratio in 0.85f..1.15f) "1:1" else "3:4"
            } else "3:4"

            val id = UUID.randomUUID().toString()
            val outFile = File(mediaDir(context), "$id.jpg")
            FileOutputStream(outFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                out.flush()
            }
            bitmap.recycle()

            val asset = MediaAsset(
                id = id,
                prompt = label,
                category = category,
                style = "Imported",
                aspect = aspect,
                filePath = outFile.absolutePath,
                createdAt = System.currentTimeMillis()
            )
            LeadStore.addMedia(context, asset)
            asset
        }
    }

    fun shareImage(context: Context, filePath: String): Result<Unit> = runCatching {
        val file = File(filePath)
        require(file.exists()) { "Image file no longer exists" }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Share photo to chat").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    suspend fun saveToGallery(context: Context, asset: MediaAsset): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(asset.filePath)
            require(file.exists()) { "Image file no longer exists" }

            val fileName = "LeadCloser_${asset.id.take(8)}.jpg"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        Environment.DIRECTORY_PICTURES + "/LeadCloser"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }

            val resolver = context.contentResolver
            val outUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Failed to create MediaStore entry")

            resolver.openOutputStream(outUri)?.use { out ->
                file.inputStream().use { input -> input.copyTo(out) }
            } ?: throw IllegalStateException("Failed to open gallery output stream")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(outUri, values, null, null)
            }
        }
    }
}
