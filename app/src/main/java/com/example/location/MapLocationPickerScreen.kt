package com.example.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.VenueLocation
import com.example.notice.NoticeExporter
import com.example.ui.theme.BlushBorder
import com.example.ui.theme.BlushCardBg
import com.example.ui.theme.CharcoalMuted
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MaroonPrimary
import com.example.ui.theme.PaperWhite
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.floor
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapLocationPickerScreen(
    initialLocation: VenueLocation,
    onBack: () -> Unit,
    onSaveLocation: (VenueLocation) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Default center: New Delhi / North India if no coordinates saved yet
    var pinLat by remember { mutableDoubleStateOf(initialLocation.latitude ?: 28.6139) }
    var pinLng by remember { mutableDoubleStateOf(initialLocation.longitude ?: 77.2090) }
    var hasUserPinned by remember { mutableStateOf(initialLocation.hasCoordinates()) }
    var zoom by remember { mutableIntStateOf(if (initialLocation.hasCoordinates()) 16 else 11) }

    var roleLabel by remember { mutableStateOf(initialLocation.roleLabel) }
    var venueName by remember { mutableStateOf(initialLocation.venueName) }
    var completeAddress by remember { mutableStateOf(initialLocation.completeAddress) }
    var manualCoordsInput by remember { mutableStateOf("") }
    var showManualCoords by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<PlaceSearchResult>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var isReverseGeocoding by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    fun fetchAddressForPin(lat: Double, lng: Double) {
        scope.launch {
            isReverseGeocoding = true
            val resolved = LocationSearchHelper.reverseGeocode(context, lat, lng)
            if (!resolved.isNullOrBlank()) {
                completeAddress = resolved
            }
            isReverseGeocoding = false
        }
    }

    @SuppressLint("MissingPermission")
    fun locateCurrentDevicePosition() {
        val fusedClient = LocationServices.getFusedLocationProviderClient(context)
        fusedClient.lastLocation
            .addOnSuccessListener { loc ->
                if (loc != null) {
                    pinLat = loc.latitude
                    pinLng = loc.longitude
                    hasUserPinned = true
                    zoom = 16
                    statusMessage = "Pin moved to your current location."
                    fetchAddressForPin(loc.latitude, loc.longitude)
                } else {
                    statusMessage = "Current location unavailable. Search or tap on the map to drop a pin."
                }
            }
            .addOnFailureListener {
                statusMessage = "Could not read GPS location. Search or tap the map instead."
            }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            locateCurrentDevicePosition()
        } else {
            statusMessage = "Location permission declined. You can still search or tap anywhere on the map."
        }
    }

    fun requestCurrentLocation() {
        val fineGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (fineGranted || coarseGranted) {
            locateCurrentDevicePosition()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        }
    }

    fun performSearch() {
        val q = searchQuery.trim()
        if (q.isEmpty()) return
        scope.launch {
            isSearching = true
            statusMessage = null
            val found = LocationSearchHelper.searchPlaces(context, q)
            searchResults = found
            if (found.isEmpty()) {
                statusMessage = "No places found online. Tap the map or enter the address manually below."
            }
            isSearching = false
        }
    }

    val generatedMapsUrl = if (hasUserPinned) {
        VenueLocation.buildDirectionsUrl(pinLat, pinLng)
    } else {
        VenueLocation(
            roleLabel = roleLabel,
            venueName = venueName,
            completeAddress = completeAddress
        ).resolvedMapsUrl()
    }

    Scaffold(
        containerColor = PaperWhite,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Select Venue Location",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaroonPrimary
                        )
                        if (roleLabel.isNotBlank()) {
                            Text(
                                text = roleLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = CharcoalMuted
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("map_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Navigate back",
                            tint = MaroonPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PaperWhite)
            )
        },
        bottomBar = {
            Surface(
                color = PaperWhite,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val url = generatedMapsUrl.ifBlank {
                                VenueLocation.buildPinViewUrl(pinLat, pinLng)
                            }
                            NoticeExporter.openMapsUrl(context, url)
                        },
                        border = BorderStroke(1.dp, MaroonPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("open_in_google_maps_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaroonPrimary
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Google Maps", color = MaroonPrimary, maxLines = 1)
                    }

                    Button(
                        onClick = {
                            val saved = initialLocation.copy(
                                roleLabel = roleLabel.trim().ifBlank { initialLocation.roleLabel },
                                venueName = venueName.trim(),
                                completeAddress = completeAddress.trim(),
                                latitude = if (hasUserPinned) pinLat else null,
                                longitude = if (hasUserPinned) pinLng else null,
                                mapsUrl = if (hasUserPinned) {
                                    VenueLocation.buildDirectionsUrl(pinLat, pinLng)
                                } else {
                                    ""
                                }
                            )
                            onSaveLocation(saved)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaroonPrimary),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(50.dp)
                            .testTag("save_location_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Save Location", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
        ) {
            // Search Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search ghat, cremation ground, address...") },
                    singleLine = true,
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, tint = MaroonPrimary)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = {
                                searchQuery = ""
                                searchResults = emptyList()
                            }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { performSearch() }),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("map_search_input")
                )

                Button(
                    onClick = { performSearch() },
                    colors = ButtonDefaults.buttonColors(containerColor = MaroonPrimary),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("map_search_button")
                ) {
                    if (isSearching) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = PaperWhite,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Find")
                    }
                }
            }

            // Search Results Dropdown
            if (searchResults.isNotEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = PaperWhite),
                    border = BorderStroke(1.dp, BlushBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column {
                        searchResults.forEachIndexed { idx, result ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        pinLat = result.latitude
                                        pinLng = result.longitude
                                        hasUserPinned = true
                                        zoom = 16
                                        if (venueName.isBlank()) venueName = result.shortName
                                        completeAddress = result.displayName
                                        searchResults = emptyList()
                                        statusMessage = "Pin placed at ${result.shortName}. Drag map or tap to fine-tune."
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = MaroonPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = result.shortName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = InkBlack,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = result.displayName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CharcoalMuted,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (idx < searchResults.lastIndex) {
                                HorizontalDivider(color = BlushBorder)
                            }
                        }
                    }
                }
            }

            // Interactive Native Slippy Map View
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .height(290.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFF3ECEE))
            ) {
                InteractiveSlippyMap(
                    centerLat = pinLat,
                    centerLng = pinLng,
                    zoom = zoom,
                    onCenterChanged = { newLat, newLng ->
                        pinLat = newLat
                        pinLng = newLng
                        hasUserPinned = true
                    },
                    onPinTapped = { newLat, newLng ->
                        pinLat = newLat
                        pinLng = newLng
                        hasUserPinned = true
                        fetchAddressForPin(newLat, newLng)
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("interactive_map_canvas")
                )

                // Instruction badge at top of map
                Surface(
                    color = PaperWhite.copy(alpha = 0.93f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, BlushBorder),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Drag map or tap to drop exact pin",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaroonPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                // Zoom & Current Location controls
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SmallFloatingActionButton(
                        onClick = { zoom = (zoom + 1).coerceAtMost(18) },
                        containerColor = PaperWhite,
                        contentColor = MaroonPrimary,
                        shape = CircleShape,
                        modifier = Modifier.testTag("map_zoom_in")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Zoom in")
                    }
                    SmallFloatingActionButton(
                        onClick = { zoom = (zoom - 1).coerceAtLeast(4) },
                        containerColor = PaperWhite,
                        contentColor = MaroonPrimary,
                        shape = CircleShape,
                        modifier = Modifier.testTag("map_zoom_out")
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Zoom out")
                    }
                    SmallFloatingActionButton(
                        onClick = { requestCurrentLocation() },
                        containerColor = MaroonPrimary,
                        contentColor = PaperWhite,
                        shape = CircleShape,
                        modifier = Modifier.testTag("map_current_location")
                    ) {
                        Icon(Icons.Default.MyLocation, contentDescription = "Use my current location")
                    }
                }

                // Reverse-geocode quick button bottom-left
                Surface(
                    color = PaperWhite.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BlushBorder),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                        .clickable { fetchAddressForPin(pinLat, pinLng) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isReverseGeocoding) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = MaroonPrimary
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            text = "${"%.5f".format(Locale.US, pinLat)}, ${"%.5f".format(Locale.US, pinLng)}  •  Fetch Address",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkBlack
                        )
                    }
                }
            }

            if (!statusMessage.isNullOrBlank()) {
                Text(
                    text = statusMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaroonPrimary,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
                )
            }

            // Venue Details Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = BlushCardBg),
                border = BorderStroke(1.dp, BlushBorder),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Venue Details (Editable Offline)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaroonPrimary
                    )

                    OutlinedTextField(
                        value = roleLabel,
                        onValueChange = { roleLabel = it },
                        label = { Text("Location Type (e.g. Kriya Ghat, Mourning Venue)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = venueName,
                        onValueChange = { venueName = it },
                        label = { Text("Venue Name") },
                        placeholder = { Text("e.g. Nigambodh Ghat / Shastri Nagar Residence") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("map_venue_name_input")
                    )

                    OutlinedTextField(
                        value = completeAddress,
                        onValueChange = { completeAddress = it },
                        label = { Text("Complete Address") },
                        placeholder = { Text("Street, Landmark, Area, City, Pin Code") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("map_venue_address_input")
                    )

                    // Optional manual coordinates or Google Maps link paste
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (hasUserPinned) {
                                "Pinned: ${"%.6f".format(Locale.US, pinLat)}, ${"%.6f".format(Locale.US, pinLng)}"
                            } else {
                                "No GPS pin set yet (address link will be used)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = CharcoalMuted,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { showManualCoords = !showManualCoords }) {
                            Text(
                                text = if (showManualCoords) "Hide Coords" else "Paste Maps Link",
                                color = MaroonPrimary
                            )
                        }
                    }

                    if (showManualCoords) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = manualCoordsInput,
                                onValueChange = { manualCoordsInput = it },
                                label = { Text("Paste Google Maps link or lat, lng") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val parsed = LocationSearchHelper.parseGoogleMapsLinkOrCoords(manualCoordsInput)
                                    if (parsed != null) {
                                        pinLat = parsed.first
                                        pinLng = parsed.second
                                        hasUserPinned = true
                                        zoom = 16
                                        statusMessage = "Coordinates applied from link."
                                        fetchAddressForPin(parsed.first, parsed.second)
                                    } else {
                                        statusMessage = "Enter coordinates like 28.6652, 77.2395 or a Google Maps link with coordinates."
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaroonPrimary)
                            ) {
                                Text("Apply")
                            }
                        }
                    }

                    if (generatedMapsUrl.isNotBlank()) {
                        Surface(
                            color = PaperWhite,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BlushBorder)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "Google Maps Directions Link (Encoded in QR Code):",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaroonPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = generatedMapsUrl,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CharcoalMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun InteractiveSlippyMap(
    centerLat: Double,
    centerLng: Double,
    zoom: Int,
    onCenterChanged: (Double, Double) -> Unit,
    onPinTapped: (Double, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val tileSizePx = 256f
    var canvasSize by remember { mutableStateOf(IntSize(600, 600)) }
    val loadedTiles = remember { mutableStateMapOf<String, Bitmap>() }
    val scope = rememberCoroutineScope()

    val (centerWorldX, centerWorldY) = LocationSearchHelper.latLngToWorldPixel(centerLat, centerLng, zoom, tileSizePx)
    val minTileX = floor((centerWorldX - canvasSize.width / 2.0) / tileSizePx).toInt() - 1
    val maxTileX = floor((centerWorldX + canvasSize.width / 2.0) / tileSizePx).toInt() + 1
    val minTileY = floor((centerWorldY - canvasSize.height / 2.0) / tileSizePx).toInt() - 1
    val maxTileY = floor((centerWorldY + canvasSize.height / 2.0) / tileSizePx).toInt() + 1

    // Fetch visible OSM tiles asynchronously
    LaunchedEffect(zoom, minTileX, maxTileX, minTileY, maxTileY) {
        for (tx in minTileX..maxTileX) {
            for (ty in minTileY..maxTileY) {
                val key = "$zoom/$tx/$ty"
                if (!loadedTiles.containsKey(key)) {
                    val cached = LocationSearchHelper.getCachedTile(zoom, tx, ty)
                    if (cached != null) {
                        loadedTiles[key] = cached
                    } else {
                        scope.launch {
                            val bmp = LocationSearchHelper.loadMapTile(zoom, tx, ty)
                            if (bmp != null) {
                                loadedTiles[key] = bmp
                            }
                        }
                    }
                }
            }
        }
    }

    Canvas(
        modifier = modifier
            .onSizeChanged { canvasSize = it }
            .pointerInput(zoom, centerLat, centerLng) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val (wx, wy) = LocationSearchHelper.latLngToWorldPixel(centerLat, centerLng, zoom, tileSizePx)
                    val (newLat, newLng) = LocationSearchHelper.worldPixelToLatLng(
                        wx - dragAmount.x,
                        wy - dragAmount.y,
                        zoom,
                        tileSizePx
                    )
                    onCenterChanged(newLat, newLng)
                }
            }
            .pointerInput(zoom, centerLat, centerLng) {
                detectTapGestures { tapOffset ->
                    val (wx, wy) = LocationSearchHelper.latLngToWorldPixel(centerLat, centerLng, zoom, tileSizePx)
                    val dx = tapOffset.x - size.width / 2f
                    val dy = tapOffset.y - size.height / 2f
                    val (newLat, newLng) = LocationSearchHelper.worldPixelToLatLng(
                        wx + dx,
                        wy + dy,
                        zoom,
                        tileSizePx
                    )
                    onPinTapped(newLat, newLng)
                }
            }
    ) {
        // Subtle cartographic grid fallback while tiles load or offline
        drawRect(Color(0xFFF4EFF0))
        val gridStep = 64f
        var gx = 0f
        while (gx < size.width) {
            drawLine(Color(0xFFE5D8DC), Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
            gx += gridStep
        }
        var gy = 0f
        while (gy < size.height) {
            drawLine(Color(0xFFE5D8DC), Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
            gy += gridStep
        }

        // Draw OSM tiles
        val halfW = size.width / 2.0
        val halfH = size.height / 2.0
        for (tx in minTileX..maxTileX) {
            for (ty in minTileY..maxTileY) {
                val bmp = loadedTiles["$zoom/$tx/$ty"] ?: continue
                val drawX = (tx * tileSizePx - centerWorldX + halfW).roundToInt()
                val drawY = (ty * tileSizePx - centerWorldY + halfH).roundToInt()
                drawImage(
                    image = bmp.asImageBitmap(),
                    dstOffset = IntOffset(drawX, drawY),
                    dstSize = IntSize(tileSizePx.roundToInt() + 1, tileSizePx.roundToInt() + 1)
                )
            }
        }

        // Center Crosshair & Dignified Maroon Map Pin
        val cx = size.width / 2f
        val cy = size.height / 2f

        // Ground shadow dot
        drawCircle(Color(0x55000000), radius = 7f, center = Offset(cx, cy + 2f))

        // Teardrop pin path pointing cleanly to exact center (cx, cy)
        val pinRadius = 18f
        val pinPath = Path().apply {
            moveTo(cx, cy)
            cubicTo(
                cx - pinRadius * 1.15f, cy - pinRadius * 1.1f,
                cx - pinRadius * 1.2f, cy - pinRadius * 2.5f,
                cx, cy - pinRadius * 2.5f
            )
            cubicTo(
                cx + pinRadius * 1.2f, cy - pinRadius * 2.5f,
                cx + pinRadius * 1.15f, cy - pinRadius * 1.1f,
                cx, cy
            )
            close()
        }
        drawPath(pinPath, color = MaroonPrimary)
        drawCircle(PaperWhite, radius = 6.5f, center = Offset(cx, cy - pinRadius * 1.55f))
    }
}
