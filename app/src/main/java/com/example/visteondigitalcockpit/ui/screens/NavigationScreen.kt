
package com.example.visteondigitalcockpit.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.gms.location.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.maplibre.android.MapLibre
import org.maplibre.android.annotations.Marker
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.annotations.Polyline
import org.maplibre.android.annotations.PolylineOptions
import com.example.visteondigitalcockpit.data.RouteService
import com.example.visteondigitalcockpit.data.RouteStep
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.AlertDialog

private val Navy = Color(0xFF081321)
private val Cyan = Color(0xFF00D9FF)
private val White = Color(0xFFF4F8FC)

@Composable
fun NavigationScreen() {

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var searchText by remember { mutableStateOf("") }
    var searchMessage by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }

    var locationPermissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->
            locationPermissionGranted =
                permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                        permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        }

    LaunchedEffect(Unit) {
        if (!locationPermissionGranted) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val mapView = remember(context) {
        MapLibre.getInstance(context)
        MapView(context).apply {
            onCreate(null)
        }
    }

    var mapLibreMap by remember {
        mutableStateOf<MapLibreMap?>(null)
    }

    var currentMarker by remember { mutableStateOf<Marker?>(null) }
    var destinationMarker by remember { mutableStateOf<Marker?>(null) }
    // Coordinates needed for route calculation
    var currentPosition by remember { mutableStateOf<LatLng?>(null) }
    var destinationPosition by remember { mutableStateOf<LatLng?>(null) }

    var routeLine by remember { mutableStateOf<Polyline?>(null) }
    var travelledRouteLine by remember {
        mutableStateOf<Polyline?>(null)
    }
    // Complete route coordinates
    var routeCoordinates by remember {
        mutableStateOf<List<LatLng>>(emptyList())
    }

// Cumulative distance along the route
    var cumulativeRouteDistances by remember {
        mutableStateOf<List<Float>>(emptyList())
    }
    var routeMessage by remember { mutableStateOf("") }
    var isCalculatingRoute by remember { mutableStateOf(false) }
    var isRouteCalculated by remember { mutableStateOf(false) }
    var isNavigating by remember { mutableStateOf(false) }
    var hasArrived by remember { mutableStateOf(false) }
    var isRerouting by remember { mutableStateOf(false) }
    var offRouteCount by remember { mutableIntStateOf(0) }

    var currentInstruction by remember {
        mutableStateOf("Waiting for navigation")
    }
    var distanceToNextTurn by remember {
        mutableFloatStateOf(0f)
    }

    var nextRoadName by remember {
        mutableStateOf("Waiting for route")
    }

    var routeSteps by remember {
        mutableStateOf<List<RouteStep>>(emptyList())
    }

    var currentStepIndex by remember {
        mutableIntStateOf(0)
    }

    var nextStepIndex by remember {
        mutableIntStateOf(0)
    }
    var isGpsSimulation by remember { mutableStateOf(false) }
    var simulationRouteIndex by remember { mutableIntStateOf(0) }

    var lastMatchedRouteIndex by remember { mutableIntStateOf(0) }
    var lastMatchedRouteDistance by remember { mutableFloatStateOf(0f) }
    // Keep the latest Compose state available to the long-running GPS callback.
    val isNavigatingState = rememberUpdatedState(isNavigating)
    val isGpsSimulationState = rememberUpdatedState(isGpsSimulation)
    val latestRouteSteps = rememberUpdatedState(routeSteps)
    val latestNextStepIndex = rememberUpdatedState(nextStepIndex)
    val latestRouteCoordinates = rememberUpdatedState(routeCoordinates)

    val latestCumulativeDistances =
        rememberUpdatedState(cumulativeRouteDistances)

    // Automatically calculate a new route
    fun recalculateRoute() {
        val start = currentPosition
        val end = destinationPosition
        val map = mapLibreMap

        if (start == null || end == null || map == null) {
            return
        }

        if (isRerouting) return

        isRerouting = true

        scope.launch {
            try {
                routeMessage = "Recalculating route..."

                val result = RouteService.getRoute(
                    start.latitude,
                    start.longitude,
                    end.latitude,
                    end.longitude
                )

                if (result != null) {

                    // Remove the previous route
                    routeLine?.let {
                        map.removePolyline(it)
                    }

                    // Convert new route coordinates
                    val points = result.coordinates.map {
                        LatLng(it.first, it.second)
                    }

                    // Store the new route
                    routeCoordinates = points
                    lastMatchedRouteIndex = 0
                    lastMatchedRouteDistance = 0f
                    simulationRouteIndex = 0
                    offRouteCount = 0

                    // Calculate cumulative route distances
                    val cumulativeDistances = mutableListOf<Float>()
                    cumulativeDistances.add(0f)

                    for (i in 1 until points.size) {
                        val distance = FloatArray(1)

                        Location.distanceBetween(
                            points[i - 1].latitude,
                            points[i - 1].longitude,
                            points[i].latitude,
                            points[i].longitude,
                            distance
                        )

                        cumulativeDistances.add(
                            cumulativeDistances[i - 1] + distance[0]
                        )
                    }

                    cumulativeRouteDistances = cumulativeDistances

                    // Draw the replacement route
                    routeLine = map.addPolyline(
                        PolylineOptions()
                            .addAll(points)
                            .color(android.graphics.Color.CYAN)
                            .width(5f)
                    )

                    // Update route information
                    routeMessage =
                        "Distance: %.2f km | Time: %.0f min".format(
                            result.distance / 1000,
                            result.duration / 60
                        )

                    // Update navigation instructions
                    routeSteps = result.steps
                    currentStepIndex = 0

                    nextStepIndex = if (result.steps.size > 1) {
                        1
                    } else {
                        result.steps.size
                    }

                    currentInstruction =
                        result.steps.firstOrNull()?.instruction
                            ?: "No navigation instructions available"

                    android.util.Log.d(
                        "NAVIGATION",
                        "New route displayed successfully"
                    )

                } else {
                    routeMessage = "Unable to recalculate route"
                }
            } catch (e: Exception) {
                routeMessage = "Rerouting failed"
            } finally {
                isRerouting = false
            }
        }
    }
    // Update travelled and remaining route colours
    fun updateRouteProgress(currentIndex: Int) {

        val map = mapLibreMap ?: return
        val points = routeCoordinates

        if (points.size < 2) return

        val progressIndex = currentIndex.coerceIn(0, points.lastIndex)

        // Remove previous route lines
        routeLine?.let {
            map.removePolyline(it)
        }

        travelledRouteLine?.let {
            map.removePolyline(it)
        }

        // Draw travelled route in grey
        if (progressIndex > 0) {
            travelledRouteLine = map.addPolyline(
                PolylineOptions()
                    .addAll(points.subList(0, progressIndex + 1))
                    .color(android.graphics.Color.GRAY)
                    .width(6f)
            )
        }

        // Draw remaining route in cyan
        if (progressIndex < points.lastIndex) {
            routeLine = map.addPolyline(
                PolylineOptions()
                    .addAll(points.subList(progressIndex, points.size))
                    .color(android.graphics.Color.CYAN)
                    .width(6f)
            )
        }
    }
    fun processNavigationLocation(location: Location) {
        // Updated state references prevent this GPS callback from
        // using old route/navigation values.
        val stepsNow = latestRouteSteps.value
        val stepIndexNow = latestNextStepIndex.value
        android.util.Log.d(
            "NAVIGATION",
            "Navigating: ${isNavigatingState.value} | " +
                    "Total steps: ${stepsNow.size} | " +
                    "Next step index: $stepIndexNow"
        )

        if (isNavigatingState.value && stepIndexNow in stepsNow.indices) {

            val nextStep = stepsNow[stepIndexNow]

            // Get the latest route data
            val routePoints = latestRouteCoordinates.value
            val cumulativeDistances = latestCumulativeDistances.value

            if (routePoints.isNotEmpty() &&
                routePoints.size == cumulativeDistances.size
            ) {

                // Find the nearest route point to a given GPS coordinate
                fun findNearestRouteIndex(
                    latitude: Double,
                    longitude: Double,
                    searchNearLastPosition: Boolean = false
                ): Int {

                    var nearestIndex = 0
                    var minimumDistance = Float.MAX_VALUE

                    val searchStart = if (searchNearLastPosition) {
                        maxOf(0, lastMatchedRouteIndex - 3)
                    } else {
                        0
                    }

                    val searchEnd = if (searchNearLastPosition) {
                        minOf(routePoints.lastIndex, lastMatchedRouteIndex + 100)
                    } else {
                        routePoints.lastIndex
                    }

                    for (index in searchStart..searchEnd) {
                        val point = routePoints[index]
                        val distance = FloatArray(1)

                        Location.distanceBetween(
                            latitude,
                            longitude,
                            point.latitude,
                            point.longitude,
                            distance
                        )

                        if (distance[0] < minimumDistance) {
                            minimumDistance = distance[0]
                            nearestIndex = index
                        }
                    }

                    return nearestIndex
                }

                // Find our current position on the route
                val currentRouteIndex = findNearestRouteIndex(
                    location.latitude,
                    location.longitude,
                    searchNearLastPosition = true
                )
                // Check whether the vehicle is away from the planned route
                val nearestRoutePoint = routePoints[currentRouteIndex]

                val distanceFromRoute = FloatArray(1)

                Location.distanceBetween(
                    location.latitude,
                    location.longitude,
                    nearestRoutePoint.latitude,
                    nearestRoutePoint.longitude,
                    distanceFromRoute
                )

                // Require 3 consecutive updates beyond 50 metres
                if (distanceFromRoute[0] > 50f) {
                    offRouteCount++
                } else {
                    offRouteCount = 0
                }
                if (offRouteCount >= 3 && !isRerouting) {
                    android.util.Log.d(
                        "NAVIGATION",
                        "Vehicle left route. Starting rerouting..."
                    )

                    offRouteCount = 0
                    recalculateRoute()
                }

                android.util.Log.d(
                    "NAVIGATION",
                    "Distance from route: ${distanceFromRoute[0]} m | " +
                            "Off-route count: $offRouteCount"
                )
                lastMatchedRouteIndex = maxOf(
                    lastMatchedRouteIndex,
                    currentRouteIndex // Update travelled and remaining route colours

                )
                // Update travelled and remaining route colours
                updateRouteProgress(lastMatchedRouteIndex)

                // Find the next maneuver on the route
                val maneuverRouteIndex = findNearestRouteIndex(
                    nextStep.latitude,
                    nextStep.longitude
                )

                // Calculate remaining distance along the road
                val remainingDistance =
                    cumulativeDistances[maneuverRouteIndex] -
                            cumulativeDistances[currentRouteIndex]

                distanceToNextTurn = remainingDistance.coerceAtLeast(0f)

                // Check distance to destination
                val destinationPoint = routePoints.last()

                val distanceToDestination = FloatArray(1)

                Location.distanceBetween(
                    location.latitude,
                    location.longitude,
                    destinationPoint.latitude,
                    destinationPoint.longitude,
                    distanceToDestination
                )

// Detect arrival within 30 metres
                if (distanceToDestination[0] <= 30f && !hasArrived) {
                    hasArrived = true
                    isNavigating = false

                    currentInstruction = "You have arrived at your destination!"

                    android.util.Log.d(
                        "NAVIGATION",
                        "Destination reached!"
                    )
                }

                // Update the upcoming road name
                nextRoadName = nextStep.roadName.ifBlank {
                    "Unnamed road"
                }

                android.util.Log.d(
                    "NAVIGATION",
                    "Road distance: ${distanceToNextTurn} m | " +
                            "Road: $nextRoadName"
                )

                // Automatically advance near the maneuver
                if (distanceToNextTurn <= 35f && nextStepIndex == stepIndexNow) {

                    currentStepIndex = stepIndexNow

                    currentInstruction = nextStep.instruction

                    nextStepIndex = stepIndexNow + 1

                    android.util.Log.d(
                        "NAVIGATION",
                        "Next instruction: $currentInstruction"
                    )
                }
            }
        }
    }

    // Map lifecycle
    DisposableEffect(mapView, lifecycleOwner) {

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        if (lifecycleOwner.lifecycle.currentState.isAtLeast(
                Lifecycle.State.STARTED
            )
        ) mapView.onStart()

        if (lifecycleOwner.lifecycle.currentState.isAtLeast(
                Lifecycle.State.RESUMED
            )
        ) mapView.onResume()

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {

        // Map
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize()
        )

        // Load map style
        LaunchedEffect(mapView) {
            mapView.getMapAsync { map ->

                map.uiSettings.apply {
                    isScrollGesturesEnabled = true
                    isZoomGesturesEnabled = true
                    isRotateGesturesEnabled = true
                    isTiltGesturesEnabled = true
                    isDoubleTapGesturesEnabled = true
                }

                map.setStyle(
                    "https://tiles.openfreemap.org/styles/liberty"
                ) {
                    map.cameraPosition = CameraPosition.Builder()
                        .target(LatLng(9.9312, 76.2673))
                        .zoom(12.0)
                        .build()

                    mapLibreMap = map
                }
            }
        }

        // Live GPS location
        DisposableEffect(locationPermissionGranted, mapLibreMap) {

            val map = mapLibreMap

            if (!locationPermissionGranted || map == null) {
                onDispose { }
            } else {

                val fusedLocationClient =
                    LocationServices.getFusedLocationProviderClient(context)

                var firstLocationReceived = false

                val locationRequest =
                    LocationRequest.Builder(
                        Priority.PRIORITY_HIGH_ACCURACY,
                        5000L
                    )
                        .setMinUpdateIntervalMillis(3000L)
                        .build()

                val locationCallback = object : LocationCallback() {
                    override fun onLocationResult(result: LocationResult) {
                        val location: Location = result.lastLocation ?: return

                        if (!isGpsSimulationState.value) {
                            processNavigationLocation(location)
                        }

                        val position = LatLng(
                            location.latitude,
                            location.longitude
                        )
                        currentPosition = position
                        // Check distance to the next navigation maneuver.
                        // Update current location marker
                        currentMarker?.let {
                            map.removeMarker(it)
                        }

                        currentMarker = map.addMarker(
                            MarkerOptions()
                                .position(position)
                                .title("You are here")

                        )

                        // Move camera only for the first GPS fix
                        // Follow the car during navigation
                        if (isNavigatingState.value) {

                            map.animateCamera(
                                CameraUpdateFactory.newLatLngZoom(
                                    position,
                                    17.0
                                )
                            )

                        } else if (!firstLocationReceived) {

                            firstLocationReceived = true

                            map.animateCamera(
                                CameraUpdateFactory.newLatLngZoom(
                                    position,
                                    16.0
                                )
                            )
                        }
                    }
                }

                try {
                    fusedLocationClient.requestLocationUpdates(
                        locationRequest,
                        locationCallback,
                        context.mainLooper
                    )
                } catch (e: SecurityException) {
                    // Permission was revoked
                }

                onDispose {
                    fusedLocationClient.removeLocationUpdates(
                        locationCallback
                    )
                }
            }
        }

        // Destination search panel
        if (!isRouteCalculated) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(12.dp),
                color = Navy,
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    Text(
                        text = "DESTINATION SEARCH",
                        color = Cyan,
                        fontSize = 13.sp
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {

                        OutlinedTextField(
                            value = searchText,
                            onValueChange = {
                                searchText = it
                                searchMessage = ""
                            },
                            modifier = Modifier.weight(1f),
                            placeholder = {
                                Text("Enter destination")
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = White,
                                unfocusedTextColor = White,
                                focusedBorderColor = Cyan,
                                unfocusedBorderColor = Color.Gray,
                                focusedPlaceholderColor = Color.LightGray,
                                unfocusedPlaceholderColor = Color.LightGray,
                                cursorColor = Cyan
                            )
                        )

                        Button(
                            onClick = {
                                val query = searchText.trim()
                                val map = mapLibreMap

                                if (query.isBlank()) {
                                    searchMessage = "Enter a destination"
                                } else if (map == null) {
                                    searchMessage = "Map is still loading"
                                } else {
                                    scope.launch {
                                        isSearching = true
                                        searchMessage = ""

                                        try {
                                            val geocoder = Geocoder(context)

                                            val results = withContext(Dispatchers.IO) {
                                                @Suppress("DEPRECATION")
                                                geocoder.getFromLocationName(
                                                    query,
                                                    1
                                                )
                                            }

                                            val place = results?.firstOrNull()

                                            if (place != null) {

                                                val destination = LatLng(
                                                    place.latitude,
                                                    place.longitude
                                                )
                                                destinationPosition = destination

                                                destinationMarker?.let {
                                                    map.removeMarker(it)
                                                }

                                                destinationMarker = map.addMarker(
                                                    MarkerOptions()
                                                        .position(destination)
                                                        .title(query)
                                                )

                                                map.animateCamera(
                                                    CameraUpdateFactory.newLatLngZoom(
                                                        destination,
                                                        15.0
                                                    )
                                                )

                                                searchMessage =
                                                    "Destination found: ${place.latitude}, ${place.longitude}"

                                            } else {
                                                searchMessage =
                                                    "No matching location found"
                                            }

                                        } catch (e: Exception) {
                                            searchMessage =
                                                "Search failed. Check internet connection."
                                        } finally {
                                            isSearching = false
                                        }
                                    }
                                }
                            },
                            enabled = !isSearching,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Cyan,
                                contentColor = Navy
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(if (isSearching) "..." else "Search")
                        }
                    }

                    if (searchMessage.isNotEmpty()) {
                        Text(
                            text = searchMessage,
                            color = White,
                            fontSize = 11.sp
                        )
                    }
                    Button(
                        onClick = {
                            val start = currentPosition
                            val end = destinationPosition
                            val map = mapLibreMap

                            if (start == null || end == null || map == null) {
                                routeMessage = "Wait for GPS and select a destination"
                            } else {
                                scope.launch {
                                    isCalculatingRoute = true
                                    routeMessage = ""

                                    val result = RouteService.getRoute(
                                        start.latitude,
                                        start.longitude,
                                        end.latitude,
                                        end.longitude
                                    )

                                    if (result != null) {
                                        // Remove the previous route
                                        routeLine?.let {
                                            map.removePolyline(it)
                                        }

                                        // Convert coordinates into MapLibre points
                                        val points = result.coordinates.map {
                                            LatLng(it.first, it.second)
                                        }
                                        // Store the complete route coordinates
                                        routeCoordinates = points
                                        lastMatchedRouteIndex = 0
                                        lastMatchedRouteDistance = 0f
                                        simulationRouteIndex = 0
                                        offRouteCount = 0
                                        isRerouting = false


// Calculate cumulative distance along the road
                                        val cumulativeDistances = mutableListOf<Float>()

                                        cumulativeDistances.add(0f)

                                        for (i in 1 until points.size) {

                                            val distance = FloatArray(1)

                                            Location.distanceBetween(
                                                points[i - 1].latitude,
                                                points[i - 1].longitude,
                                                points[i].latitude,
                                                points[i].longitude,
                                                distance
                                            )

                                            val totalDistance =
                                                cumulativeDistances[i - 1] + distance[0]

                                            cumulativeDistances.add(totalDistance)
                                        }

// Save cumulative distances
                                        cumulativeRouteDistances = cumulativeDistances

                                        // Draw the new route
                                        routeLine = map.addPolyline(
                                            PolylineOptions()
                                                .addAll(points)
                                                .color(android.graphics.Color.CYAN)
                                                .width(5f)
                                        )

                                        routeMessage =
                                            "Distance: %.2f km | Time: %.0f min".format(
                                                result.distance / 1000,
                                                result.duration / 60
                                            )
                                        isRouteCalculated = true

                                        routeSteps = result.steps
                                        currentStepIndex = 0

                                        nextStepIndex = if (result.steps.size > 1) {
                                            1
                                        } else {
                                            result.steps.size
                                        }

                                        currentInstruction = result.steps.firstOrNull()?.instruction
                                            ?: "No navigation instructions available"
                                    } else {
                                        routeMessage = "Unable to calculate route"
                                    }

                                    isCalculatingRoute = false
                                }
                            }
                        },
                        enabled = !isCalculatingRoute && !isSearching,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Cyan,
                            contentColor = Navy
                        )
                    ) {
                        Text(
                            if (isCalculatingRoute) "Calculating route..."
                            else "Calculate Route"
                        )
                    }

                    if (routeMessage.isNotEmpty()) {
                        Text(
                            text = routeMessage,
                            color = White,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

// Route summary and navigation controls
        if (isRouteCalculated && !isNavigating) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(12.dp),
                color = Navy,
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isNavigating) "NAVIGATION ACTIVE" else "ROUTE READY",
                        color = Cyan,
                        fontSize = 14.sp
                    )

                    Text(
                        text = routeMessage,
                        color = White,
                        fontSize = 14.sp
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                routeSteps = emptyList()
                                currentStepIndex = 0
                                nextStepIndex = 0
                                currentInstruction = "Waiting for navigation"
                                isNavigating = false
                                isRouteCalculated = false
                                routeMessage = ""
                                searchMessage = ""

                                routeLine?.let {
                                    mapLibreMap?.removePolyline(it)
                                }
                                routeLine = null
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.DarkGray,
                                contentColor = White
                            )
                        ) {
                            Text("New Destination")
                        }

                        Button(
                            onClick = {
                                isNavigating = true
                            },
                            modifier = Modifier.weight(1f),
                            enabled = !isNavigating,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Cyan,
                                contentColor = Navy
                            )
                        ) {
                            Text(
                                if (isNavigating) "Navigating..."
                                else "Start Navigation"
                            )
                        }
                    }
                }
            }
        }
        // Destination arrival popup
        if (hasArrived) {
            AlertDialog(
                onDismissRequest = {
                    hasArrived = false
                },
                title = {
                    Text(
                        text = "You've arrived!",
                        color = Cyan
                    )
                },
                text = {
                    Text(
                        text = "You have reached your destination.",
                        color = White
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            hasArrived = false
                        }
                    ) {
                        Text("End Navigation")
                    }
                },
                containerColor = Navy
            )
        }

        if (isNavigating) {

            // Navigation instruction and information panel
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(
                        top = 70.dp,
                        start = 12.dp,
                        end = 12.dp
                    ),
                color = Navy,
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    // Current navigation instruction
                    Text(
                        text = currentInstruction,
                        color = Cyan,
                        fontSize = 20.sp
                    )

                    // Distance to next turn
                    Text(
                        text = "Distance to next turn: ${distanceToNextTurn.toInt()} m",
                        color = White,
                        fontSize = 15.sp
                    )

                    // Next road name
                    Text(
                        text = "Next road: $nextRoadName",
                        color = White,
                        fontSize = 15.sp
                    )
                }
            }

            // Temporary button for testing navigation steps
            Button(
                enabled = nextStepIndex in routeSteps.indices,
                onClick = {
                    if (nextStepIndex in routeSteps.indices) {
                        currentStepIndex = nextStepIndex

                        currentInstruction =
                            routeSteps[currentStepIndex].instruction

                        nextRoadName =
                            routeSteps[currentStepIndex].roadName.ifBlank {
                                "Unnamed road"
                            }

                        nextStepIndex++
                    }
                },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(16.dp)
            ) {
                Text("Next Step (Test)")
            }


            Button(
                onClick = {
                    isGpsSimulation = !isGpsSimulation
                    simulationRouteIndex = 0
                }
            ) {
                Text(
                    if (isGpsSimulation) "Stop GPS Simulation"
                    else "Start GPS Simulation"
                )
            }
            LaunchedEffect(isGpsSimulation, isNavigating) {

                while (
                    isGpsSimulation &&
                    isNavigating &&
                    simulationRouteIndex < routeCoordinates.size
                ) {
                    val point = routeCoordinates[simulationRouteIndex]

                    val simulatedLocation = Location("GPS_SIMULATION").apply {
                        latitude = point.latitude
                        longitude = point.longitude
                    }

                    // Send simulated coordinates to the existing navigation logic
                    processNavigationLocation(simulatedLocation)
                    // Update simulated car position on the map
                    val simulatedPosition = LatLng(
                        point.latitude,
                        point.longitude
                    )

                    currentPosition = simulatedPosition

                    currentMarker?.let {
                        mapLibreMap?.removeMarker(it)
                    }

                    currentMarker = mapLibreMap?.addMarker(
                        MarkerOptions()
                            .position(simulatedPosition)
                            .title("Simulated Car")
                    )

                    mapLibreMap?.animateCamera(
                        CameraUpdateFactory.newLatLngZoom(
                            simulatedPosition,
                            17.0
                        )
                    )
                    // Move to the next route coordinate
                    simulationRouteIndex++

                    kotlinx.coroutines.delay(1000)
                }

                if (simulationRouteIndex >= routeCoordinates.size) {
                    isGpsSimulation = false
                }
            }

            // Stop navigation button
            Button(
                onClick = {
                    isNavigating = false
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.DarkGray,
                    contentColor = White
                ),
                shape = RoundedCornerShape(50.dp)
            ) {
                Text("Stop")
            }
        }
    }
}