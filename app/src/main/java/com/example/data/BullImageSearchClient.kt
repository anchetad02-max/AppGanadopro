package com.example.data

import android.content.Context
import coil.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

object BullImageSearchClient {
    const val USER_AGENT = "GanadoPro/1.0 (https://ganadopro.app; Anchetad02@gmail.com)"

    private val allowedMimeTypes = setOf("image/jpeg", "image/png", "image/webp")
    private val blockedTitleTokens = listOf(
        "logo",
        "icon",
        "coat of arms",
        "escudo",
        "diagram",
        "map",
        "chart",
        "stamp",
        "seal",
        "flag",
        "statue",
        "sculpture",
        "painting",
        "drawing",
        "sketch",
        "caricature",
        "cartoon",
        "red bull",
        "chicago bulls",
        "bull terrier",
        "bulldog",
        "bullfrog",
        "pit bull",
        "matador",
        "bullfight",
        "corrida",
        "plaza de toros",
        "wall street",
        "charging bull",
        "toro de osborne"
    )
    private val spanishBreedAdjectives = setOf(
        "gris",
        "rojo",
        "roja",
        "blanco",
        "blanca",
        "negro",
        "negra",
        "lechero",
        "lechera",
        "americano",
        "americana",
        "europeo",
        "europea",
        "puro",
        "pura",
        "comercial",
        "cruzado",
        "cruzada",
        "f1"
    )

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    private val queryCandidatesCache = ConcurrentHashMap<String, List<String>>()

    fun isSafeHttpsImageUrl(raw: String): Boolean {
        val clean = raw.trim()
        if (clean.isEmpty() || clean.length > 500) return false
        val parsed = clean.toHttpUrlOrNull() ?: return false
        return parsed.scheme.equals("https", ignoreCase = true)
    }

    fun buildCoilImageRequest(context: Context, imageUrl: String): ImageRequest =
        ImageRequest.Builder(context)
            .data(imageUrl.trim())
            .addHeader("User-Agent", USER_AGENT)
            .crossfade(true)
            .build()

    fun buildSearchQueries(
        codigo: String,
        nombre: String,
        raza: String,
        legacyBullLabel: String = ""
    ): List<String> {
        val cleanCode = codigo.trim().take(40)
        val cleanName = nombre.trim().take(80)
        val cleanBreed = raza.trim().ifBlank { legacyBullLabel.trim() }.take(60)
        val simplifiedBreed = cleanBreed
            .split(Regex("\\s+"))
            .filter { token ->
                val lower = token.lowercase(Locale.getDefault())
                lower.isNotBlank() && lower !in spanishBreedAdjectives
            }
            .joinToString(" ")
            .trim()

        return buildList {
            if (cleanCode.isNotEmpty() && cleanName.isNotEmpty()) {
                add("$cleanCode $cleanName bull")
            }
            if (cleanName.isNotEmpty() && cleanBreed.isNotEmpty() && !cleanName.equals(cleanBreed, ignoreCase = true)) {
                add("$cleanName $cleanBreed bull")
            }
            if (cleanName.isNotEmpty()) {
                add("$cleanName bull")
            }
            if (cleanBreed.isNotEmpty()) {
                add("$cleanBreed bull")
            }
            if (simplifiedBreed.isNotEmpty() && !simplifiedBreed.equals(cleanBreed, ignoreCase = true)) {
                add("$simplifiedBreed bull")
            }
            if (cleanBreed.isNotEmpty()) {
                add("$cleanBreed cattle")
            }
            add("Bos taurus bull")
            add("dairy bull")
        }.map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase(Locale.getDefault()) }
    }

    internal fun parseWikimediaImageUrls(jsonBody: String): List<String> {
        val root = runCatching { JSONObject(jsonBody) }.getOrNull() ?: return emptyList()
        val pages = root.optJSONObject("query")?.optJSONObject("pages") ?: return emptyList()
        val candidates = mutableListOf<Pair<Int, String>>()
        val keys = pages.keys()
        while (keys.hasNext()) {
            val page = pages.optJSONObject(keys.next()) ?: continue
            val index = page.optInt("index", Int.MAX_VALUE)
            val title = page.optString("title", "").lowercase(Locale.getDefault())
            if (blockedTitleTokens.any { token -> title.contains(token) }) {
                continue
            }
            val infoArray = page.optJSONArray("imageinfo") ?: continue
            val info = infoArray.optJSONObject(0) ?: continue
            val mime = info.optString("mime", "").lowercase(Locale.getDefault())
            if (mime !in allowedMimeTypes) continue
            val thumbUrl = info.optString("thumburl", "").trim()
            val originalUrl = info.optString("url", "").trim()
            val selectedUrl = thumbUrl.ifBlank { originalUrl }
            if (isSafeHttpsImageUrl(selectedUrl)) {
                candidates.add(index to selectedUrl)
            }
        }
        return candidates
            .sortedBy { it.first }
            .map { it.second }
            .distinct()
    }

    suspend fun findBullImageUrl(
        codigo: String,
        nombre: String,
        raza: String,
        legacyBullLabel: String = "",
        excludeUrls: Set<String> = emptySet()
    ): String? = withContext(Dispatchers.IO) {
        val queries = buildSearchQueries(
            codigo = codigo,
            nombre = nombre,
            raza = raza,
            legacyBullLabel = legacyBullLabel
        )
        val excludedNormalized = excludeUrls.map { it.trim() }.toSet()

        for (query in queries) {
            val cacheKey = query.lowercase(Locale.getDefault())
            val urls = queryCandidatesCache[cacheKey] ?: fetchWikimediaCandidates(query).also { fetched ->
                if (fetched.isNotEmpty()) {
                    queryCandidatesCache[cacheKey] = fetched
                }
            }
            val pick = urls.firstOrNull { it !in excludedNormalized }
            if (pick != null) return@withContext pick
        }
        null
    }

    private fun fetchWikimediaCandidates(query: String): List<String> {
        val url = "https://commons.wikimedia.org/w/api.php".toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("action", "query")
            ?.addQueryParameter("generator", "search")
            ?.addQueryParameter("gsrnamespace", "6")
            ?.addQueryParameter("gsrlimit", "10")
            ?.addQueryParameter("gsrsearch", query)
            ?.addQueryParameter("prop", "imageinfo")
            ?.addQueryParameter("iiprop", "url|mime")
            ?.addQueryParameter("iiurlwidth", "640")
            ?.addQueryParameter("format", "json")
            ?.build()
            ?: return emptyList()

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json")
            .get()
            .build()

        return runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return emptyList()
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return emptyList()
                parseWikimediaImageUrls(body)
            }
        }.getOrDefault(emptyList())
    }
}
