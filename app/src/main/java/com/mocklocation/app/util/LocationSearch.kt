package com.mocklocation.app.util

import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import com.mocklocation.app.data.LocationItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object LocationSearch {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()

    private const val NOMINATIM_URL = "https://nominatim.openstreetmap.org/search"
    private const val REVERSE_URL = "https://nominatim.openstreetmap.org/reverse"

    suspend fun search(query: String, limit: Int = 5): List<LocationItem> {
        return withContext(Dispatchers.IO) {
            try {
                val encodedQuery = URLEncoder.encode(query, "UTF-8")
                val url = "$NOMINATIM_URL?q=$encodedQuery&format=json&limit=$limit&addressdetails=1"
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "MockLocationApp/1.0")
                    .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
                    .build()

                val response = client.newCall(request).execute()
                val body = response.body?.string() ?: return@withContext emptyList()
                val results: Array<NominatimResult> = gson.fromJson(body, Array<NominatimResult>::class.java)
                results.map { it.toLocationItem() }.toList()
            } catch (e: Exception) {
                e.printStackTrace()
                emptyList()
            }
        }
    }

    suspend fun reverseGeocode(lat: Double, lon: Double): String {
        return withContext(Dispatchers.IO) {
            try {
                val url = "$REVERSE_URL?lat=$lat&lon=$lon&format=json&zoom=18&addressdetails=1"
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "MockLocationApp/1.0")
                    .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
                    .build()

                val response = client.newCall(request).execute()
                val body = response.body?.string() ?: return@withContext "未知位置"
                val result = gson.fromJson(body, NominatimResult::class.java)
                result.display_name ?: "未知位置"
            } catch (e: Exception) {
                "未知位置"
            }
        }
    }
}

data class NominatimResult(
    @SerializedName("place_id") val place_id: Long?,
    @SerializedName("display_name") val display_name: String?,
    @SerializedName("name") val name: String?,
    @SerializedName("lat") val lat: String?,
    @SerializedName("lon") val lon: String?,
    @SerializedName("address") val address: NominatimAddress?
) {
    fun toLocationItem(): LocationItem {
        val latitude = lat?.toDoubleOrNull() ?: 0.0
        val longitude = lon?.toDoubleOrNull() ?: 0.0
        val addressParts = mutableListOf<String>()
        address?.let { addr ->
            addr.road?.let { addressParts.add(it) }
            addr.city?.let { addressParts.add(it) }
            addr.state?.let { addressParts.add(it) }
            addr.country?.let { addressParts.add(it) }
        }
        val addressStr = addressParts.joinToString(", ").ifEmpty {
            display_name ?: "未知地址"
        }
        return LocationItem(latitude, longitude, name ?: display_name ?: "搜索结果", addressStr)
    }
}

data class NominatimAddress(
    val road: String?,
    val city: String?,
    val state: String?,
    val country: String?
)
