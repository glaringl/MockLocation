package com.mocklocation.app.util

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.mocklocation.app.data.LocationItem

class FavoriteManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("favorites", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun getFavorites(): List<LocationItem> {
        val json = prefs.getString(KEY_FAVORITES, null) ?: return emptyList()
        val type = object : TypeToken<List<LocationItem>>() {}.type
        return try {
            gson.fromJson(json, type) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun addFavorite(location: LocationItem) {
        val favorites = getFavorites().toMutableList()
        if (favorites.none { distance(it, location) < 0.001 }) {
            favorites.add(0, location.copy(isFavorite = true))
            saveFavorites(favorites)
        }
    }

    fun removeFavorite(location: LocationItem) {
        saveFavorites(getFavorites().filter { distance(it, location) > 0.001 })
    }

    private fun saveFavorites(list: List<LocationItem>) {
        prefs.edit().putString(KEY_FAVORITES, gson.toJson(list)).apply()
    }

    private fun distance(a: LocationItem, b: LocationItem): Double {
        val dlat = a.latitude - b.latitude
        val dlon = a.longitude - b.longitude
        return Math.sqrt(dlat * dlat + dlon * dlon)
    }

    companion object {
        private const val KEY_FAVORITES = "saved_favorites"
    }
}
