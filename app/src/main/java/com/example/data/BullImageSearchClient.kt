package com.example.data

import android.content.Context
import coil.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

enum class BullImageMatchLevel {
    EXACT_CODE,
    NAME_AND_BREED,
    NAME_ONLY
}

data class BullImageSearchResult(
    val imageUrl: String,
    val title: String,
    val sourceDomain: String,
    val matchLevel: BullImageMatchLevel,
    val score: Int
)

internal data class RawImageCandidate(
    val imageUrl: String,
    val title: String,
    val sourcePageUrl: String,
    val width: Int = 0,
    val height: Int = 0
)

object BullImageSearchClient {
    const val USER_AGENT = "GanadoPro/1.0 (https://ganadopro.app; Anchetad02@gmail.com)"
    private const val WEB_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

    private val allowedMimeTypes = setOf("image/jpeg", "image/png", "image/webp")
    private val blockedExtensions = listOf(".svg", ".gif", ".ico", ".pdf", ".bmp", ".tiff")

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
        "clipart",
        "vector",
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
        "toro de osborne",
        "rodeo"
    )

    private val blockedSourceDomains = listOf(
        "shutterstock.com",
        "istockphoto.com",
        "gettyimages.com",
        "dreamstime.com",
        "123rf.com",
        "vecteezy.com",
        "flaticon.com",
        "freepik.com",
        "stock.adobe.com",
        "alamy.com",
        "depositphotos.com",
        "clipart",
        "youtube.com",
        "ytimg.com"
    )

    private val trustedBullDomains = listOf(
        "selectsires.com",
        "absglobal.com",
        "altagenetics.com",
        "semex.com",
        "stgen.com",
        "genex.coop",
        "crv4all.com",
        "crv.com",
        "cogentuk.com",
        "vikinggenetics.com",
        "bovine.ca",
        "bullsearch",
        "genusplc.com",
        "asocebu",
        "abcz.org",
        "girolando",
        "holstein",
        "angus",
        "brahman",
        "jersey",
        "hereford",
        "simmental",
        "charolais",
        "nelore",
        "ganad",
        "cattle",
        "sires"
    )

    private val studPrefixDomains: Map<String, String> = mapOf(
        "7" to "selectsires.com",
        "14" to "selectsires.com",
        "250" to "selectsires.com",
        "507" to "selectsires.com",
        "514" to "selectsires.com",
        "614" to "selectsires.com",
        "29" to "absglobal.com",
        "529" to "absglobal.com",
        "629" to "absglobal.com",
        "11" to "altagenetics.com",
        "511" to "altagenetics.com",
        "200" to "semex.com",
        "500" to "semex.com",
        "551" to "stgen.com",
        "151" to "stgen.com",
        "203" to "stgen.com",
        "1" to "genex.coop",
        "97" to "genex.coop",
        "501" to "genex.coop",
        "54" to "crv4all.com",
        "147" to "crv4all.com"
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
        "f1",
        "toro",
        "bull",
        "semen",
        "pajuela"
    )

    private val fillerNameTokens = setOf(
        "del",
        "las",
        "los",
        "san",
        "the",
        "and",
        "toro",
        "bull",
        "pajuela",
        "straw",
        "semen",
        "sexado",
        "sexed",
        "conv",
        "convencional",
        "de",
        "la",
        "el",
        "mr",
        "sr",
        "jr",
        "et",
        "tv",
        "tl",
        "red",
        "rc"
    )

    private val naabCodeRegex = Regex("""\b0*(\d{1,3})[-_\s]?([a-z]{2})[-_\s]?(\d{3,6})\b""", RegexOption.IGNORE_CASE)
    private val vqdPatterns = listOf(
        Regex("""vqd=([0-9-]+)"""),
        Regex("""vqd='([0-9-]+)'"""),
        Regex("""vqd="([0-9-]+)"""")
    )

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(14, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val verifiedCandidatesCache = ConcurrentHashMap<String, List<BullImageSearchResult>>()

    fun isSafeHttpsImageUrl(raw: String): Boolean {
        val clean = raw.trim()
        if (clean.isEmpty() || clean.length > 500) return false
        val parsed = clean.toHttpUrlOrNull() ?: return false
        if (!parsed.scheme.equals("https", ignoreCase = true)) return false
        val pathLower = parsed.encodedPath.lowercase(Locale.US)
        if (blockedExtensions.any { pathLower.endsWith(it) }) return false
        return true
    }

    fun buildCoilImageRequest(context: Context, imageUrl: String): ImageRequest {
        val isWikimedia = imageUrl.contains("wikimedia.org", ignoreCase = true)
        return ImageRequest.Builder(context)
            .data(imageUrl.trim())
            .addHeader("User-Agent", if (isWikimedia) USER_AGENT else WEB_USER_AGENT)
            .crossfade(true)
            .build()
    }

    internal fun normalizeText(raw: String): String {
        val decomposed = Normalizer.normalize(raw, Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("""\p{InCombiningDiacriticalMarks}+"""), "")
            .lowercase(Locale.US)
            .trim()
    }

    internal fun canonicalStrawCode(raw: String): String {
        val norm = normalizeText(raw)
        val naab = naabCodeRegex.find(norm)
        if (naab != null) {
            val stud = naab.groupValues[1].trimStart('0').ifEmpty { "0" }
            val breed = naab.groupValues[2]
            val num = naab.groupValues[3]
            return "$stud$breed$num"
        }
        return norm.replace(Regex("""[^a-z0-9]"""), "")
    }

    internal fun extractNaabStudDomain(codigo: String): String? {
        val match = naabCodeRegex.find(normalizeText(codigo)) ?: return null
        val studPrefix = match.groupValues[1].trimStart('0').ifEmpty { "0" }
        return studPrefixDomains[studPrefix]
    }

    private fun extractDistinctiveTokens(raw: String, stopWords: Set<String>): List<String> =
        normalizeText(raw)
            .split(Regex("""[^a-z0-9]+"""))
            .filter { token ->
                token.length >= 3 && token !in stopWords && !token.all { it.isDigit() }
            }
            .distinct()

    private fun extractSourceDomain(sourcePageUrl: String, imageUrl: String): String {
        val host = (sourcePageUrl.toHttpUrlOrNull()?.host ?: imageUrl.toHttpUrlOrNull()?.host).orEmpty()
        return host.lowercase(Locale.US).removePrefix("www.")
    }

    fun buildSearchQueries(
        codigo: String,
        nombre: String,
        raza: String,
        legacyBullLabel: String = ""
    ): List<String> {
        val cleanCode = codigo.trim().take(40)
        val cleanName = nombre.trim().take(80)
        val cleanBreed = raza.trim().ifBlank { legacyBullLabel.trim() }.take(60)
        val simplifiedBreed = extractDistinctiveTokens(cleanBreed, spanishBreedAdjectives)
            .joinToString(" ")
            .trim()
        val studDomain = extractNaabStudDomain(cleanCode)

        return buildList {
            // 1. Official stud domain search when NAAB prefix is recognized (highest accuracy)
            if (studDomain != null && cleanCode.isNotEmpty()) {
                add("site:$studDomain \"$cleanCode\"")
                if (cleanName.isNotEmpty()) {
                    add("site:$studDomain $cleanCode $cleanName")
                }
            }
            // 2. Exact straw code + name + breed
            if (cleanCode.isNotEmpty() && cleanName.isNotEmpty() && cleanBreed.isNotEmpty()) {
                add("\"$cleanCode\" $cleanName $cleanBreed bull")
            }
            // 3. Exact straw code + name
            if (cleanCode.isNotEmpty() && cleanName.isNotEmpty()) {
                add("\"$cleanCode\" $cleanName bull")
            }
            // 4. Exact straw code + breed
            if (cleanCode.isNotEmpty() && cleanBreed.isNotEmpty()) {
                add("\"$cleanCode\" $cleanBreed bull")
            }
            // 5. Exact straw code alone (only useful for real stud codes with >= 5 chars)
            if (cleanCode.length >= 5) {
                add("\"$cleanCode\" bull")
            }
            // 6. Specific bull name + breed (no generic breed-only fallback!)
            if (cleanName.isNotEmpty() && cleanBreed.isNotEmpty() && !cleanName.equals(cleanBreed, ignoreCase = true)) {
                add("\"$cleanName\" $cleanBreed bull")
            }
            if (cleanName.isNotEmpty() && simplifiedBreed.isNotEmpty() && !simplifiedBreed.equals(cleanBreed, ignoreCase = true)) {
                add("\"$cleanName\" $simplifiedBreed bull")
            }
            if (cleanName.isNotEmpty() && cleanBreed.isNotEmpty()) {
                add("\"$cleanName\" $cleanBreed toro")
            }
        }.map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase(Locale.US) }
    }

    internal fun scoreCandidate(
        candidate: RawImageCandidate,
        codigo: String,
        nombre: String,
        raza: String,
        legacyBullLabel: String = ""
    ): BullImageSearchResult? {
        if (!isSafeHttpsImageUrl(candidate.imageUrl)) return null
        if (candidate.width in 1..149 || candidate.height in 1..119) return null

        val sourceDomain = extractSourceDomain(candidate.sourcePageUrl, candidate.imageUrl)
        if (blockedSourceDomains.any { sourceDomain.contains(it) }) return null

        val combinedText = normalizeText("${candidate.title} ${candidate.sourcePageUrl} ${candidate.imageUrl}")
        if (blockedTitleTokens.any { token -> combinedText.contains(token) }) return null

        val targetCanonicalCode = canonicalStrawCode(codigo)
        val combinedCompact = combinedText.replace(Regex("""[^a-z0-9]"""), "")

        // Reject if candidate mentions a DIFFERENT NAAB bull code
        val candidateNaabCodes = naabCodeRegex.findAll(combinedText)
            .map { match ->
                val stud = match.groupValues[1].trimStart('0').ifEmpty { "0" }
                "$stud${match.groupValues[2]}${match.groupValues[3]}"
            }
            .toSet()

        val matchedExactCode = targetCanonicalCode.length >= 4 && (
            combinedCompact.contains(targetCanonicalCode) ||
                candidateNaabCodes.contains(targetCanonicalCode)
            )

        if (!matchedExactCode && targetCanonicalCode.length >= 5 && naabCodeRegex.containsMatchIn(normalizeText(codigo))) {
            // If we're searching for a specific NAAB code and the candidate explicitly names a DIFFERENT NAAB code, reject it.
            if (candidateNaabCodes.isNotEmpty()) return null
        } else if (candidateNaabCodes.isNotEmpty() && !matchedExactCode && targetCanonicalCode.length >= 4) {
            // Even for non-NAAB straw codes, reject images clearly tagged to another NAAB bull.
            return null
        }

        val nameTokens = extractDistinctiveTokens(nombre, fillerNameTokens)
        val matchedNameTokens = nameTokens.count { token ->
            Regex("""\b${Regex.escape(token)}\b""").containsMatchIn(combinedText) ||
                (token.length >= 5 && combinedText.contains(token))
        }
        val matchedAllKeyNameTokens = nameTokens.isNotEmpty() && matchedNameTokens == nameTokens.size
        val matchedStrongName = nameTokens.isNotEmpty() && (
            matchedAllKeyNameTokens ||
                (nameTokens.size >= 2 && matchedNameTokens >= 2)
            )

        val breedSource = raza.ifBlank { legacyBullLabel }
        val breedTokens = extractDistinctiveTokens(breedSource, spanishBreedAdjectives)
        val matchedBreed = breedTokens.any { token ->
            Regex("""\b${Regex.escape(token)}\b""").containsMatchIn(combinedText) ||
                (token.length >= 5 && combinedText.contains(token))
        }

        val isCattleContext = combinedText.contains("bull") ||
            combinedText.contains("toro") ||
            combinedText.contains("sire") ||
            combinedText.contains("semen") ||
            combinedText.contains("cattle") ||
            combinedText.contains("bovino") ||
            combinedText.contains("ganado") ||
            combinedText.contains("cebu") ||
            combinedText.contains("zebu") ||
            trustedBullDomains.any { sourceDomain.contains(it) }

        val isTrustedStud = trustedBullDomains.any { sourceDomain.contains(it) }

        var score = 0
        if (matchedExactCode) score += 100
        score += matchedNameTokens * 35
        if (matchedAllKeyNameTokens) score += 20
        if (matchedBreed) score += 25
        if (isTrustedStud) score += 20
        if (isCattleContext) score += 10

        val matchLevel = when {
            matchedExactCode && (isCattleContext || matchedBreed || matchedNameTokens > 0) -> {
                BullImageMatchLevel.EXACT_CODE
            }
            matchedStrongName && matchedBreed && isCattleContext -> {
                BullImageMatchLevel.NAME_AND_BREED
            }
            matchedAllKeyNameTokens && isTrustedStud && (matchedBreed || nameTokens.size >= 2) -> {
                BullImageMatchLevel.NAME_ONLY
            }
            else -> return null
        }

        return BullImageSearchResult(
            imageUrl = candidate.imageUrl.trim(),
            title = candidate.title.trim(),
            sourceDomain = sourceDomain,
            matchLevel = matchLevel,
            score = score
        )
    }

    internal fun extractDuckDuckGoVqd(html: String): String? {
        for (pattern in vqdPatterns) {
            val match = pattern.find(html)
            val token = match?.groupValues?.getOrNull(1)?.trim()
            if (!token.isNullOrBlank()) return token
        }
        return null
    }

    internal fun parseDuckDuckGoImageResults(jsonBody: String): List<RawImageCandidate> {
        val root = runCatching { JSONObject(jsonBody) }.getOrNull() ?: return emptyList()
        val results = root.optJSONArray("results") ?: return emptyList()
        return buildList {
            for (i in 0 until results.length()) {
                val obj = results.optJSONObject(i) ?: continue
                val image = obj.optString("image", "").trim()
                val thumbnail = obj.optString("thumbnail", "").trim()
                val title = obj.optString("title", "").trim()
                val sourceUrl = obj.optString("url", "").trim()
                val width = obj.optInt("width", 0)
                val height = obj.optInt("height", 0)
                val preferredUrl = if (isSafeHttpsImageUrl(image)) image else thumbnail
                if (isSafeHttpsImageUrl(preferredUrl)) {
                    add(
                        RawImageCandidate(
                            imageUrl = preferredUrl,
                            title = title,
                            sourcePageUrl = sourceUrl,
                            width = width,
                            height = height
                        )
                    )
                }
            }
        }
    }

    internal fun parseWikimediaCandidates(jsonBody: String): List<RawImageCandidate> {
        val root = runCatching { JSONObject(jsonBody) }.getOrNull() ?: return emptyList()
        val pages = root.optJSONObject("query")?.optJSONObject("pages") ?: return emptyList()
        val candidates = mutableListOf<Pair<Int, RawImageCandidate>>()
        val keys = pages.keys()
        while (keys.hasNext()) {
            val page = pages.optJSONObject(keys.next()) ?: continue
            val index = page.optInt("index", Int.MAX_VALUE)
            val title = page.optString("title", "")
            val infoArray = page.optJSONArray("imageinfo") ?: continue
            val info = infoArray.optJSONObject(0) ?: continue
            val mime = info.optString("mime", "").lowercase(Locale.US)
            if (mime !in allowedMimeTypes) continue
            val thumbUrl = info.optString("thumburl", "").trim()
            val originalUrl = info.optString("url", "").trim()
            val descUrl = info.optString("descriptionurl", "https://commons.wikimedia.org").trim()
            val selectedUrl = thumbUrl.ifBlank { originalUrl }
            val width = info.optInt("thumbwidth", info.optInt("width", 0))
            val height = info.optInt("thumbheight", info.optInt("height", 0))
            if (isSafeHttpsImageUrl(selectedUrl)) {
                candidates.add(
                    index to RawImageCandidate(
                        imageUrl = selectedUrl,
                        title = title,
                        sourcePageUrl = descUrl,
                        width = width,
                        height = height
                    )
                )
            }
        }
        return candidates.sortedBy { it.first }.map { it.second }
    }

    suspend fun findBullImage(
        codigo: String,
        nombre: String,
        raza: String,
        legacyBullLabel: String = "",
        excludeUrls: Set<String> = emptySet()
    ): BullImageSearchResult? = withContext(Dispatchers.IO) {
        val cacheKey = "${canonicalStrawCode(codigo)}|${normalizeText(nombre)}|${normalizeText(raza)}|${normalizeText(legacyBullLabel)}"
        val excludedNormalized = excludeUrls.map { it.trim() }.toSet()

        val cached = verifiedCandidatesCache[cacheKey]
        if (!cached.isNullOrEmpty()) {
            return@withContext cached.firstOrNull { it.imageUrl !in excludedNormalized }
        }

        val queries = buildSearchQueries(
            codigo = codigo,
            nombre = nombre,
            raza = raza,
            legacyBullLabel = legacyBullLabel
        )
        if (queries.isEmpty()) return@withContext null

        val scoredMatches = mutableListOf<BullImageSearchResult>()
        val seenUrls = mutableSetOf<String>()

        fun collectScored(rawCandidates: List<RawImageCandidate>) {
            for (raw in rawCandidates) {
                val scored = scoreCandidate(
                    candidate = raw,
                    codigo = codigo,
                    nombre = nombre,
                    raza = raza,
                    legacyBullLabel = legacyBullLabel
                ) ?: continue
                if (seenUrls.add(scored.imageUrl)) {
                    scoredMatches.add(scored)
                }
            }
        }

        // 1. Real web image search (indexes official bull studs: Select Sires, ABS, Alta, Semex, STgenetics, etc.)
        for (query in queries) {
            val webCandidates = fetchDuckDuckGoCandidates(query)
            collectScored(webCandidates)
            val bestSoFar = scoredMatches.maxByOrNull { it.score }
            if (bestSoFar != null && bestSoFar.matchLevel == BullImageMatchLevel.EXACT_CODE && scoredMatches.size >= 3) {
                break
            }
        }

        // 2. Secondary strict Wikimedia Commons search (only if no exact code match yet)
        if (scoredMatches.none { it.matchLevel == BullImageMatchLevel.EXACT_CODE }) {
            for (query in queries.take(4)) {
                val wikiCandidates = fetchWikimediaCandidates(query)
                collectScored(wikiCandidates)
            }
        }

        val ordered = scoredMatches
            .sortedWith(
                compareBy<BullImageSearchResult> { it.matchLevel.ordinal }
                    .thenByDescending { it.score }
            )
            .distinctBy { it.imageUrl }

        if (ordered.isNotEmpty()) {
            verifiedCandidatesCache[cacheKey] = ordered
        }

        ordered.firstOrNull { it.imageUrl !in excludedNormalized }
    }

    suspend fun findBullImageUrl(
        codigo: String,
        nombre: String,
        raza: String,
        legacyBullLabel: String = "",
        excludeUrls: Set<String> = emptySet()
    ): String? = findBullImage(
        codigo = codigo,
        nombre = nombre,
        raza = raza,
        legacyBullLabel = legacyBullLabel,
        excludeUrls = excludeUrls
    )?.imageUrl

    private fun fetchDuckDuckGoCandidates(query: String): List<RawImageCandidate> {
        val searchUrl = "https://duckduckgo.com/".toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("q", query)
            ?.addQueryParameter("iax", "images")
            ?.addQueryParameter("ia", "images")
            ?.build()
            ?: return emptyList()

        val vqd = runCatching {
            val htmlReq = Request.Builder()
                .url(searchUrl)
                .header("User-Agent", WEB_USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml")
                .header("Accept-Language", "en-US,en;q=0.9,es;q=0.8")
                .get()
                .build()
            client.newCall(htmlReq).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val html = response.body?.string().orEmpty()
                extractDuckDuckGoVqd(html)
            }
        }.getOrNull() ?: return emptyList()

        val jsonUrl = "https://duckduckgo.com/i.js".toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("l", "wt-wt")
            ?.addQueryParameter("o", "json")
            ?.addQueryParameter("q", query)
            ?.addQueryParameter("vqd", vqd)
            ?.addQueryParameter("f", ",,,")
            ?.addQueryParameter("p", "1")
            ?.build()
            ?: return emptyList()

        return runCatching {
            val jsonReq = Request.Builder()
                .url(jsonUrl)
                .header("User-Agent", WEB_USER_AGENT)
                .header("Referer", "https://duckduckgo.com/")
                .header("Accept", "application/json")
                .get()
                .build()
            client.newCall(jsonReq).execute().use { response ->
                if (!response.isSuccessful) return emptyList()
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return emptyList()
                parseDuckDuckGoImageResults(body)
            }
        }.getOrDefault(emptyList())
    }

    private fun fetchWikimediaCandidates(query: String): List<RawImageCandidate> {
        val url = "https://commons.wikimedia.org/w/api.php".toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("action", "query")
            ?.addQueryParameter("generator", "search")
            ?.addQueryParameter("gsrnamespace", "6")
            ?.addQueryParameter("gsrlimit", "10")
            ?.addQueryParameter("gsrsearch", query)
            ?.addQueryParameter("prop", "imageinfo")
            ?.addQueryParameter("iiprop", "url|mime|size")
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
                parseWikimediaCandidates(body)
            }
        }.getOrDefault(emptyList())
    }
}
