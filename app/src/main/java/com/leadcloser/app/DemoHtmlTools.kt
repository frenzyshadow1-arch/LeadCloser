package com.leadcloser.app

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.UUID

data class DemoAuditReport(
    val score: Int,
    val issues: List<String>,
    val passed: List<String>
)

object DemoHtmlTools {
    private const val DEMO_DIR_NAME = "demo_sites"
    private val HTML_BLOCK_REGEX = Regex("(?is)```html\\s*(.*?)\\s*```")
    private val HEX_COLOR_REGEX = Regex("#[0-9a-fA-F]{6}")
    private val TITLE_REGEX = Regex("(?is)<title>(.*?)</title>")
    private val HEADING_REGEX = Regex("(?is)<h[12][^>]*>(.*?)</h[12]>")
    private val TAG_STRIP_REGEX = Regex("<[^>]+>")

    fun extractHtmlFromMessage(content: String): String? {
        val match = HTML_BLOCK_REGEX.find(content)
        val block = match?.groupValues?.get(1)?.trim()
        if (!block.isNullOrBlank() && (block.contains("<!doctype", ignoreCase = true) || block.contains("<html", ignoreCase = true))) {
            return block
        }
        val lower = content.lowercase(Locale.US)
        val start = lower.indexOf("<!doctype html")
        if (start >= 0) {
            val end = lower.lastIndexOf("</html>")
            return if (end > start) content.substring(start, end + 7).trim() else content.substring(start).trim()
        }
        return null
    }

    /**
     * Pure Kotlin App Tool (0 AI tokens, 0 KB bloat):
     * Audits structure, responsiveness, placeholders, and generic AI-slop clichés.
     */
    fun auditHtml(html: String): DemoAuditReport {
        val lower = html.lowercase(Locale.US)
        var score = 100
        val issues = mutableListOf<String>()
        val passed = mutableListOf<String>()

        if (lower.contains("<!doctype html")) passed.add("Valid DOCTYPE")
        else { score -= 10; issues.add("Missing <!DOCTYPE html>") }

        if (lower.contains("viewport")) passed.add("Mobile viewport")
        else { score -= 15; issues.add("Missing mobile viewport meta tag") }

        if (lower.contains("@media") || lower.contains("clamp(") || lower.contains("minmax(")) {
            passed.add("Responsive CSS")
        } else {
            score -= 10
            issues.add("No responsive @media or fluid grid rules")
        }

        if (lower.contains("<style")) passed.add("Inline styles")
        else { score -= 15; issues.add("Missing inline <style> block") }

        if (lower.contains("wa.me") || lower.contains("whatsapp")) passed.add("WhatsApp CTA")
        else { score -= 5; issues.add("No WhatsApp CTA link found") }

        val badPlaceholders = listOf("lorem ipsum", "todo:", "// add more", "your company name")
        val foundPlaceholder = badPlaceholders.firstOrNull { lower.contains(it) }
        if (foundPlaceholder != null) {
            score -= 15
            issues.add("Placeholder text detected: \"$foundPlaceholder\"")
        } else {
            passed.add("No placeholders")
        }

        // Anti-AI-slop heuristic: flag generic neon purple/pink gradients
        val slopColors = listOf("#8b5cf6", "#a855f7", "#ec4899", "#6366f1")
        if (slopColors.count { lower.contains(it) } >= 2) {
            score -= 10
            issues.add("Generic AI purple/pink gradient palette detected")
        } else {
            passed.add("Clean custom palette")
        }

        if (!lower.contains("</html>")) {
            score -= 15
            issues.add("HTML appears truncated (missing </html>)")
        }

        return DemoAuditReport(
            score = score.coerceIn(0, 100),
            issues = issues,
            passed = passed
        )
    }

