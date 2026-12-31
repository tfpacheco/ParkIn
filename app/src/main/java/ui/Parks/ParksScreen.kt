
package com.parkin.app.ui.Parks

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import com.google.android.gms.location.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.*
import com.parkin.app.ui.theme.JakartaSans
import com.parkin.app.ui.theme.LightBg
import com.parkin.app.data.supabase
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private val ParkInBlue = Color(0xFF4169E1)
private val ParkInDarkBlue = Color(0xFF1D52BA)
private val TextDark = Color(0xFF172033)
private val TextGray = Color(0xFF718096)
private val BorderColor = Color(0xFFE8EDF5)
private val FieldBackground = Color(0xFFF8FAFC)

data class ParkItem(
    val id: String,
    val name: String,
    val address: String,
    val pricePerHour: String,
    val totalSpots: String,
    val location: LatLng
)

@Serializable
data class ActiveParkingSession(
    @SerialName("parque_id")
    val parkId: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParksScreen(
    navController: NavController,
    isDarkTheme: Boolean
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme

    val screenBackground = if (isDarkTheme) colors.background else LightBg
    val cardBackground = if (isDarkTheme) colors.surface else Color.White
    val primaryText = if (isDarkTheme) colors.onSurface else TextDark
    val secondaryText = if (isDarkTheme) colors.onSurfaceVariant else TextGray
    val borderColor = if (isDarkTheme) Color(0xFF353B48) else BorderColor
    val fieldBackground = if (isDarkTheme) Color(0xFF292F3A) else FieldBackground

    val parksList = remember {
        listOf(
            ParkItem(
                "1",
                "Parque da Avenida",
                "Av. Infante D. Henrique, Ponta Delgada",
                "0,80 € / h",
                "120 lugares",
                LatLng(37.73966027979891, -25.666723995817502)
            ),
            ParkItem(
                "2",
                "Parque do Castilho",
                "Rua do Castilho, Ponta Delgada",
                "0,70 € / h",
                "85 lugares",
                LatLng(37.74191793418096, -25.670657802740894)
            ),
            ParkItem(
                "3",
                "Parque Teatro Micaelense",
                "Rua Dr. Francisco Machado Faria e Maia, Ponta Delgada",
                "0,50 € / h",
                "50 lugares",
                LatLng(37.74163289009793, -25.665683279108382)
            ),
            ParkItem(
                "4",
                "Parque Mercado da Graça",
                "Ponta Delgada",
                "0,60 € / h",
                "90 lugares",
                LatLng(37.741869925041, -25.663711784551868)
            )
        )
    }

    var activeSessionsByPark by remember {
        mutableStateOf<Map<String, Int>>(emptyMap())
    }

    var occupancyLoaded by remember {
        mutableStateOf(false)
    }

    var occupancyError by remember {
        mutableStateOf(false)
    }

    LaunchedEffect(Unit) {
        while (true) {
            try {
                val sessions = supabase
                    .from("sessoes")
                    .select {
                        filter {
                            eq("estado", "ativa")
                        }
                    }
                    .decodeList<ActiveParkingSession>()

                activeSessionsByPark = sessions
                    .groupingBy { it.parkId }
                    .eachCount()

                occupancyLoaded = true
                occupancyError = false
            } catch (_: Exception) {
                occupancyLoaded = true
                occupancyError = true
            }

            delay(30_000)
        }
    }

    var selectedPark by remember {
        mutableStateOf(parksList[0])
    }

    var userLocation by remember {
        mutableStateOf(LatLng(37.7390, -25.6720))
    }

    var showMap by remember {
        mutableStateOf(false)
    }

    var isMapLoaded by remember {
        mutableStateOf(false)
    }

    val saoMiguelBounds = remember {
        LatLngBounds(
            LatLng(37.6800, -25.8800),
            LatLng(37.9200, -25.1200)
        )
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(
            selectedPark.location,
            16f
        )
    }

    val lightMapStyleJson = remember {
        """
        [
          {
            "featureType": "poi",
            "elementType": "labels.icon",
            "stylers": [{"visibility": "off"}]
          },
          {
            "featureType": "poi.business",
            "stylers": [{"visibility": "off"}]
          },
          {
            "featureType": "transit",
            "elementType": "labels.icon",
            "stylers": [{"visibility": "off"}]
          }
        ]
        """.trimIndent()
    }

    val darkMapStyleJson = remember {
        """
        [
          {
            "elementType": "geometry",
            "stylers": [{"color": "#212121"}]
          },
          {
            "elementType": "labels.icon",
            "stylers": [{"visibility": "off"}]
          },
          {
            "elementType": "labels.text.fill",
            "stylers": [{"color": "#757575"}]
          },
          {
            "elementType": "labels.text.stroke",
            "stylers": [{"color": "#212121"}]
          },
          {
            "featureType": "administrative",
            "elementType": "geometry",
            "stylers": [{"color": "#757575"}]
          },
          {
            "featureType": "poi.business",
            "stylers": [{"visibility": "off"}]
          },
          {
            "featureType": "road",
            "elementType": "geometry",
            "stylers": [{"color": "#2c2c2c"}]
          },
          {
            "featureType": "road",
            "elementType": "geometry.stroke",
            "stylers": [{"color": "#1a1a1a"}]
          },
          {
            "featureType": "water",
            "elementType": "geometry",
            "stylers": [{"color": "#000000"}]
          }
        ]
        """.trimIndent()
    }

    val mapUiSettings = remember {
        MapUiSettings(
            zoomControlsEnabled = false,
            myLocationButtonEnabled = false,
            compassEnabled = false,
            rotationGesturesEnabled = false,
            scrollGesturesEnabled = true,
            tiltGesturesEnabled = false
        )
    }

    val mapProperties = remember(isDarkTheme) {
        MapProperties(
            latLngBoundsForCameraTarget = saoMiguelBounds,
            minZoomPreference = 12f,
            maxZoomPreference = 18f,
            isBuildingEnabled = false,
            isMyLocationEnabled = false,
            mapStyleOptions = MapStyleOptions(
                if (isDarkTheme) darkMapStyleJson
                else lightMapStyleJson
            )
        )
    }

    val fusedLocationClient = remember {
        LocationServices.getFusedLocationProviderClient(context)
    }

    val locationCallback = remember {
        object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                for (location in result.locations) {
                    userLocation = LatLng(
                        location.latitude,
                        location.longitude
                    )
                }
            }
        }
    }

    val locationPermissionLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { isGranted ->
            if (isGranted) {
                try {
                    val locationRequest = LocationRequest.Builder(
                        Priority.PRIORITY_HIGH_ACCURACY,
                        3000
                    )
                        .setMinUpdateIntervalMillis(1500)
                        .build()

                    fusedLocationClient.requestLocationUpdates(
                        locationRequest,
                        locationCallback,
                        Looper.getMainLooper()
                    )
                } catch (_: SecurityException) {
                }
            }
        }

    LaunchedEffect(Unit) {
        val permission = Manifest.permission.ACCESS_FINE_LOCATION

        if (
            ContextCompat.checkSelfPermission(
                context,
                permission
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            try {
                val locationRequest = LocationRequest.Builder(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    3000
                )
                    .setMinUpdateIntervalMillis(1500)
                    .build()

                fusedLocationClient.requestLocationUpdates(
                    locationRequest,
                    locationCallback,
                    Looper.getMainLooper()
                )
            } catch (_: SecurityException) {
            }
        } else {
            locationPermissionLauncher.launch(permission)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            fusedLocationClient.removeLocationUpdates(locationCallback)
        }
    }

    fun navigateToPark(park: ParkItem) {
        val gmmIntentUri = Uri.parse(
            "google.navigation:q=${park.location.latitude},${park.location.longitude}&mode=d"
        )

        val mapIntent = Intent(
            Intent.ACTION_VIEW,
            gmmIntentUri
        ).apply {
            setPackage("com.google.android.apps.maps")
        }

        try {
            context.startActivity(mapIntent)
        } catch (_: Exception) {
            val browserIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse(
                    "https://www.google.com/maps/dir/?api=1&destination=${park.location.latitude},${park.location.longitude}"
                )
            )
            context.startActivity(browserIntent)
        }
    }

    Scaffold(
        modifier = Modifier.clip(
            RoundedCornerShape(
                bottomStart = 18.dp,
                bottomEnd = 18.dp
            )
        ),
        containerColor = if (showMap) colors.background else screenBackground,
        topBar = {
            TopAppBar(
                modifier = Modifier.clip(
                    RoundedCornerShape(
                        bottomStart = 18.dp,
                        bottomEnd = 18.dp
                    )
                ),
                title = {
                    Text(
                        text = "Parques",
                        fontFamily = JakartaSans,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (showMap) {
                                showMap = false
                            } else {
                                navController.popBackStack()
                            }
                        }
                    ) {
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ParkInBlue
                ),
                actions = {
                    if (showMap) {
                        IconButton(
                            onClick = {
                                coroutineScope.launch {
                                    cameraPositionState.animate(
                                        CameraUpdateFactory.newLatLngZoom(
                                            userLocation,
                                            17f
                                        )
                                    )
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.MyLocation,
                                contentDescription = "A minha localização",
                                tint = Color.White
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (!showMap) {
                Surface(
                    color = screenBackground,
                    shadowElevation = 8.dp
                ) {
                    Button(
                        onClick = {
                            showMap = true
                            isMapLoaded = false

                            coroutineScope.launch {
                                cameraPositionState.animate(
                                    CameraUpdateFactory.newLatLngZoom(
                                        selectedPark.location,
                                        16f
                                    )
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 12.dp)
                            .height(54.dp),
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ParkInBlue
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Map,
                            contentDescription = null
                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        Text(
                            text = "Ver mapa",
                            fontFamily = JakartaSans,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) { innerPadding ->

        if (!showMap) {

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(screenBackground)
                    .padding(innerPadding),
                contentPadding = PaddingValues(
                    start = 24.dp,
                    end = 24.dp,
                    top = 20.dp,
                    bottom = 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                    }
                }

                items(
                    items = parksList,
                    key = { it.id }
                ) { park ->
                    ParkListCard(
                        park = park,
                        isDarkTheme = isDarkTheme,
                        activeVehicles = if (occupancyLoaded && !occupancyError) {
                            activeSessionsByPark[park.id] ?: 0
                        } else {
                            null
                        },
                        occupancyError = occupancyError,
                        onClick = {
                            selectedPark = park
                            coroutineScope.launch {
                                cameraPositionState.animate(
                                    CameraUpdateFactory.newLatLngZoom(
                                        park.location,
                                        16f
                                    )
                                )
                            }
                        },
                        onNavigate = {
                            navigateToPark(park)
                        }
                    )
                }
            }

        } else {

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                GoogleMap(
                    modifier = Modifier.fillMaxSize(),
                    cameraPositionState = cameraPositionState,
                    uiSettings = mapUiSettings,
                    properties = mapProperties,
                    onMapLoaded = {
                        isMapLoaded = true
                    }
                ) {
                    if (isMapLoaded) {
                        Polyline(
                            points = listOf(
                                userLocation,
                                selectedPark.location
                            ),
                            color = ParkInBlue,
                            width = 8f
                        )

                        Marker(
                            state = MarkerState(
                                position = selectedPark.location
                            ),
                            title = selectedPark.name,
                            snippet = selectedPark.pricePerHour
                        )

                        Marker(
                            state = MarkerState(
                                position = userLocation
                            ),
                            title = "A sua localização"
                        )
                    }
                }

                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopStart)
                        .padding(top = 12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = parksList,
                        key = { it.id }
                    ) { park ->

                        val isSelected = selectedPark.id == park.id

                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    selectedPark = park

                                    coroutineScope.launch {
                                        cameraPositionState.animate(
                                            CameraUpdateFactory.newLatLngZoom(
                                                park.location,
                                                16f
                                            )
                                        )
                                    }
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) {
                                ParkInBlue
                            } else {
                                cardBackground
                            },
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSelected) ParkInBlue else borderColor
                            ),
                            shadowElevation = 3.dp
                        ) {
                            Text(
                                text = park.name,
                                modifier = Modifier.padding(
                                    horizontal = 14.dp,
                                    vertical = 11.dp
                                ),
                                fontFamily = JakartaSans,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                color = if (isSelected) {
                                    Color.White
                                } else {
                                    primaryText
                                }
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 20.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(cardBackground)
                        .border(
                            width = 1.dp,
                            color = borderColor,
                            shape = RoundedCornerShape(24.dp)
                        )
                        .padding(18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(fieldBackground),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalParking,
                                contentDescription = null,
                                tint = ParkInBlue,
                                modifier = Modifier.size(27.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = selectedPark.name,
                                fontFamily = JakartaSans,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = primaryText
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "${selectedPark.pricePerHour}  •  ${selectedPark.totalSpots}",
                                fontFamily = JakartaSans,
                                fontSize = 12.sp,
                                color = ParkInBlue,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    HorizontalDivider(color = borderColor)

                    Spacer(modifier = Modifier.height(12.dp))

                    ParkOccupancyInfo(
                        park = selectedPark,
                        activeVehicles = if (occupancyLoaded && !occupancyError) {
                            activeSessionsByPark[selectedPark.id] ?: 0
                        } else {
                            null
                        },
                        loadFailed = occupancyError,
                        isDarkTheme = isDarkTheme
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Morada",
                                fontFamily = JakartaSans,
                                fontSize = 10.sp,
                                color = secondaryText
                            )

                            Text(
                                text = selectedPark.address,
                                fontFamily = JakartaSans,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = primaryText
                            )
                        }

                        Button(
                            onClick = {
                                navigateToPark(selectedPark)
                            },
                            shape = RoundedCornerShape(13.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ParkInBlue
                            ),
                            contentPadding = PaddingValues(
                                horizontal = 13.dp,
                                vertical = 10.dp
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Directions,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )

                            Spacer(modifier = Modifier.width(6.dp))

                            Text(
                                text = "Navegar",
                                fontFamily = JakartaSans,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParkOccupancyInfo(
    park: ParkItem,
    activeVehicles: Int?,
    loadFailed: Boolean,
    isDarkTheme: Boolean
) {
    val secondaryText = if (isDarkTheme) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        TextGray
    }

    if (activeVehicles == null) {
        Text(
            text = if (loadFailed) {
                "Ocupação indisponível"
            } else {
                "A carregar ocupação..."
            },
            fontFamily = JakartaSans,
            fontSize = 11.sp,
            color = secondaryText
        )
        return
    }

    val capacity = park.totalSpots
        .substringBefore(" ")
        .toIntOrNull() ?: 0

    val availableSpots = (capacity - activeVehicles).coerceAtLeast(0)


    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {

        Text(
            text = "$availableSpots lugares livres",
            fontFamily = JakartaSans,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
        )

        Text(
            text = "$activeVehicles veículos estacionados",
            fontFamily = JakartaSans,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )

    }
}

@Composable
private fun ParkListCard(
    park: ParkItem,
    isDarkTheme: Boolean,
    activeVehicles: Int?,
    occupancyError: Boolean,
    onClick: () -> Unit,
    onNavigate: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    val cardBackground = if (isDarkTheme) colors.surface else Color.White
    val primaryText = if (isDarkTheme) colors.onSurface else TextDark
    val secondaryText = if (isDarkTheme) colors.onSurfaceVariant else TextGray
    val borderColor = if (isDarkTheme) Color(0xFF353B48) else BorderColor
    val fieldBackground = if (isDarkTheme) Color(0xFF292F3A) else FieldBackground

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = cardBackground
        ),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = borderColor
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 0.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(fieldBackground),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.LocalParking,
                        contentDescription = null,
                        tint = ParkInBlue,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Spacer(modifier = Modifier.width(13.dp))

                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = park.name,
                        fontFamily = JakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = primaryText
                    )

                    Spacer(modifier = Modifier.height(5.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = secondaryText,
                            modifier = Modifier.size(14.dp)
                        )

                        Spacer(modifier = Modifier.width(3.dp))

                        Text(
                            text = park.address,
                            fontFamily = JakartaSans,
                            fontSize = 11.sp,
                            color = secondaryText,
                            maxLines = 2
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            HorizontalDivider(color = borderColor)

            Spacer(modifier = Modifier.height(12.dp))

            ParkOccupancyInfo(
                park = park,
                activeVehicles = activeVehicles,
                loadFailed = occupancyError,
                isDarkTheme = isDarkTheme
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = park.pricePerHour,
                        fontFamily = JakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = ParkInDarkBlue
                    )

                    Text(
                        text = park.totalSpots,
                        fontFamily = JakartaSans,
                        fontSize = 11.sp,
                        color = secondaryText
                    )
                }

                OutlinedButton(
                    onClick = onNavigate,
                    shape = RoundedCornerShape(13.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        borderColor
                    ),
                    contentPadding = PaddingValues(
                        horizontal = 12.dp,
                        vertical = 8.dp
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = ParkInBlue
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Directions,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )

                    Spacer(modifier = Modifier.width(5.dp))

                    Text(
                        text = "Navegar",
                        fontFamily = JakartaSans,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}
