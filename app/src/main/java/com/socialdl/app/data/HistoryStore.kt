package com.socialdl.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class HistoryStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadAll(): List<DownloadItem> {
        val raw = prefs.getString(KEY_ITEMS, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val platformName = obj.optString("platform", SocialPlatform.OTHER.name)
                    val platform = runCatching { SocialPlatform.valueOf(platformName) }
                        .getOrDefault(SocialPlatform.OTHER)
                    add(
                        DownloadItem(
                            id = obj.getString("id"),
                            title = obj.optString("title", "Video"),
                            url = obj.optString("url", ""),
                            platform = platform,
                            qualityLabel = obj.optString("qualityLabel", ""),
                            fileName = obj.optString("fileName", ""),
                            contentUri = obj.optString("contentUri", ""),
                            mimeType = obj.optString("mimeType", "video/mp4"),
                            fileSizeBytes = obj.optLong("fileSizeBytes", 0L),
                            timestampMs = obj.optLong("timestampMs", 0L)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun add(item: DownloadItem): List<DownloadItem> {
        val updated = (listOf(item) + loadAll().filterNot { it.id == item.id }).take(MAX_ITEMS)
        saveAll(updated)
        return updated
    }

    fun remove(id: String): List<DownloadItem> {
        val updated = loadAll().filterNot { it.id == id }
        saveAll(updated)
        return updated
    }

    fun clearAll(): List<DownloadItem> {
        prefs.edit().remove(KEY_ITEMS).apply()
        return emptyList()
    }

    private fun saveAll(items: List<DownloadItem>) {
        val array = JSONArray()
        items.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("title", item.title)
                put("url", item.url)
                put("platform", item.platform.name)
                put("qualityLabel", item.qualityLabel)
                put("fileName", item.fileName)
                put("contentUri", item.contentUri)
                put("mimeType", item.mimeType)
                put("fileSizeBytes", item.fileSizeBytes)
                put("timestampMs", item.timestampMs)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_ITEMS, array.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "social_dl_history"
        private const val KEY_ITEMS = "download_items_json"
        private const val MAX_ITEMS = 100
    }
}
