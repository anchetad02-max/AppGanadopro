package com.example.update

import android.content.Context
import android.content.Intent
import androidx.core.content.edit
import androidx.core.net.toUri
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val notes: String = ""
)

sealed interface AppUpdateCheckResult {
    data class UpdateAvailable(val info: AppUpdateInfo) : AppUpdateCheckResult
    data class UpToDate(val currentVersionName: String, val currentVersionCode: Int) : AppUpdateCheckResult
    data object NotConfigured : AppUpdateCheckResult
    data class Error(val message: String) : AppUpdateCheckResult
}

internal fun isSafeHttpsUrl(rawUrl: String): Boolean {
    val trimmed = rawUrl.trim()
    return trimmed.startsWith("https://", ignoreCase = true) && trimmed.length > "https://".length
}

fun parseAppUpdateManifest(rawJson: String): AppUpdateInfo? {
    val trimmed = rawJson.trim()
    if (!trimmed.startsWith("{")) return null
    return runCatching {
        val obj = JSONObject(trimmed)
        val versionCode = obj.optInt("versionCode", -1)
        val versionName = obj.optString("versionName", "").trim()
        val apkUrl = obj.optString("apkUrl", "").trim()
        val notes = obj.optString("notes", "").trim()
        if (versionCode <= 0 || versionName.isBlank() || !isSafeHttpsUrl(apkUrl)) {
            null
        } else {
            AppUpdateInfo(
                versionCode = versionCode,
                versionName = versionName,
                apkUrl = apkUrl,
                notes = notes
            )
        }
    }.getOrNull()
}

fun shouldPromptUpdate(
    remote: AppUpdateInfo,
    currentVersionCode: Int,
    dismissedVersionCode: Int,
    ignoreDismissed: Boolean
): Boolean {
    if (remote.versionCode <= currentVersionCode) return false
    if (!ignoreDismissed && remote.versionCode <= dismissedVersionCode) return false
    return true
}

object AppUpdatePrefs {
    private const val PREFS_NAME = "ganadopro_update_prefs"
    private const val KEY_DISMISSED_VERSION = "dismissed_version_code"

    fun getDismissedVersionCode(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_DISMISSED_VERSION, 0)

    fun setDismissedVersionCode(context: Context, versionCode: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putInt(KEY_DISMISSED_VERSION, versionCode)
        }
    }
}

object AppUpdateChecker {
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    suspend fun checkForUpdate(
        manifestUrl: String = BuildConfig.UPDATE_MANIFEST_URL,
        currentVersionCode: Int = BuildConfig.VERSION_CODE,
        currentVersionName: String = BuildConfig.VERSION_NAME
    ): AppUpdateCheckResult = withContext(Dispatchers.IO) {
        val url = manifestUrl.trim()
        if (url.isBlank() || !isSafeHttpsUrl(url)) {
            return@withContext AppUpdateCheckResult.NotConfigured
        }

        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("Cache-Control", "no-cache")
            .build()

        runCatching {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext AppUpdateCheckResult.Error(
                        if (response.code == 404) {
                            "No se encontró la versión publicada. Verifica que el repositorio sea público."
                        } else {
                            "No se pudo consultar actualizaciones (HTTP ${response.code})."
                        }
                    )
                }
                val body = response.body?.string().orEmpty()
                val info = parseAppUpdateManifest(body)
                    ?: return@withContext AppUpdateCheckResult.Error(
                        "No se pudo leer la información de la nueva versión."
                    )

                if (info.versionCode > currentVersionCode) {
                    AppUpdateCheckResult.UpdateAvailable(info)
                } else {
                    AppUpdateCheckResult.UpToDate(
                        currentVersionName = currentVersionName,
                        currentVersionCode = currentVersionCode
                    )
                }
            }
        }.getOrElse {
            AppUpdateCheckResult.Error("Sin conexión o error al buscar actualizaciones.")
        }
    }

    fun openApkDownload(context: Context, apkUrl: String): Boolean {
        if (!isSafeHttpsUrl(apkUrl)) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, apkUrl.trim().toUri()).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
