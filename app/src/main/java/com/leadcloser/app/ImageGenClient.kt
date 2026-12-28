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
import android.util.Base64
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID
import kotlin.random.Random

object ImageGenClient {

    private const val MEDIA_DIR_NAME = "media_library"
    private const val HF_FLUX_URL = "https://router.huggingface.co/hf-inference/models/black-forest-labs/FLUX.1-schnell"

    val STYLES = listOf("Boutique Product", "Catalog", "Model Wear", "Promo Graphics")
    val CATEGORIES = listOf("All", "Product Shoots", "Catalog", "Promo Graphics", "AI Generated")
    val MODEL_OPTIONS = listOf("flux" to "FLUX-Free", "turbo" to "Turbo-Free")
    val ASPECT_OPTIONS = listOf("3:4", "1:1")

    private fun mediaDir(context: Context): File {
        val dir = File(context.filesDir, MEDIA_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun enhancePrompt(prompt: String, style: String): String {
        val clean = prompt.trim()
        val suffix = when (style) {
            "Boutique Product" ->
                "displayed neatly on a wooden hanger or headless linen mannequin, no human face, soft natural boutique window lighting, 85mm DSLR product photography, ultra sharp fabric embroidery texture, clean warm ivory backdrop, photorealistic, high resolution"
            "Catalog" ->
                "clean studio e-commerce flat-lay product photography, crisp fabric detail, soft diffused shadows, minimal cream background, high clarity, commercial catalog shot"
            "Promo Graphics" ->
                "luxury Indian boutique promotional aesthetic banner background, warm ivory and gold accents, soft bokeh, editorial commercial photography, clean composition"
            "Model Wear" ->
                "editorial fashion lookbook photography, sharp focus, natural skin texture, studio lighting, 85mm lens, photorealistic, high detail"
            else ->
                "clean studio product photography, soft natural lighting, photorealistic, high resolution"
        }
        return "$clean, $suffix"
    }

    private fun dimensionsFor(aspect: String): Pair<Int, Int> = when (aspect) {
        "1:1" -> 1024 to 1024
        else -> 768 to 1024
    }

    private fun normalizedRootBaseUrl(rawBaseUrl: String): String =
        rawBaseUrl.trim().trimEnd('/')
            .removeSuffix("/chat/completions")
            .removeSuffix("/models")
            .removeSuffix("/images/generations")
            .trimEnd('/')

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

            val settings = LeadStore.loadSettings(context)
            val (width, height) = dimensionsFor(aspect)
            val enhancedPrompt = enhancePrompt(cleanPrompt, style)

            val (bytes, providerUsed) = when {
                settings.imageProvider == AppSettings.IMAGE_PROVIDER_HF && settings.hfToken.isNotBlank() ->
                    generateViaHuggingFace(settings.hfToken, enhancedPrompt, width, height) to "HF-FLUX"

                settings.imageProvider == AppSettings.IMAGE_PROVIDER_CLOUDFLARE &&
                    settings.cloudflareAccountId.isNotBlank() &&
                    settings.cloudflareApiToken.isNotBlank() ->
                    generateViaCloudflare(settings.cloudflareAccountId, settings.cloudflareApiToken, enhancedPrompt) to "CF-FLUX"

                settings.imageProvider == AppSettings.IMAGE_PROVIDER_OPENAI && settings.apiBaseUrl.isNotBlank() ->
                    generateViaOpenAiCompatible(settings, enhancedPrompt, width, height) to "Custom"

                // Cross-provider auto-use if user configured another free token
                settings.hfToken.isNotBlank() ->
                    generateViaHuggingFace(settings.hfToken, enhancedPrompt, width, height) to "HF-FLUX"

                settings.cloudflareAccountId.isNotBlank() && settings.cloudflareApiToken.isNotBlank() ->
                    generateViaCloudflare(settings.cloudflareAccountId, settings.cloudflareApiToken, enhancedPrompt) to "CF-FLUX"

                // Last-resort fallback: Pollinations with enhance=true
                else ->
                    generateViaPollinations(enhancedPrompt, width, height, modelId) to "Pollinations"
            }

            if (bytes.isEmpty()) {
                throw IllegalStateException("Empty image response from $providerUsed")
            }

            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                ?: throw IllegalStateException("Could not decode image from $providerUsed")

            val id = UUID.randomUUID().toString()
            val outFile = File(mediaDir(context), "$id.jpg")
            FileOutputStream(outFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
                out.flush()
            }
            bitmap.recycle()

            val asset = MediaAsset(
                id = id,
                prompt = cleanPrompt,
                category = category,
                style = "$style · $providerUsed",
                aspect = aspect,
                filePath = outFile.absolutePath,
                createdAt = System.currentTimeMillis()
            )
            LeadStore.addMedia(context, asset)
            asset
        }
    }

