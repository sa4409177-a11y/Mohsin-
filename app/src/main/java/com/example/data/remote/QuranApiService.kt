package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class RemoteAyah(
    val chapter: Int,
    val verse: Int,
    val text: String
)

class QuranApiService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    companion object {
        const val URDU_TAQI_USMANI_EDITION = "urd-muhammadtaqiusm"
        const val ARABIC_UTHMANI_EDITION = "ara-quranuthmanienc"
        const val ARABIC_INDOPAK_EDITION = "ara-quranindopak"
        private const val BASE_CDN = "https://cdn.jsdelivr.net/gh/fawazahmed0/quran-api@1/editions"
    }

    suspend fun fetchSurah(edition: String, surahNumber: Int): List<RemoteAyah> = withContext(Dispatchers.IO) {
        val primaryUrl = "$BASE_CDN/$edition/$surahNumber.min.json"
        val body = executeGet(primaryUrl)
        if (body != null) {
            val parsed = parseChapterJson(body, surahNumber)
            if (parsed.isNotEmpty()) return@withContext parsed
        }

        // Fallback for Arabic Uthmani via AlQuran Cloud if CDN fails
        if (edition.startsWith("ara-")) {
            val fallbackBody = executeGet("https://api.alquran.cloud/v1/surah/$surahNumber/quran-uthmani")
            if (fallbackBody != null) {
                val parsedFallback = parseAlQuranCloudSurah(fallbackBody, surahNumber)
                if (parsedFallback.isNotEmpty()) return@withContext parsedFallback
            }
        }

        throw IllegalStateException("سورت $surahNumber کا مستند متن حاصل نہیں ہو سکا۔ انٹرنیٹ کنکشن چیک کریں۔")
    }

    suspend fun fetchFullQuran(edition: String): List<RemoteAyah> = withContext(Dispatchers.IO) {
        val url = "$BASE_CDN/$edition.min.json"
        val body = executeGet(url)
            ?: throw IllegalStateException("مکمل قرآن ڈاؤن لوڈ نہیں ہو سکا۔ انٹرنیٹ کنکشن چیک کریں۔")
        val parsed = parseFullQuranJson(body)
        if (parsed.isEmpty()) {
            throw IllegalStateException("قرآنی ڈیٹا پڑھنے میں دشواری پیش آئی۔")
        }
        parsed
    }

    private fun executeGet(url: String): String? {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .build()
        return try {
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) response.body?.string() else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseChapterJson(jsonStr: String, defaultChapter: Int): List<RemoteAyah> {
        val root = JSONObject(jsonStr)
        val array: JSONArray = when {
            root.has("chapter") && root.get("chapter") is JSONArray -> root.getJSONArray("chapter")
            root.has("verses") && root.get("verses") is JSONArray -> root.getJSONArray("verses")
            root.has("quran") && root.get("quran") is JSONArray -> root.getJSONArray("quran")
            else -> return emptyList()
        }
        val list = ArrayList<RemoteAyah>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val ch = obj.optInt("chapter", defaultChapter)
            val verse = obj.optInt("verse", i + 1)
            val text = obj.optString("text", "").trim()
            if (text.isNotEmpty()) {
                list.add(RemoteAyah(ch, verse, text))
            }
        }
        return list
    }

    private fun parseFullQuranJson(jsonStr: String): List<RemoteAyah> {
        val root = JSONObject(jsonStr)
        val array = root.optJSONArray("quran") ?: return emptyList()
        val list = ArrayList<RemoteAyah>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val ch = obj.optInt("chapter", 0)
            val verse = obj.optInt("verse", 0)
            val text = obj.optString("text", "").trim()
            if (ch in 1..114 && verse >= 1 && text.isNotEmpty()) {
                list.add(RemoteAyah(ch, verse, text))
            }
        }
        return list
    }

    private fun parseAlQuranCloudSurah(jsonStr: String, surahNumber: Int): List<RemoteAyah> {
        val root = JSONObject(jsonStr)
        val data = root.optJSONObject("data") ?: return emptyList()
        val ayahs = data.optJSONArray("ayahs") ?: return emptyList()
        val list = ArrayList<RemoteAyah>(ayahs.length())
        for (i in 0 until ayahs.length()) {
            val obj = ayahs.getJSONObject(i)
            val verse = obj.optInt("numberInSurah", i + 1)
            val text = obj.optString("text", "").trim()
            if (text.isNotEmpty()) {
                list.add(RemoteAyah(surahNumber, verse, text))
            }
        }
        return list
    }
}
