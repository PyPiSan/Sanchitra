package com.pypisan.sanchitra.data.repositories

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.core.text.HtmlCompat
import androidx.room.withTransaction
import com.pypisan.sanchitra.data.entities.ChannelEntity
import com.pypisan.sanchitra.data.util.M3uParser
import com.pypisan.sanchitra.presentation.screens.mediamanager.StreamType
import com.pypisan.sanchitra.presentation.screens.mediamanager.TestStreamData
import com.pypisan.sanchitra.storage.AppDatabase
import com.pypisan.sanchitra.storage.ChannelDao
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLDecoder
import javax.inject.Inject
import javax.inject.Singleton

enum class ImportMode {
    M3U, JSON
}

@Singleton
class ChannelRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val db: AppDatabase,
    private val dao: ChannelDao
) {
    fun observeAllChannels(): Flow<List<ChannelEntity>> = dao.observeAll()
    fun observeCategories(): Flow<List<String>> = dao.observeCategories()
    fun observeByCategory(category: String): Flow<List<ChannelEntity>> =
        dao.observeByCategory(category)

    suspend fun importFromUrl(
        url: String,
        defaultNetwork: String = "Web Playlist"
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val formattedUrl = formatAndValidateSourceUrl(url)
            val cleanDefaultNetwork = formatDisplayText(defaultNetwork) ?: "Web Playlist"
            val urlMode = detectModeFromUrl(formattedUrl)

//            Log.d("ChannelImport", "Fetching [$mode] URL: $formattedUrl")
            val raw = downloadText(formattedUrl).removePrefix("\uFEFF").trim()
//            Log.d("ChannelImport", "Downloaded ${raw.length} chars")
            require(raw.isNotBlank()) { "Downloaded playlist is empty." }

            // Auto-detect from URL end first; fallback to content if URL has no extension
            val resolvedMode = urlMode ?: detectModeFromContent(raw)
//            Log.d("ChannelImport", "Resolved mode: $resolvedMode")

            val rawParsed = parseByMode(raw, resolvedMode, cleanDefaultNetwork)
            val validChannels = validateAndFormatChannels(rawParsed, cleanDefaultNetwork)

//            validChannels.take(3).forEachIndexed { i, ch ->
//                Log.d(
//                    "ChannelImport",
//                    "Sample[$i]: name=${ch.name}, cat=${ch.category}, url=${ch.streamUrl}"
//                )
//            }

            require(validChannels.isNotEmpty()) {
                "No valid playable channels found in $resolvedMode URL."
            }

            val savedCount = saveInTransaction(validChannels)

//            val totalInDb = dao.getAllIdentities().size
//            Log.d("ChannelImport", "Saved $savedCount channels! Total rows in Room DB: $totalInDb")

            savedCount

        }.onFailure { e ->
            Log.e("ChannelImport", "Import failed for $url", e)
        }
    }

    suspend fun testLiveStream(
        testStreamData: TestStreamData,
    ): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            require(testStreamData.streamUrl.isNotBlank()) {
                "Stream URL cannot be empty."
            }

            // 1. Format license key as clearKeyKid:clearKeyHex (or fallback to licenseUrl)
            val resolvedLicenseKey =
                if (testStreamData.clearKeyKid.isNotBlank() || testStreamData.clearKeyHex.isNotBlank()) {
                    "${testStreamData.clearKeyKid}:${testStreamData.clearKeyHex}"
                } else {
                    testStreamData.licenseUrl
                }

            // 2. Build the ChannelEntity
            val channelEntity = ChannelEntity(
                name = testStreamData.streamName.ifBlank { "Test Stream" },
                streamUrl = testStreamData.streamUrl.trim(),
                category = "Test",
                logoUrl = testStreamData.logoUrl,
                isDrm = testStreamData.streamType != StreamType.HLS,
                licenseKey = resolvedLicenseKey,
                licenseUrl = testStreamData.licenseUrl,
                isActive = true,
                updatedOn = ChannelEntity.nowUtcIso(),
                insertedOn = ChannelEntity.nowUtcIso(),
                // headers are left out as requested
            )

            // 3. Save using the transaction wrapper and return the ID
            saveSingleInTransaction(channelEntity)
        }.onFailure { e ->
            Log.e("ChannelImport", "Test stream failed for ${testStreamData.streamUrl}", e)
        }
    }

    private fun detectModeFromUrl(formattedUrl: String): ImportMode? {
        val path = runCatching { URI(formattedUrl).path }.getOrNull()
        return detectModeFromFileName(path)
    }

    private fun detectModeFromFileName(pathOrName: String?): ImportMode? {
        val lower = pathOrName?.lowercase().orEmpty()
        return when {
            lower.endsWith(".json") -> ImportMode.JSON
            lower.endsWith(".m3u") || lower.endsWith(".m3u8") -> ImportMode.M3U
            else -> null
        }
    }

    private fun detectModeFromContent(raw: String): ImportMode {
        val trimmed = raw.trim()
        return if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            ImportMode.JSON
        } else {
            ImportMode.M3U
        }
    }

    suspend fun importFromUri(
        uri: Uri, mode: ImportMode? = null, // null = auto-detect, or pass M3U / JSON explicitly
        defaultCategory: String = "Local Playlist"
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanDefaultCategory = formatDisplayText(defaultCategory) ?: "Local Playlist"
            val raw = context.contentResolver.openInputStream(uri)?.use {
                it.bufferedReader().readText()
            }?.removePrefix("\uFEFF")?.trim() ?: error("Unable to read selected file.")

            require(raw.isNotBlank()) { "Selected file is empty." }

            val rawParsed = if (mode != null) {
                parseByMode(raw, mode, cleanDefaultCategory)
            } else {
                parseAuto(raw, cleanDefaultCategory)
            }

            val validChannels = validateAndFormatChannels(rawParsed, cleanDefaultCategory)
            require(validChannels.isNotEmpty()) { "No valid playable channels found in file." }

            saveInTransaction(validChannels)
        }
    }

    suspend fun updateChannel(channel: ChannelEntity) = withContext(Dispatchers.IO) {
        dao.update(channel.copy(updatedOn = ChannelEntity.nowUtcIso()))
    }

    suspend fun deleteChannel(channelId: Long) = withContext(Dispatchers.IO) {
        dao.deleteById(channelId)
    }

    suspend fun deleteCategory(category: String) = withContext(Dispatchers.IO) {
        dao.deleteByCategory(category)
    }

    suspend fun getChannelById(channelId: Long): ChannelEntity? = withContext(Dispatchers.IO) {
        dao.getById(channelId)
    }

    private suspend fun saveInTransaction(incoming: List<ChannelEntity>): Int {
        return db.withTransaction {
            val existingByUrl = dao.getAllIdentities().associateBy { it.streamUrl }
            val now = ChannelEntity.nowUtcIso()

            // Deduplicate within the incoming file and preserve existing id + inserted_on
            val prepared = incoming.associateBy { it.streamUrl }.values.map { item ->
                val existing = existingByUrl[item.streamUrl]
                if (existing != null) {
                    item.copy(
                        id = existing.id, insertedOn = existing.insertedOn, updatedOn = now
                    )
                } else {
                    item.copy(insertedOn = now, updatedOn = now)
                }
            }

            dao.upsertAll(prepared)
            prepared.size
        }
    }


    private suspend fun saveSingleInTransaction(item: ChannelEntity): Long {
        return db.withTransaction {
            // Fetch existing identities to check if this streamUrl is already saved
            val existingByUrl = dao.getAllIdentities().associateBy { it.streamUrl }
            val now = ChannelEntity.nowUtcIso()

            val existing = existingByUrl[item.streamUrl]

            // If it exists, keep its original ID and insertedOn. If new, set timestamps to now.
            val prepared = if (existing != null) {
                item.copy(
                    id = existing.id,
                    insertedOn = existing.insertedOn,
                    updatedOn = now
                )
            } else {
                item.copy(
                    insertedOn = now,
                    updatedOn = now
                )
            }

            // Upsert the single item and return its row ID
            val upsertedId = dao.upsert(prepared)
            // Room @Upsert returns -1L if the row was updated instead of newly inserted
            if (upsertedId == -1L && existing != null) existing.id else upsertedId
        }
    }

    private fun parseByMode(
        content: String, mode: ImportMode, defaultNetwork: String
    ): List<ChannelEntity> {
        val trimmed = content.trim()
        return when (mode) {
            ImportMode.M3U -> {
                require(!trimmed.startsWith("{") && !trimmed.startsWith("[")) {
                    "Selected M3U mode, but the link returned JSON."
                }
                require(
                    !trimmed.startsWith(
                        "<!DOCTYPE", ignoreCase = true
                    ) && !trimmed.startsWith("<html", ignoreCase = true)
                ) {
                    "URL returned an HTML webpage instead of an M3U playlist."
                }
                M3uParser.parse(trimmed, defaultNetwork)
            }

            ImportMode.JSON -> {
                require(trimmed.startsWith("{") || trimmed.startsWith("[")) {
                    "Selected JSON mode, but the link did not return valid JSON."
                }
                parseJsonChannels(trimmed)
            }
        }
    }

    private fun parseAuto(content: String, defaultCategory: String): List<ChannelEntity> {
        val trimmed = content.trim()
        return if (trimmed.startsWith("[") || trimmed.startsWith("{")) {
            parseJsonChannels(trimmed)
        } else {
            M3uParser.parse(trimmed, defaultCategory)
        }
    }

    private fun validateAndFormatChannels(
        channels: List<ChannelEntity>, defaultNetwork: String
    ): List<ChannelEntity> {
        return channels.mapNotNull { ch ->
            val validStreamUrl = formatAndValidateStreamUrl(ch.streamUrl) ?: return@mapNotNull null
            val cleanName = formatDisplayText(ch.name) ?: return@mapNotNull null
            val cleanCategory = formatDisplayText(ch.category) ?: "Live"

            ch.copy(
                name = cleanName,
                network = defaultNetwork,
                category = cleanCategory,
                streamUrl = validStreamUrl,
                logoUrl = formatOptionalHttpUrl(ch.logoUrl),
                bannerUrl = formatOptionalHttpUrl(ch.bannerUrl),
                epgUrl = formatOptionalHttpUrl(ch.epgUrl),
                licenseUrl = formatOptionalHttpUrl(ch.licenseUrl)
            )
        }
    }

    private fun formatAndValidateSourceUrl(rawUrl: String): String {
        var formatted = rawUrl.trim().replace(" ", "%20")
        require(formatted.isNotBlank()) { "Playlist URL cannot be empty." }

        if (!formatted.startsWith("http://", ignoreCase = true) && !formatted.startsWith(
                "https://", ignoreCase = true
            )
        ) {
            formatted = "https://$formatted"
        }

        val uri = runCatching { URI(formatted) }.getOrNull()
        require(uri != null && !uri.host.isNullOrBlank()) {
            "Invalid playlist URL: $rawUrl"
        }
        return formatted
    }

    private fun formatAndValidateStreamUrl(rawUrl: String?): String? {
        val cleaned = rawUrl?.trim()?.replace("\r", "")?.replace("\n", "")?.replace(" ", "%20")
            ?.takeIf { it.isNotBlank() } ?: return null

        val uri = runCatching { URI(cleaned) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        uri.host?.takeIf { it.isNotBlank() } ?: return null

        // Direct live-streaming protocols (rtsp://, rtmp://, udp://, etc.)
        if (scheme in VALID_DIRECT_STREAM_SCHEMES) {
            return cleaned
        }

        if (scheme !in VALID_HTTP_SCHEMES) return null

        val path = uri.path?.lowercase().orEmpty()
        val hasValidExtension = VALID_STREAM_EXTENSIONS.any { ext ->
            path.endsWith(ext) || path.contains("$ext/") // handles e.g. ".ism/manifest"
        }

        return if (hasValidExtension) cleaned else null
    }

    private fun formatOptionalHttpUrl(rawUrl: String?): String? {
        val cleaned = rawUrl?.trim()?.replace(" ", "%20")?.takeIf { it.isNotBlank() } ?: return null

        val uri = runCatching { URI(cleaned) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        if (scheme !in VALID_HTTP_SCHEMES || uri.host.isNullOrBlank()) return null

        return cleaned
    }

    private fun formatDisplayText(raw: String?): String? {
        val cleaned = raw?.let(::decodePercentEncoding)?.let(::decodeHtmlEntities)
            ?.replace(WHITESPACE_REGEX, " ")?.trim(' ', '"', '\'', '-', '|', ',')
            ?.takeIf { it.isNotBlank() } ?: return null

        val lower = cleaned.lowercase()
        if (lower in DUMMY_VALUES) return null
        if (lower.startsWith("http://") || lower.startsWith("https://")) return null

        return cleaned
    }

    private fun decodeHtmlEntities(input: String): String {
        if (!input.contains('&')) return input
        return HTML_ENTITY_REGEX.replace(input) { match ->
            when (match.value.lowercase()) {
                "&amp;" -> "&"
                "&apos;", "&#39;", "&#x27;" -> "'"
                "&quot;" -> "\""
                "&lt;" -> "<"
                "&gt;" -> ">"
                "&nbsp;" -> " "
                else -> HtmlCompat.fromHtml(match.value, HtmlCompat.FROM_HTML_MODE_LEGACY)
                    .toString()
            }
        }
    }

    private fun decodePercentEncoding(input: String): String {
        if (!input.contains('%')) return input
        return PERCENT_SEQ_REGEX.replace(input) { match ->
            runCatching {
                URLDecoder.decode(match.value, Charsets.UTF_8.name())
            }.getOrDefault(match.value)
        }
    }

    private fun downloadText(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 20_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "SanchitraTV/1.0")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) error("HTTP $code while fetching playlist")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun parseJsonChannels(raw: String): List<ChannelEntity> {
        val array = if (raw.startsWith("[")) {
            JSONArray(raw)
        } else {
            val obj = JSONObject(raw)
            obj.optJSONArray("channels") ?: JSONArray().put(obj)
        }

        val result = mutableListOf<ChannelEntity>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val name = obj.optNonBlankString("name") ?: continue
            val category = obj.optNonBlankString("category") ?: continue
            val streamUrl = obj.optNonBlankString("stream_url") ?: continue

            val now = ChannelEntity.nowUtcIso()
            result += ChannelEntity(
                id = obj.optLong("id", 0L),
                name = name,
                category = category,
                streamUrl = streamUrl,
                network = obj.optNullableString("network"),
                country = obj.optNullableString("country") ?: "IN",
                language = obj.optNullableString("language") ?: "English",
                logoUrl = obj.optNullableString("logo_url"),
                bannerUrl = obj.optNullableString("banner_url"),
                epgUrl = obj.optNullableString("epg_url"),
                licenseKey = obj.optNullableString("license_key"),
                licenseUrl = obj.optNullableString("license_url"),
                isFeatured = obj.optBoolean("is_featured", false),
                isDrm = obj.optBoolean("is_drm", false),
                isActive = obj.optBoolean("is_active", true),
                isGeoRestricted = obj.optBoolean("is_geo_restricted", true),
                insertedOn = obj.optNonBlankString("inserted_on") ?: now,
                updatedOn = obj.optNonBlankString("updated_on") ?: now,
            )
        }
        return result
    }

    private fun JSONObject.optNonBlankString(key: String): String? =
        if (isNull(key)) null else optString(key).trim().takeIf { it.isNotEmpty() }

    private fun JSONObject.optNullableString(key: String): String? =
        if (isNull(key)) null else optString(key).trim().takeIf { it.isNotEmpty() }

    private fun JSONObject.optNullableLong(key: String): Long? =
        if (isNull(key)) null else optLong(key)

    private companion object {
        val VALID_HTTP_SCHEMES = setOf("http", "https")
        val VALID_DIRECT_STREAM_SCHEMES = setOf("rtsp", "rtmp", "rtmps", "udp", "rtp")
        val VALID_STREAM_EXTENSIONS = setOf(
            ".m3u8",
            ".m3u",
            ".ts",
            ".mpd",
            ".mp4",
            ".mkv",
            ".webm",
            ".flv",
            ".mov",
            ".aac",
            ".mp3",
            ".ism"
        )
        val DUMMY_VALUES = setOf(
            "null", "undefined", "n/a", "na", "none", "unknown", "dummy", "untitled"
        )
        val WHITESPACE_REGEX = Regex("[\\s\\u00A0]+")
        val HTML_ENTITY_REGEX = Regex("&(?:#[0-9]+|#x[0-9a-fA-F]+|[a-zA-Z][a-zA-Z0-9]+);")

        val PERCENT_SEQ_REGEX = Regex("(?:%[0-9A-Fa-f]{2})+")
    }
}