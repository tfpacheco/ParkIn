
package com.parkin.app.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.nfc.NfcAdapter
import android.provider.Settings

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController

import com.parkin.app.data.supabase
import com.parkin.app.ui.nfcEntry.CardScreen
import com.parkin.app.ui.nfcEntry.NfcStatus
import com.parkin.app.ui.nfcEntry.getNfcStatus
import com.parkin.app.ui.theme.JakartaSans

import io.github.jan.supabase.auth.*
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.realtime.*

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserProfile(
    val id: String,
    @SerialName("first_name") val firstName: String? = null,
    @SerialName("last_name") val lastName: String? = null,
    @SerialName("nfc_uid") val nfcUid: String? = null,
    val role: String? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(navController: NavController) {

    val context = LocalContext.current

    nfcEstado()

    var userRole by remember {
        mutableStateOf("user")
    }

    var nfcStatus by remember {
        mutableStateOf(getNfcStatus(context))
    }

    var selectedMode by remember {
        mutableIntStateOf(0)
    }

    // Atualização do estado NFC
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                nfcStatus = getNfcStatus(context)
            }
        }

        val filter = IntentFilter(NfcAdapter.ACTION_ADAPTER_STATE_CHANGED)

        context.registerReceiver(receiver, filter)

        onDispose {
            context.unregisterReceiver(receiver)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                nfcStatus = getNfcStatus(context)
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }


    val user = supabase.auth.currentUserOrNull()

    LaunchedEffect(user) {
        if (user != null) {
            try {
                val profile = supabase.from("users")
                    .select {
                        filter {
                            eq("id", user.id)
                        }
                    }
                    .decodeSingleOrNull<UserProfile>()

                userRole = profile?.role ?: "user"

            } catch (e: Exception) {
                userRole = "user"
            }
        }
    }

    // Aviso quando o NFC está desligado
    if (nfcStatus == NfcStatus.DISABLED) {
        AlertDialog(
            onDismissRequest = {},
            title = {
                Text(
                    "NFC desativado",
                    fontFamily = JakartaSans,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    "Para usar o ParkIn, tens de ligar o NFC nas definições.",
                    fontFamily = JakartaSans
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        context.startActivity(
                            Intent(Settings.ACTION_NFC_SETTINGS)
                        )
                    }
                ) {
                    Text(
                        "Ir para as definições",
                        fontFamily = JakartaSans,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }

    Scaffold(
        topBar = {
            ParkInTopAppBar()
        }
    ) { innerPadding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {


            ActiveSessionCard(
                navController = navController,
                amountCents = 250,
                hasActiveSession = false
            )

            Spacer(modifier = Modifier.height(24.dp))


            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(5.dp)
            ) {

                HomeModeButton(
                    text = "NFC",
                    selected = selectedMode == 0,
                    modifier = Modifier.weight(1f)
                ) {
                    selectedMode = 0
                }

                HomeModeButton(
                    text = "Cartão Digital",
                    selected = selectedMode == 1,
                    modifier = Modifier.weight(1f)
                ) {
                    selectedMode = 1
                }
            }

            Spacer(modifier = Modifier.height(18.dp))


            if (selectedMode == 0) {

                NfcHomeContent(
                    nfcStatus = nfcStatus,
                    onEnterExit = {
                        navController.navigate("nfc")
                    }
                )

            } else {

                CardScreen(
                    navController = navController,
                    onNavigateToLogin = {
                        navController.navigate("login")
                    }
                )
            }

            if (userRole == "admin") {

                Spacer(modifier = Modifier.height(16.dp))

                ShortcutCard(
                    title = "Painel Admin",
                    subtitle = null,
                    icon = Icons.Default.AdminPanelSettings,
                    color = MaterialTheme.colorScheme.primary,
                    onClick = {
                        navController.navigate("admin_panel")
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun HomeModeButton(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(50.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                Color.Transparent
            },
            contentColor = if (selected) {
                Color.White
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = if (selected) 2.dp else 0.dp
        )
    ) {
        Text(
            text = text,
            fontFamily = JakartaSans,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun NfcHomeContent(
    nfcStatus: NfcStatus,
    onEnterExit: () -> Unit
) {
    val transition = rememberInfiniteTransition(
        label = "nfcPulse"
    )

    val pulse1 by transition.animateFloat(
        initialValue = 0.75f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, delayMillis = 0),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse1"
    )

    val pulse2 by transition.animateFloat(
        initialValue = 0.75f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, delayMillis = 500),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse2"
    )

    val pulse3 by transition.animateFloat(
        initialValue = 0.75f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, delayMillis = 1000),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse3"
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Spacer(modifier = Modifier.height(22.dp))

        // Animação NFC com círculos pulsantes
        Box(
            modifier = Modifier.size(190.dp),
            contentAlignment = Alignment.Center
        ) {

            Box(
                modifier = Modifier
                    .size(150.dp)
                    .graphicsLayer {
                        scaleX = pulse1
                        scaleY = pulse1
                        alpha = ((1.35f - pulse1) / 0.60f)
                            .coerceIn(0f, 1f)
                    }
                    .border(
                        2.dp,
                        MaterialTheme.colorScheme.primary,
                        CircleShape
                    )
            )

            Box(
                modifier = Modifier
                    .size(150.dp)
                    .graphicsLayer {
                        scaleX = pulse2
                        scaleY = pulse2
                        alpha = ((1.35f - pulse2) / 0.60f)
                            .coerceIn(0f, 1f)
                    }
                    .border(
                        2.dp,
                        MaterialTheme.colorScheme.primary,
                        CircleShape
                    )
            )

            Box(
                modifier = Modifier
                    .size(150.dp)
                    .graphicsLayer {
                        scaleX = pulse3
                        scaleY = pulse3
                        alpha = ((1.35f - pulse3) / 0.60f)
                            .coerceIn(0f, 1f)
                    }
                    .border(
                        2.dp,
                        MaterialTheme.colorScheme.primary,
                        CircleShape
                    )
            )

            Box(
                modifier = Modifier
                    .size(105.dp)
                    .clip(CircleShape)
                    .background(
                        MaterialTheme.colorScheme.primary.copy(
                            alpha = 0.10f
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Contactless,
                    contentDescription = "NFC",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(65.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Aproxime o dispositivo do leitor",
            fontFamily = JakartaSans,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(14.dp))

        when (nfcStatus) {

            NfcStatus.ENABLED -> {
                NfcStatusIndicator(
                    text = "NFC ativo",
                    color = Color(0xFF22A45A)
                )
            }

            NfcStatus.DISABLED -> {
                NfcStatusIndicator(
                    text = "NFC desativado",
                    color = Color(0xFFE69A20)
                )
            }

            NfcStatus.NOT_SUPPORTED -> {
                NfcStatusIndicator(
                    text = "NFC não suportado",
                    color = Color(0xFFD84343)
                )
            }
        }

        Spacer(modifier = Modifier.height(26.dp))

    }
}

@Composable
private fun NfcStatusIndicator(
    text: String,
    color: Color
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50.dp))
            .background(color.copy(alpha = 0.10f))
            .padding(
                horizontal = 18.dp,
                vertical = 10.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )

        Spacer(modifier = Modifier.width(9.dp))

        Text(
            text = text,
            fontFamily = JakartaSans,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = color
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParkInTopAppBar() {
    TopAppBar(
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "P",
                        color = Color(0xFF2563EB),
                        fontFamily = JakartaSans,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 21.sp
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = "ParkIn",
                    fontFamily = JakartaSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = Color.White
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primary,
            titleContentColor = Color.White
        ),
        modifier = Modifier
            .height(64.dp)
            .clip(
                RoundedCornerShape(
                    bottomStart = 18.dp,
                    bottomEnd = 18.dp
                )
            )
    )
}

@Composable
fun ActiveSessionCard(
    navController: NavController,
    amountCents: Int,
    hasActiveSession: Boolean
) {
    val primary = MaterialTheme.colorScheme.primary
    val surface = MaterialTheme.colorScheme.surface
    val onSurface = MaterialTheme.colorScheme.onSurface

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(surface)
            .border(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                RoundedCornerShape(22.dp)
            )
            .padding(20.dp)
    ) {

        Column(
            modifier = Modifier.fillMaxWidth()
        ) {

            if (hasActiveSession) {

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF22C55E))
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        "Estacionamento ativo",
                        fontFamily = JakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = onSurface
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    SessionInfoItem("Entrada", "21:42")
                    SessionInfoItem("Duração", "38 min")
                    SessionInfoItem("Valor", "1,20 €")
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = {
                        navController.navigate("payment")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primary
                    )
                ) {
                    Text(
                        "Pagar e sair",
                        fontFamily = JakartaSans,
                        fontWeight = FontWeight.Bold
                    )
                }

            } else {

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(onSurface.copy(alpha = 0.25f))
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        "Sessão não ativa",
                        fontFamily = JakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = onSurface
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    "Ainda não estás estacionado.",
                    fontFamily = JakartaSans,
                    fontSize = 12.sp,
                    color = onSurface.copy(alpha = 0.50f)
                )
            }
        }
    }
}

@Composable
fun SessionInfoItem(
    label: String,
    value: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            label,
            fontFamily = JakartaSans,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.secondary
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            value,
            fontFamily = JakartaSans,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
        )
    }
}

@Composable
fun ShortcutCard(
    title: String,
    subtitle: String?,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val surface = MaterialTheme.colorScheme.surface
    val onSurface = MaterialTheme.colorScheme.onSurface

    Box(
        modifier = modifier
            .height(105.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(surface)
            .border(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                RoundedCornerShape(20.dp)
            )
            .clickable {
                onClick()
            }
            .padding(14.dp)
    ) {

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(color.copy(alpha = 0.09f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        icon,
                        contentDescription = title,
                        tint = color,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = onSurface.copy(alpha = 0.3f),
                    modifier = Modifier.size(18.dp)
                )
            }

            Column {
                Text(
                    title,
                    fontFamily = JakartaSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = onSurface
                )

                if (subtitle != null) {
                    Text(
                        subtitle,
                        fontFamily = JakartaSans,
                        fontSize = 10.sp,
                        color = onSurface.copy(alpha = 0.50f)
                    )
                }
            }
        }
    }
}

@Composable
fun nfcEstado() {
    val userId = supabase.auth.currentUserOrNull()?.id

    LaunchedEffect(userId) {
        if (userId == null) return@LaunchedEffect

        try {
            val channel = supabase.realtime.channel(
                "active_parking_channel_$userId"
            )

            supabase.realtime.connect()
            channel.subscribe()

        } catch (e: Exception) {
            // A ligação Realtime não deve bloquear a Home.
        }
    }
}