    private fun generateViaHuggingFace(
        token: String,
        enhancedPrompt: String,
        width: Int,
        height: Int
    ): ByteArray {
        val payload = JSONObject().apply {
            put("inputs", enhancedPrompt)
            put(
                "parameters",
                JSONObject().apply {
                    put("width", width)
                    put("height", height)
                    put("num_inference_steps", 4)
                }
            )
        }

        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(HF_FLUX_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20_000
                readTimeout = 60_000
                doOutput = true
                setRequestProperty("Authorization", "Bearer $token")
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "image/png")
            }
            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }
            val code = connection.responseCode
            if (code !in 200..299) {
                val err = readErrorText(connection)
                throw IllegalStateException("Hugging Face HTTP $code: ${err.take(180)}")
            }
            connection.inputStream.use { it.readBytes() }
        } finally {
            connection?.disconnect()
        }
    }

    private fun generateViaCloudflare(
        accountId: String,
        apiToken: String,
        enhancedPrompt: String
    ): ByteArray {
        val endpoint = "https://api.cloudflare.com/client/v4/accounts/${accountId.trim()}/ai/run/@cf/black-forest-labs/flux-1-schnell"
        val payload = JSONObject().apply {
            put("prompt", enhancedPrompt)
            put("num_steps", 4)
        }

        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20_000
                readTimeout = 60_000
                doOutput = true
                setRequestProperty("Authorization", "Bearer $apiToken")
                setRequestProperty("Content-Type", "application/json")
            }
            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }
            val code = connection.responseCode
            if (code !in 200..299) {
                val err = readErrorText(connection)
                throw IllegalStateException("Cloudflare HTTP $code: ${err.take(180)}")
            }
            val contentType = connection.contentType.orEmpty().lowercase()
            val rawBytes = connection.inputStream.use { it.readBytes() }
            if (contentType.startsWith("image/")) {
                rawBytes
            } else {
                val json = JSONObject(String(rawBytes, Charsets.UTF_8))
                val b64 = json.optJSONObject("result")?.optString("image").orEmpty()
                if (b64.isBlank()) {
                    throw IllegalStateException("Cloudflare returned no result.image")
                }
                Base64.decode(b64, Base64.DEFAULT)
            }
        } finally {
            connection?.disconnect()
        }
    }

    private fun generateViaOpenAiCompatible(
        settings: AppSettings,
        enhancedPrompt: String,
        width: Int,
        height: Int
    ): ByteArray {
        val rootBase = normalizedRootBaseUrl(settings.apiBaseUrl)
        val endpoint = "$rootBase/images/generations"
        val size = "${width}x${height}"
        val imageModel = settings.customImageModel.trim()

        val payload = JSONObject().apply {
            if (imageModel.isNotEmpty()) put("model", imageModel)
            put("prompt", enhancedPrompt)
            put("size", size)
            put("n", 1)
        }

        var connection: HttpURLConnection? = null
        val responseBody = try {
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20_000
                readTimeout = 60_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
                if (settings.apiKey.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer ${settings.apiKey}")
                }
            }
            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }
            val code = connection.responseCode
            if (code !in 200..299) {
                val err = readErrorText(connection)
                throw IllegalStateException("Images API HTTP $code: ${err.take(180)}")
            }
            BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { it.readText() }
        } finally {
            connection?.disconnect()
        }

        val first = JSONObject(responseBody).optJSONArray("data")?.optJSONObject(0)
            ?: throw IllegalStateException("Images API returned empty data array")

        val b64 = first.optString("b64_json").trim()
        if (b64.isNotEmpty()) {
            return Base64.decode(b64, Base64.DEFAULT)
        }

        val imgUrl = first.optString("url").trim()
        if (imgUrl.isEmpty()) {
            throw IllegalStateException("Images API returned neither b64_json nor url")
        }

        var imgConn: HttpURLConnection? = null
        return try {
            imgConn = (URL(imgUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 45_000
            }
            if (imgConn.responseCode !in 200..299) {
                throw IllegalStateException("Image download HTTP ${imgConn.responseCode}")
            }
            imgConn.inputStream.use { it.readBytes() }
        } finally {
            imgConn?.disconnect()
        }
    }

    private fun generateViaPollinations(
        enhancedPrompt: String,
        width: Int,
        height: Int,
        modelId: String
    ): ByteArray {
        val safeModel = if (modelId == "turbo") "turbo" else "flux"
        val seed = Random.nextInt(1, 9_999_999)
        val encoded = URLEncoder.encode(enhancedPrompt, "UTF-8")
        val url = "https://image.pollinations.ai/prompt/$encoded?width=$width&height=$height&model=$safeModel&nologo=true&enhance=true&seed=$seed"

        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 20_000
                readTimeout = 60_000
                setRequestProperty("Accept", "image/*")
            }
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Pollinations HTTP $code")
            }
            connection.inputStream.use { it.readBytes() }
        } finally {
            connection?.disconnect()
        }
    }

    private fun readErrorText(connection: HttpURLConnection): String {
        val stream = connection.errorStream ?: return ""
        return runCatching {
            BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
        }.getOrDefault("")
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
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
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
