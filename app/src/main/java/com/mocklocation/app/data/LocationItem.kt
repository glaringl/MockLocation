package com.mocklocation.app.data

data class LocationItem(
    val latitude: Double,
    val longitude: Double,
    val name: String = "",
    val address: String = "",
    val isFavorite: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
) {
    val coordinateString: String
        get() = "%.6f, %.6f".format(latitude, longitude)

    companion object {
        val DEFAULT = LocationItem(39.9042, 116.3974, "北京", "中国北京")
    }
}
