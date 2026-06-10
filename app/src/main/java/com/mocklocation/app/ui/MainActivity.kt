package com.mocklocation.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.mocklocation.app.data.LocationItem
import com.mocklocation.app.databinding.ActivityMainBinding
import com.mocklocation.app.service.MockLocationProvider
import com.mocklocation.app.service.MockLocationService
import com.mocklocation.app.util.FavoriteManager
import com.mocklocation.app.util.LocationSearch
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var mockProvider: MockLocationProvider
    private lateinit var favoriteManager: FavoriteManager
    private lateinit var searchAdapter: SearchAdapter

    private var currentLocation: LocationItem = LocationItem.DEFAULT
    private var isMocking = false
    private var searchJob: Job? = null
    private var locationMarker: Marker? = null

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
            setupMap()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        mockProvider = MockLocationProvider(this)
        favoriteManager = FavoriteManager(this)
        searchAdapter = SearchAdapter { location -> onSearchResultClicked(location) }

        setupOSMDroid()
        setupSearchResults()
        setupListeners()
        checkPermissions()
        updateUI()
    }

    // ==================== Setup ====================

    private fun setupOSMDroid() {
        Configuration.getInstance().apply {
            userAgentValue = packageName
            osmdroidTileCache = cacheDir.resolve("osmdroid")
        }
    }

    private fun setupMap() {
        binding.mapView.apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            setBuiltInZoomControls(false)
            controller.setZoom(15.0)
            controller.setCenter(GeoPoint(currentLocation.latitude, currentLocation.longitude))

            val mapEventsOverlay = MapEventsOverlay(object : MapEventsReceiver {
                override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                    onMapTapped(p.latitude, p.longitude)
                    return true
                }
                override fun longPressHelper(p: GeoPoint): Boolean {
                    showAddFavoriteDialog(p.latitude, p.longitude)
                    return true
                }
            })
            overlays.add(0, mapEventsOverlay)
        }
        updateMapMarker()
    }

    private fun setupSearchResults() {
        binding.searchResultsList.adapter = searchAdapter
    }

    private fun setupListeners() {
        binding.btnSearch.setOnClickListener { performSearch() }
        binding.searchInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) { performSearch(); true }
            else false
        }
        binding.searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                searchJob?.cancel()
                val query = s?.toString()?.trim() ?: ""
                if (query.length >= 2) {
                    searchJob = lifecycleScope.launch {
                        delay(400)
                        performSearch(query)
                    }
                } else if (query.isEmpty()) {
                    binding.searchResultsList.isVisible = false
                }
            }
        })
        binding.btnStartMock.setOnClickListener { startMockLocation() }
        binding.btnStopMock.setOnClickListener { stopMockLocation() }
        binding.btnMyLocation.setOnClickListener { showSetupGuide() }
        binding.btnOpenDevSettings.setOnClickListener { openDeveloperOptions() }
        binding.btnGotIt.setOnClickListener { hideSetupGuide() }
    }

    // ==================== Permissions ====================

    private fun checkPermissions() {
        val needed = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        if (needed.isNotEmpty()) {
            permissionLauncher.launch(needed.toTypedArray())
        } else {
            setupMap()
        }
    }

    // ==================== Map ====================

    private fun onMapTapped(lat: Double, lon: Double) {
        currentLocation = LocationItem(lat, lon)
        updateMapMarker()
        updateCoordinateDisplay()
        lifecycleScope.launch {
            val address = LocationSearch.reverseGeocode(lat, lon)
            currentLocation = currentLocation.copy(address = address)
        }
    }

    private fun updateMapMarker() {
        locationMarker?.let { binding.mapView.overlays.remove(it) }
        val marker = Marker(binding.mapView).apply {
            position = GeoPoint(currentLocation.latitude, currentLocation.longitude)
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            title = currentLocation.name.ifEmpty { "模拟位置" }
            snippet = currentLocation.coordinateString
            setOnMarkerClickListener { _, _ -> true }
        }
        binding.mapView.overlays.add(marker)
        binding.mapView.invalidate()
        locationMarker = marker
        binding.mapView.controller.animateTo(GeoPoint(currentLocation.latitude, currentLocation.longitude))
    }

    // ==================== Search ====================

    private fun performSearch(query: String? = null) {
        val q = query ?: binding.searchInput.text.toString().trim()
        if (q.isEmpty()) { binding.searchResultsList.isVisible = false; return }
        searchJob?.cancel()
        searchJob = lifecycleScope.launch {
            try {
                binding.searchResultsList.isVisible = true
                val results = LocationSearch.search(q)
                if (results.isEmpty()) {
                    Toast.makeText(this@MainActivity, "未找到结果", Toast.LENGTH_SHORT).show()
                    binding.searchResultsList.isVisible = false
                } else {
                    searchAdapter.submitList(results)
                }
            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, "搜索失败: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun onSearchResultClicked(location: LocationItem) {
        currentLocation = location
        updateMapMarker()
        updateCoordinateDisplay()
        binding.searchResultsList.isVisible = false
        binding.searchInput.clearFocus()
    }

    // ==================== Mock Location ====================

    private fun startMockLocation() {
        if (!mockProvider.checkMockPermissionGranted()) {
            showSetupGuide()
            return
        }
        MockLocationService.start(this, currentLocation.latitude, currentLocation.longitude)
        isMocking = true
        updateUI()
        Toast.makeText(this, "定位模拟已开始", Toast.LENGTH_SHORT).show()
    }

    private fun stopMockLocation() {
        MockLocationService.stop(this)
        isMocking = false
        updateUI()
        Toast.makeText(this, "定位模拟已停止", Toast.LENGTH_SHORT).show()
    }

    // ==================== UI ====================

    private fun updateUI() {
        updateCoordinateDisplay()
        updateStatusDisplay()
        updateButtons()
        if (!mockProvider.checkMockPermissionGranted() && !isMocking) {
            showSetupGuide()
        } else {
            hideSetupGuide()
        }
        if (MockLocationService.isServiceRunning()) {
            isMocking = true
            updateStatusDisplay()
            updateButtons()
        }
    }

    private fun updateCoordinateDisplay() {
        binding.latitudeText.text = "%.6f".format(currentLocation.latitude)
        binding.longitudeText.text = "%.6f".format(currentLocation.longitude)
    }

    private fun updateStatusDisplay() {
        if (isMocking) {
            binding.statusText.text = getString(com.mocklocation.app.R.string.status_running)
            binding.statusText.setTextColor(getColor(com.mocklocation.app.R.color.status_running))
        } else {
            binding.statusText.text = getString(com.mocklocation.app.R.string.status_stopped)
            binding.statusText.setTextColor(getColor(com.mocklocation.app.R.color.status_stopped))
        }
    }

    private fun updateButtons() {
        binding.btnStartMock.isEnabled = !isMocking
        binding.btnStopMock.isEnabled = isMocking
        binding.btnStartMock.alpha = if (isMocking) 0.5f else 1.0f
        binding.btnStopMock.alpha = if (isMocking) 1.0f else 0.5f
    }

    private fun showSetupGuide() {
        binding.setupGuideOverlay.isVisible = true
        val steps = """
            ${getString(com.mocklocation.app.R.string.setup_step1)}

            ${getString(com.mocklocation.app.R.string.setup_step2)}

            ${getString(com.mocklocation.app.R.string.setup_step3)}

            ${getString(com.mocklocation.app.R.string.setup_step4)}

            ${getString(com.mocklocation.app.R.string.setup_step5)}

            ${getString(com.mocklocation.app.R.string.setup_step6)}
        """.trimIndent()
        binding.setupSteps.text = steps
    }

    private fun hideSetupGuide() {
        binding.setupGuideOverlay.isVisible = false
    }

    private fun openDeveloperOptions() {
        try {
            startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
        } catch (e: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_SETTINGS))
                Toast.makeText(this, "请在设置中进入开发者选项", Toast.LENGTH_LONG).show()
            } catch (e2: Exception) {
                Toast.makeText(this, "无法打开设置", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // ==================== Favorites ====================

    private fun showAddFavoriteDialog(lat: Double, lon: Double) {
        lifecycleScope.launch {
            val address = LocationSearch.reverseGeocode(lat, lon)
            AlertDialog.Builder(this@MainActivity)
                .setTitle(getString(com.mocklocation.app.R.string.save_favorite))
                .setMessage("$address\n%.6f, %.6f".format(lat, lon))
                .setPositiveButton("保存") { _, _ ->
                    favoriteManager.addFavorite(LocationItem(lat, lon, address = address))
                    Toast.makeText(this@MainActivity, "已收藏", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("取消", null)
                .show()
        }
    }

    // ==================== Lifecycle ====================

    override fun onResume() {
        super.onResume()
        binding.mapView.onResume()
        updateUI()
    }

    override fun onPause() {
        super.onPause()
        binding.mapView.onPause()
    }

    override fun onDestroy() {
        super.onDestroy()
        binding.mapView.onDetach()
    }
}
