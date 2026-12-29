package com.leadcloser.app

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Lightweight runtime Plugin Connector client (zero extra dependencies).
 * Supports GitHub REST API (self-coding / file commit / CI workflow dispatch)
 * and generic HTTP GET/POST Webhook / REST connectors.
 * Tokens are strictly user-entered at runtime and never hardcoded.
 */
object PluginConnectorClient {

    private const val USER_AGENT = "LeadCloser-Android/1.0"

    suspend fun testConnection(connector: PluginConnector): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            when (connector.kind.lowercase()) {
                "github" -> {
                    val repo = connector.repoOrResource.trim().trim('/')
                    require(repo.contains("/")) { "Use owner/repo format (e.g. user/LeadCloser)" }
                    val url = "https://api.github.com/repos/$repo"
                    val (code, body) = httpRequest("GET", url, connector.token, null, isGitHub = true)
                    if (code !in 200..299) throw IllegalStateException("GitHub HTTP $code")
                    val name = runCatching { JSONObject(body).optString("full_name", repo) }.getOrDefault(repo)
                    "Connected to GitHub: $name"
                }
                else -> {
                    val url = connector.endpointUrl.trim()
                    require(url.startsWith("http")) { "Enter a valid https:// endpoint URL" }
                    val (code, _) = httpRequest("GET", url, connector.token, null, isGitHub = false)
                    if (code !in 200..399) throw IllegalStateException("HTTP $code")
                    "Connected (HTTP $code)"
                }
            }
        }
    }

    suspend fun githubPutFile(
        connector: PluginConnector,
        path: String,
        content: String,
        commitMessage: String,
        branch: String = "main"
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val repo = connector.repoOrResource.trim().trim('/')
            require(repo.contains("/")) { "Invalid owner/repo" }
            require(connector.token.isNotBlank()) { "GitHub token required to commit code" }

            val cleanPath = path.trim().trimStart('/')
            val apiUrl = "https://api.github.com/repos/$repo/contents/$cleanPath"

            // Fetch existing sha if file already exists
            val (getCode, getBody) = httpRequest("GET", "$apiUrl?ref=$branch", connector.token, null, isGitHub = true)
            val existingSha = if (getCode in 200..299) {
                runCatching { JSONObject(getBody).optString("sha", "") }.getOrDefault("")
            } else ""

            val encoded = Base64.encodeToString(content.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            val payload = JSONObject().apply {
                put("message", commitMessage.ifBlank { "Update $cleanPath via LeadCloser" })
                put("content", encoded)
                put("branch", branch)
                if (existingSha.isNotBlank()) put("sha", existingSha)
            }

            val (putCode, putBody) = httpRequest("PUT", apiUrl, connector.token, payload.toString(), isGitHub = true)
            if (putCode !in 200..299) {
                throw IllegalStateException("Commit failed (HTTP $putCode)")
            }
            val sha = runCatching {
                JSONObject(putBody).optJSONObject("commit")?.optString("sha", "")?.take(7)
            }.getOrNull().orEmpty()
            "Committed $cleanPath ${if (sha.isNotBlank()) "($sha)" else ""}".trim()
        }
    }

    suspend fun githubTriggerWorkflow(
        connector: PluginConnector,
        workflowFile: String = "android.yml",
        ref: String = "main"
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val repo = connector.repoOrResource.trim().trim('/')
            require(repo.contains("/")) { "Invalid owner/repo" }
            require(connector.token.isNotBlank()) { "GitHub token required" }

            val apiUrl = "https://api.github.com/repos/$repo/actions/workflows/$workflowFile/dispatches"
            val payload = JSONObject().put("ref", ref).toString()
            val (code, _) = httpRequest("POST", apiUrl, connector.token, payload, isGitHub = true)
            if (code !in 200..299) {
                throw IllegalStateException("Workflow dispatch failed (HTTP $code)")
            }
            "Triggered $workflowFile on $ref"
        }
    }

    private fun httpRequest(
        method: String,
        urlString: String,
        token: String,
        jsonBody: String?,
        isGitHub: Boolean
    ): Pair<Int, String> {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 15_000
                readTimeout = 25_000
                setRequestProperty("User-Agent", USER_AGENT)
                if (isGitHub) {
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                } else {
                    setRequestProperty("Accept", "application/json")
                }
                if (token.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer ${token.trim()}")
                }
                if (jsonBody != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                }
            }
            if (jsonBody != null) {
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(jsonBody)
                    writer.flush()
                }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            code to body
        } finally {
            conn?.disconnect()
        }
    }
}
