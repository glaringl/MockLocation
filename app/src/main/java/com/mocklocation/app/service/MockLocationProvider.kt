package com.mocklocation.app.service

import android.annotation.SuppressLint
import android.content.Context
import android.location.Criteria
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.SystemClock
import android.util.Log

class MockLocationProvider(private val context: Context) {

    private val locationManager: LocationManager =
        context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    private var isProviderAdded = false

    companion object {
        private const val TAG = "MockLocationProvider"
        private const val PROVIDER_NAME = LocationManager.GPS_PROVIDER
    }

    @SuppressLint("MissingPermission")
    fun setupProvider(): Boolean {
        return try {
            if (!isProviderAdded) {
                locationManager.addTestProvider(
                    PROVIDER_NAME,
                    false, false, false, false,
                    true, true, true,
                    Criteria.POWER_LOW,
                    Criteria.ACCURACY_FINE
                )
                isProviderAdded = true
            }
            locationManager.setTestProviderEnabled(PROVIDER_NAME, true)
            Log.i(TAG, "Mock GPS provider set up successfully")
            true
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException: App not set as mock location provider")
            false
        } catch (e: Exception) {
            Log.e(TAG, "Failed to set up mock provider: ${e.message}")
            false
        }
    }

    fun pushLocation(latitude: Double, longitude: Double, altitude: Double = 0.0): Boolean {
        return try {
            val location = Location(PROVIDER_NAME).apply {
                this.latitude = latitude
                this.longitude = longitude
                this.altitude = altitude
                this.time = System.currentTimeMillis()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    this.elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
                }
                this.accuracy = 5.0f
                this.speed = 0.0f
                this.bearing = 0.0f
            }
            locationManager.setTestProviderLocation(PROVIDER_NAME, location)
            Log.d(TAG, "Pushed location: $latitude, $longitude")
            true
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException: Cannot push mock location")
            false
        } catch (e: Exception) {
            Log.e(TAG, "Failed to push location: ${e.message}")
            false
        }
    }

    fun tearDownProvider() {
        try {
            if (isProviderAdded) {
                locationManager.setTestProviderEnabled(PROVIDER_NAME, false)
                locationManager.clearTestProviderEnabled(PROVIDER_NAME)
                locationManager.removeTestProvider(PROVIDER_NAME)
                isProviderAdded = false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to tear down provider: ${e.message}")
        }
    }

    fun checkMockPermissionGranted(): Boolean {
        return try {
            if (!isProviderAdded) {
                locationManager.addTestProvider(
                    PROVIDER_NAME,
                    false, false, false, false,
                    true, true, true,
                    Criteria.POWER_LOW,
                    Criteria.ACCURACY_FINE
                )
                isProviderAdded = true
            }
            true
        } catch (e: SecurityException) {
            false
        } catch (e: Exception) {
            true
        }
    }
}