    /**
     * Compact JS inspector injected into the in-app WebView (0 AI tokens).
     */
    val WEBVIEW_INSPECT_JS = """
        (function() {
          try {
            var overflow = document.documentElement.scrollWidth > window.innerWidth + 2;
            var imgs = Array.prototype.slice.call(document.querySelectorAll('img'));
            var brokenImgs = imgs.filter(function(i){ return i.complete && i.naturalWidth === 0; }).length;
            return JSON.stringify({
              overflow: overflow,
              scrollW: document.documentElement.scrollWidth,
              innerW: window.innerWidth,
              brokenImgs: brokenImgs
            });
          } catch (e) {
            return JSON.stringify({ error: String(e) });
          }
        })();
    """.trimIndent()

    /**
     * Fetches a real reference website and returns a compact (~200 tokens) design digest.
     */
    suspend fun fetchReferenceDigest(rawUrl: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUrl = rawUrl.trim().let {
                if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it"
            }
            var conn: HttpURLConnection? = null
            val html = try {
                conn = (URL(cleanUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 10_000
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36")
                }
                if (conn.responseCode !in 200..299) {
                    throw IllegalStateException("HTTP ${conn.responseCode}")
                }
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText().take(60_000) }
            } finally {
                conn?.disconnect()
            }

            val title = TITLE_REGEX.find(html)?.groupValues?.get(1)?.replace(TAG_STRIP_REGEX, "")?.trim().orEmpty()
            val headings = HEADING_REGEX.findAll(html)
                .map { it.groupValues[1].replace(TAG_STRIP_REGEX, "").replace(Regex("\\s+"), " ").trim() }
                .filter { it.length in 2..60 }
                .distinct()
                .take(8)
                .toList()
            val colors = HEX_COLOR_REGEX.findAll(html)
                .map { it.value.lowercase(Locale.US) }
                .groupingBy { it }
                .eachCount()
                .entries
                .sortedByDescending { it.value }
                .take(6)
                .map { it.key }

            buildString {
                append("Reference: $cleanUrl\n")
                if (title.isNotBlank()) append("Title: $title\n")
                if (colors.isNotEmpty()) append("Palette: ${colors.joinToString(", ")}\n")
                if (headings.isNotEmpty()) append("Sections: ${headings.joinToString(" | ")}")
            }.take(900)
        }
    }

    private fun demoDir(context: Context): File {
        val dir = File(context.filesDir, DEMO_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun saveInternalDemoFile(context: Context, html: String, baseName: String = "demo"): File {
        val safeName = baseName.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24).ifBlank { "demo" }
        val file = File(demoDir(context), "${safeName}_${UUID.randomUUID().toString().take(6)}.html")
        file.writeText(html, Charsets.UTF_8)
        return file
    }

    suspend fun saveToDownloads(context: Context, html: String, fileName: String = "LeadCloser_Demo.html"): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val safeName = if (fileName.endsWith(".html", ignoreCase = true)) fileName else "$fileName.html"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                        put(MediaStore.Downloads.MIME_TYPE, "text/html")
                        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/LeadCloser_Demos")
                        put(MediaStore.Downloads.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: throw IllegalStateException("Could not create file in Downloads")
                    resolver.openOutputStream(uri)?.use { out ->
                        out.write(html.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: throw IllegalStateException("Could not write HTML file")
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    "Downloads/LeadCloser_Demos/$safeName"
                } else {
                    val file = saveInternalDemoFile(context, html, safeName.removeSuffix(".html"))
                    file.absolutePath
                }
            }
        }

    fun shareHtml(context: Context, html: String): Result<Unit> = runCatching {
        val file = saveInternalDemoFile(context, html, "leadcloser_demo")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/html"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share demo website (.html)").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun shareScreenshot(context: Context, bitmap: android.graphics.Bitmap): Result<Unit> = runCatching {
        val dir = File(context.cacheDir, "demo_shots").apply { if (!exists()) mkdirs() }
        val file = File(dir, "demo_shot_${UUID.randomUUID().toString().take(8)}.png")
        java.io.FileOutputStream(file).use { out ->
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 92, out)
            out.flush()
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share demo screenshot").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun openInBrowser(context: Context, html: String): Result<Unit> = runCatching {
        val file = saveInternalDemoFile(context, html, "preview")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "text/html")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
