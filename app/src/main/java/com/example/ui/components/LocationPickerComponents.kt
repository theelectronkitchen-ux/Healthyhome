package com.example.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.ServiceBooking
import com.example.data.model.StructuredServiceLocation
import com.example.i18n.appStrings
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.tan

private enum class LocationInputMode {
    GPS,
    MAP_PIN,
    MANUAL
}

/**
 * Phase 11 — Patient Booking Service Location Selector supporting all 3 options:
 *  A. Use Current GPS (with reverse-geocoded address)
 *  B. Interactive Map Pin Selection & Preview (draggable OSM slippy map + zoom + search)
 *  C. Enter Address Manually (House No, Street, Area, Landmark, City, PIN Code + optional geocode)
 * Includes explicit "Confirm Service Location" confirmation state.
 */
@Composable
fun ServiceLocationSelector(
    initialLocation: StructuredServiceLocation,
    isConfirmed: Boolean,
    onLocationConfirmed: (StructuredServiceLocation) -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val s = appStrings()
    val scope = rememberCoroutineScope()

    var mode by remember { mutableStateOf(LocationInputMode.GPS) }
    var houseNo by remember(initialLocation.houseNo) { mutableStateOf(initialLocation.houseNo) }
    var street by remember(initialLocation.street) { mutableStateOf(initialLocation.street) }
    var area by remember(initialLocation.area) { mutableStateOf(initialLocation.area) }
    var landmark by remember(initialLocation.landmark) { mutableStateOf(initialLocation.landmark) }
    var city by remember(initialLocation.city) { mutableStateOf(initialLocation.city.ifBlank { "Ranchi" }) }
    var pinCode by remember(initialLocation.pinCode) { mutableStateOf(initialLocation.pinCode) }

    // Default Ranchi coordinates when none set yet
    var pinLat by remember(initialLocation.latitude) { mutableDoubleStateOf(initialLocation.latitude ?: 23.3700) }
    var pinLng by remember(initialLocation.longitude) { mutableDoubleStateOf(initialLocation.longitude ?: 85.3250) }
    var hasExactCoords by remember(initialLocation.latitude, initialLocation.longitude) {
        mutableStateOf(initialLocation.hasCoordinates())
    }
    var zoomLevel by remember { mutableIntStateOf(16) }
    var mapSearchQuery by remember { mutableStateOf("") }
    var isFetchingGps by remember { mutableStateOf(false) }
    var isGeocoding by remember { mutableStateOf(false) }
    var localConfirmed by remember(isConfirmed) { mutableStateOf(isConfirmed) }

    fun buildCurrentStructured(source: String): StructuredServiceLocation = StructuredServiceLocation(
        houseNo = houseNo.trim(),
        street = street.trim(),
        area = area.trim(),
        landmark = landmark.trim(),
        city = city.trim(),
        pinCode = pinCode.trim(),
        latitude = if (hasExactCoords) pinLat else null,
        longitude = if (hasExactCoords) pinLng else null,
        locationSource = source
    )

    fun reverseGeocodeToFields(lat: Double, lng: Double) {
        scope.launch {
            isGeocoding = true
            val addr = reverseGeocode(context, lat, lng)
            isGeocoding = false
            if (addr != null) {
                if (houseNo.isBlank() && !addr.subThoroughfare.isNullOrBlank()) houseNo = addr.subThoroughfare
                if (!addr.thoroughfare.isNullOrBlank()) street = addr.thoroughfare
                if (!addr.subLocality.isNullOrBlank()) area = addr.subLocality
                if (!addr.locality.isNullOrBlank()) city = addr.locality
                if (!addr.postalCode.isNullOrBlank()) pinCode = addr.postalCode.filter { it.isDigit() }.take(6)
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun captureGpsNow() {
        isFetchingGps = true
        val client = LocationServices.getFusedLocationProviderClient(context)
        val tokenSource = CancellationTokenSource()
        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, tokenSource.token)
            .addOnSuccessListener { loc ->
                isFetchingGps = false
                if (loc != null) {
                    pinLat = loc.latitude
                    pinLng = loc.longitude
                    hasExactCoords = true
                    localConfirmed = false
                    reverseGeocodeToFields(loc.latitude, loc.longitude)
                    onMessage(s.t("GPS location captured! Review and tap Confirm Service Location.", "GPS लोकेशन प्राप्त हुई! जाँचें और लोकेशन कन्फर्म करें।"))
                } else {
                    onMessage(s.t("Unable to acquire GPS fix. Turn on Location or select a pin on Map.", "GPS सिग्नल नहीं मिला। लोकेशन चालू करें या मैप पर पिन चुनें।"))
                }
            }
            .addOnFailureListener {
                isFetchingGps = false
                onMessage(s.t("GPS capture failed. Please try again or pick location on Map.", "GPS लोकेशन विफल रही। पुनः प्रयास करें या मैप से चुनें।"))
            }
    }

    val gpsPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val ok = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (ok) captureGpsNow()
        else onMessage(s.t("Location permission is needed to use Current GPS.", "वर्तमान GPS के लिए लोकेशन अनुमति आवश्यक है।"))
    }

    fun triggerGpsCapture() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (granted) captureGpsNow()
        else gpsPermLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (localConfirmed) Color(0xFF16A34A) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (localConfirmed) Icons.Default.CheckCircle else Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = if (localConfirmed) Color(0xFF16A34A) else MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = s.t("Service Location (100m Geofence)", "सेवा लोकेशन (100m जियोफेंस)"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (localConfirmed) s.t("Location confirmed", "लोकेशन कन्फर्म हो गई")
                            else s.t("Select GPS, Map Pin, or Manual Address", "GPS, मैप पिन या मैनुअल पता चुनें"),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (localConfirmed) Color(0xFF16A34A) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 3 Mode Selector Chips: Current GPS | Map Pin | Manual
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = mode == LocationInputMode.GPS,
                    onClick = { mode = LocationInputMode.GPS },
                    label = { Text(s.t("GPS", "GPS")) },
                    leadingIcon = { Icon(Icons.Default.MyLocation, null, Modifier.size(16.dp)) },
                    modifier = Modifier.weight(1f).testTag("loc_mode_gps")
                )
                FilterChip(
                    selected = mode == LocationInputMode.MAP_PIN,
                    onClick = { mode = LocationInputMode.MAP_PIN },
                    label = { Text(s.t("Map Pin", "मैप पिन")) },
                    leadingIcon = { Icon(Icons.Default.Map, null, Modifier.size(16.dp)) },
                    modifier = Modifier.weight(1f).testTag("loc_mode_map")
                )
                FilterChip(
                    selected = mode == LocationInputMode.MANUAL,
                    onClick = { mode = LocationInputMode.MANUAL },
                    label = { Text(s.t("Manual", "मैनुअल")) },
                    leadingIcon = { Icon(Icons.Default.EditLocationAlt, null, Modifier.size(16.dp)) },
                    modifier = Modifier.weight(1f).testTag("loc_mode_manual")
                )
            }

            when (mode) {
                LocationInputMode.GPS -> {
                    Button(
                        onClick = { triggerGpsCapture() },
                        enabled = !isFetchingGps,
                        modifier = Modifier.fillMaxWidth().testTag("capture_booking_gps_btn")
                    ) {
                        if (isFetchingGps) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                            Spacer(Modifier.width(8.dp))
                        } else {
                            Icon(Icons.Default.MyLocation, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(s.t("Use Current GPS Location", "वर्तमान GPS लोकेशन उपयोग करें"))
                    }
                    if (hasExactCoords) {
                        OsmMapPinPreview(
                            latitude = pinLat,
                            longitude = pinLng,
                            zoom = zoomLevel,
                            interactive = false,
                            onDragDelta = { _, _ -> },
                            onZoomIn = { zoomLevel = (zoomLevel + 1).coerceAtMost(18) },
                            onZoomOut = { zoomLevel = (zoomLevel - 1).coerceAtLeast(12) }
                        )
                    }
                }

                LocationInputMode.MAP_PIN -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = mapSearchQuery,
                            onValueChange = { mapSearchQuery = it },
                            placeholder = { Text(s.t("Search area / landmark...", "क्षेत्र / लैंडमार्क खोजें...")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("map_search_input")
                        )
                        Button(
                            onClick = {
                                if (mapSearchQuery.isBlank()) return@Button
                                scope.launch {
                                    isGeocoding = true
                                    val found = forwardGeocode(context, "$mapSearchQuery, $city, India")
                                    isGeocoding = false
                                    if (found != null) {
                                        pinLat = found.first
                                        pinLng = found.second
                                        hasExactCoords = true
                                        localConfirmed = false
                                        reverseGeocodeToFields(pinLat, pinLng)
                                    } else {
                                        onMessage(s.t("Place not found. Drag the map pin directly.", "स्थान नहीं मिला। मैप को ड्रैग करके पिन सेट करें।"))
                                    }
                                }
                            },
                            enabled = !isGeocoding,
                            modifier = Modifier.testTag("map_search_btn")
                        ) {
                            Icon(Icons.Default.Search, contentDescription = "Search place")
                        }
                    }

                    Text(
                        text = s.t(
                            "Drag the map to position the red pin exactly on the patient's home.",
                            "मरीज के घर पर लाल पिन सेट करने के लिए मैप को ड्रैग करें।"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OsmMapPinPreview(
                        latitude = pinLat,
                        longitude = pinLng,
                        zoom = zoomLevel,
                        interactive = true,
                        onDragDelta = { dLat, dLng ->
                            pinLat = (pinLat + dLat).coerceIn(-85.0, 85.0)
                            pinLng = (pinLng + dLng).coerceIn(-180.0, 180.0)
                            hasExactCoords = true
                            localConfirmed = false
                        },
                        onZoomIn = { zoomLevel = (zoomLevel + 1).coerceAtMost(18) },
                        onZoomOut = { zoomLevel = (zoomLevel - 1).coerceAtLeast(12) }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { triggerGpsCapture() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.MyLocation, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.t("My GPS", "मेरा GPS"))
                        }
                        OutlinedButton(
                            onClick = {
                                hasExactCoords = true
                                reverseGeocodeToFields(pinLat, pinLng)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(s.t("Fill Address from Pin", "पिन से पता भरें"))
                        }
                    }
                }

                LocationInputMode.MANUAL -> {
                    Text(
                        text = s.t(
                            "Enter the structured address below. Tap 'Locate on Map' to attach exact GPS coordinates for 100m attendance.",
                            "नीचे पूरा पता दर्ज करें। 100m उपस्थिति के लिए GPS निर्देशांक जोड़ने हेतु 'मैप पर खोजें' दबाएँ।"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Structured Address Fields (shared across all 3 modes so address is always complete & editable)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = houseNo,
                    onValueChange = { houseNo = it; localConfirmed = false },
                    label = { Text(s.t("House / Flat No *", "मकान / फ्लैट नं *")) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("loc_house_no_input")
                )
                OutlinedTextField(
                    value = street,
                    onValueChange = { street = it; localConfirmed = false },
                    label = { Text(s.t("Street / Road", "गली / रोड")) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("loc_street_input")
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = area,
                    onValueChange = { area = it; localConfirmed = false },
                    label = { Text(s.t("Area / Locality *", "क्षेत्र / मोहल्ला *")) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("loc_area_input")
                )
                OutlinedTextField(
                    value = landmark,
                    onValueChange = { landmark = it; localConfirmed = false },
                    label = { Text(s.t("Landmark", "लैंडमार्क")) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("loc_landmark_input")
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it; localConfirmed = false },
                    label = { Text(s.t("City *", "शहर *")) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("loc_city_input")
                )
                OutlinedTextField(
                    value = pinCode,
                    onValueChange = { pinCode = it.filter { c -> c.isDigit() }.take(6); localConfirmed = false },
                    label = { Text(s.t("PIN Code *", "पिन कोड *")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f).testTag("loc_pincode_input")
                )
            }

            if (mode == LocationInputMode.MANUAL) {
                OutlinedButton(
                    onClick = {
                        val query = buildCurrentStructured("MANUAL").formattedAddress()
                        if (query.isBlank()) {
                            onMessage(s.t("Enter address details first.", "पहले पता दर्ज करें।"))
                            return@OutlinedButton
                        }
                        scope.launch {
                            isGeocoding = true
                            val coords = forwardGeocode(context, "$query, India")
                            isGeocoding = false
                            if (coords != null) {
                                pinLat = coords.first
                                pinLng = coords.second
                                hasExactCoords = true
                                onMessage(s.t("Address located on map! Tap Confirm Service Location.", "पता मैप पर मिल गया! लोकेशन कन्फर्म करें।"))
                            } else {
                                onMessage(s.t("Could not geocode exact pin. Switch to Map Pin or GPS for 100m accuracy.", "सटीक GPS पिन नहीं मिला। 100m सटीकता के लिए मैप पिन या GPS उपयोग करें।"))
                            }
                        }
                    },
                    enabled = !isGeocoding,
                    modifier = Modifier.fillMaxWidth().testTag("manual_locate_on_map_btn")
                ) {
                    Icon(Icons.Default.Search, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(s.t("Locate Address on Map", "पता मैप पर खोजें"))
                }
            }

            // Coordinate readout + Open in Google Maps link
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (hasExactCoords) {
                        "GPS: ${String.format(Locale.US, "%.5f", pinLat)}, ${String.format(Locale.US, "%.5f", pinLng)}"
                    } else {
                        s.t("GPS coordinates not pinned yet", "GPS निर्देशांक अभी सेट नहीं हैं")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (hasExactCoords) Color(0xFF0369A1) else MaterialTheme.colorScheme.error
                )
                if (hasExactCoords) {
                    Surface(
                        onClick = {
                            val uri = Uri.parse("https://maps.google.com/?q=$pinLat,$pinLng")
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                        },
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.OpenInNew, null, Modifier.size(12.dp))
                            Text("Maps", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // Explicit Confirm Service Location button
            Button(
                onClick = {
                    val loc = buildCurrentStructured(mode.name)
                    if (loc.formattedAddress().length < 5) {
                        onMessage(s.t("Please enter House No, Area, City, and PIN Code.", "कृपया मकान नंबर, क्षेत्र, शहर और पिन कोड दर्ज करें।"))
                        return@Button
                    }
                    if (!loc.hasCoordinates()) {
                        onMessage(s.t("Please capture GPS or drop a Map Pin so nurse 100m attendance can verify.", "कृपया GPS लें या मैप पिन सेट करें ताकि 100m नर्स उपस्थिति सत्यापित हो सके।"))
                        return@Button
                    }
                    localConfirmed = true
                    onLocationConfirmed(loc)
                },
                modifier = Modifier.fillMaxWidth().testTag("confirm_service_location_btn")
            ) {
                Icon(Icons.Default.CheckCircle, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (localConfirmed) s.t("Service Location Confirmed ✓", "सेवा लोकेशन कन्फर्म ✓")
                    else s.t("Confirm Service Location", "सेवा लोकेशन कन्फर्म करें")
                )
            }
        }
    }
}

/**
 * Interactive OpenStreetMap slippy-map tile preview with drag-to-pan and center pin.
 * Works reliably without requiring a paid Google Maps API key, with graceful offline fallback.
 */
@Composable
fun OsmMapPinPreview(
    latitude: Double,
    longitude: Double,
    zoom: Int,
    interactive: Boolean,
    onDragDelta: (Double, Double) -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val (tileX, tileY) = remember(latitude, longitude, zoom) { latLngToOsmTile(latitude, longitude, zoom) }
    val tileUrl = "https://tile.openstreetmap.org/$zoom/$tileX/$tileY.png"
    val degPerPixel = remember(latitude, zoom) {
        360.0 / (256.0 * 2.0.pow(zoom.toDouble()))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(175.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFE2ECF5))
            .then(
                if (interactive) {
                    Modifier.pointerInput(zoom, latitude) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val dLng = -dragAmount.x * degPerPixel * 0.45
                            val dLat = dragAmount.y * degPerPixel * cos(Math.toRadians(latitude)) * 0.45
                            onDragDelta(dLat, dLng)
                        }
                    }
                } else Modifier
            )
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(tileUrl)
                .addHeader("User-Agent", "HealthyHomeHealthcareAndroid/1.0")
                .crossfade(true)
                .build(),
            contentDescription = "Service location map preview",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle 100m geofence circle indicator around center pin
        Box(
            modifier = Modifier
                .size(64.dp)
                .align(Alignment.Center)
                .clip(CircleShape)
                .background(Color(0xFF0A7CE0).copy(alpha = 0.16f))
        )
        Icon(
            imageVector = Icons.Default.LocationOn,
            contentDescription = "Selected Location Pin",
            tint = Color(0xFFDC2626),
            modifier = Modifier
                .size(38.dp)
                .align(Alignment.Center)
                .padding(bottom = 12.dp)
        )

        // Zoom controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.92f), shadowElevation = 2.dp) {
                IconButton(onClick = onZoomIn, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Add, contentDescription = "Zoom in", tint = Color(0xFF0F172A), modifier = Modifier.size(18.dp))
                }
            }
            Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.92f), shadowElevation = 2.dp) {
                IconButton(onClick = onZoomOut, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Remove, contentDescription = "Zoom out", tint = Color(0xFF0F172A), modifier = Modifier.size(18.dp))
                }
            }
        }

        // Badge
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color(0xFF0F172A).copy(alpha = 0.78f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
        ) {
            Text(
                text = "100m Zone • Z$zoom",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

/**
 * Phase 11 — Change Service Location Dialog launched from Patient Booking Details.
 * - If NO Nurse is assigned: Applies directly, preserves history, notifies Admin.
 * - If Nurse IS assigned: Submits approval request to Admin showing previous vs requested location.
 */
@Composable
fun ChangeServiceLocationDialog(
    booking: ServiceBooking,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmitChange: (StructuredServiceLocation, String) -> Unit,
    onMessage: (String) -> Unit
) {
    val s = appStrings()
    val nurseAssigned = booking.assignedNurseUid.isNotBlank()
    var confirmedLocation by remember { mutableStateOf<StructuredServiceLocation?>(null) }
    var reason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = s.t("Change Service Location", "सेवा लोकेशन बदलें"),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (nurseAssigned) Color(0xFFFFF7ED) else Color(0xFFECFDF5),
                    border = BorderStroke(1.dp, if (nurseAssigned) Color(0xFFFDBA74) else Color(0xFF86EFAC))
                ) {
                    Text(
                        text = if (nurseAssigned) {
                            s.t(
                                "Nurse (${booking.assignedNurseName}) is already assigned. Your location change request will be reviewed by Admin before updating the nurse's 100m geofence.",
                                "नर्स (${booking.assignedNurseName}) पहले से नियुक्त हैं। आपका लोकेशन बदलाव अनुरोध एडमिन की स्वीकृति के बाद नर्स के 100m जियोफेंस में अपडेट होगा।"
                            )
                        } else {
                            s.t(
                                "No nurse assigned yet. Your new service location will apply immediately and Admin will be notified.",
                                "अभी कोई नर्स नियुक्त नहीं है। आपकी नई सेवा लोकेशन तुरंत लागू होगी और एडमिन को सूचित किया जाएगा।"
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (nurseAssigned) Color(0xFF9A3412) else Color(0xFF166534),
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Text(
                    text = s.t("Current Address: ${booking.serviceAddress}", "वर्तमान पता: ${booking.serviceAddress}"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                ServiceLocationSelector(
                    initialLocation = StructuredServiceLocation(
                        houseNo = booking.houseNo,
                        street = booking.street,
                        area = booking.area,
                        landmark = booking.landmark,
                        city = booking.city.ifBlank { "Ranchi" },
                        pinCode = booking.pinCode,
                        latitude = booking.latitude,
                        longitude = booking.longitude,
                        locationSource = booking.locationSource.ifBlank { "MANUAL" }
                    ),
                    isConfirmed = confirmedLocation != null,
                    onLocationConfirmed = { confirmedLocation = it },
                    onMessage = onMessage
                )

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text(s.t("Reason for Location Change *", "लोकेशन बदलने का कारण *")) },
                    placeholder = { Text(s.t("e.g., Shifted patient to daughter's home", "उदा., मरीज को दूसरे घर शिफ्ट किया गया")) },
                    modifier = Modifier.fillMaxWidth().testTag("location_change_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val loc = confirmedLocation
                    if (loc == null) {
                        onMessage(s.t("Please tap 'Confirm Service Location' first.", "कृपया पहले 'सेवा लोकेशन कन्फर्म करें' दबाएँ।"))
                        return@Button
                    }
                    if (reason.trim().length < 3) {
                        onMessage(s.t("Please enter a brief reason for changing location.", "कृपया लोकेशन बदलने का संक्षिप्त कारण लिखें।"))
                        return@Button
                    }
                    onSubmitChange(loc, reason.trim())
                },
                enabled = !isBusy,
                modifier = Modifier.testTag("submit_location_change_btn")
            ) {
                Text(
                    if (nurseAssigned) s.t("Request Admin Approval", "एडमिन स्वीकृति भेजें")
                    else s.t("Update Location Now", "लोकेशन तुरंत अपडेट करें")
                )
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, enabled = !isBusy) {
                Text(s.cancel)
            }
        }
    )
}

private fun latLngToOsmTile(lat: Double, lng: Double, zoom: Int): Pair<Int, Int> {
    val n = 2.0.pow(zoom.toDouble())
    val x = floor((lng + 180.0) / 360.0 * n).toInt().coerceIn(0, n.toInt() - 1)
    val latRad = Math.toRadians(lat.coerceIn(-85.0, 85.0))
    val y = floor((1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n).toInt()
        .coerceIn(0, n.toInt() - 1)
    return x to y
}

@Suppress("DEPRECATION")
private suspend fun reverseGeocode(context: Context, lat: Double, lng: Double) =
    withContext(Dispatchers.IO) {
        runCatching {
            val geocoder = Geocoder(context, Locale.getDefault())
            geocoder.getFromLocation(lat, lng, 1)?.firstOrNull()
        }.getOrNull()
    }

@Suppress("DEPRECATION")
private suspend fun forwardGeocode(context: Context, query: String): Pair<Double, Double>? =
    withContext(Dispatchers.IO) {
        runCatching {
            val geocoder = Geocoder(context, Locale.getDefault())
            val first = geocoder.getFromLocationName(query, 1)?.firstOrNull()
            if (first != null) first.latitude to first.longitude else null
        }.getOrNull()
    }
