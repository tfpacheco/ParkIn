package com.parkin.app.ui.nfcEntry


import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.CardMembership
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.parkin.app.data.supabase
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private val SheetBlack = Color(0xFF151922)
private val SheetCard = Color(0xFF222936)
private val SheetBorder = Color(0xFF343D4C)
private val SheetWhite = Color.White
private val SheetMuted = Color(0xFFADB5C4)
private val ParkInBlue = Color(0xFF2563EB)

@Serializable
data class AccessCard(
    @SerialName("numero_cartao")
    val cardNumber: String,
    val estado: String
)

@Serializable
data class UserSubscription(
    @SerialName("plano_id")
    val planId: String,
    val estado: String
)

@Serializable
data class Plan(
    val nome: String
)

@Serializable
private data class ParkOption(
    val id: String,
    val nome: String
)

// Estados do cartão
sealed class CardState {
    object Loading : CardState()

    data class Success(
        val userName: String,
        val planName: String,
        val cardNumber: String
    ) : CardState()

    object NoCard : CardState()
    object NoUser : CardState()

    data class Error(val message: String) : CardState()
}

// ViewModel
class CardViewModel : androidx.lifecycle.ViewModel() {

    private val _state =
        MutableStateFlow<CardState>(CardState.Loading)

    val state: StateFlow<CardState> = _state

    fun loadUserData() {
        viewModelScope.launch {
            _state.value = CardState.Loading

            try {
                val user = supabase.auth.currentSessionOrNull()?.user

                if (user == null) {
                    _state.value = CardState.NoUser
                    return@launch
                }

                val metadata = user.userMetadata

                fun obterDado(vararg chaves: String): String {
                    return chaves.firstNotNullOfOrNull { chave ->
                        metadata?.get(chave)
                            ?.jsonPrimitive
                            ?.contentOrNull
                            ?.trim()
                            ?.takeIf { it.isNotBlank() && it != "null" }
                    } ?: ""
                }

                val firstName = obterDado("first_name", "given_name")
                val lastName = obterDado("last_name", "family_name")

                val userName = listOf(firstName, lastName)
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
                    .ifBlank {
                        obterDado("full_name", "name", "display_name")
                    }
                    .ifBlank {
                        "Utilizador"
                    }

                val cards = supabase
                    .from("cartoes")
                    .select {
                        filter {
                            eq("user_id", user.id)
                        }
                    }
                    .decodeList<AccessCard>()

                val card = cards.firstOrNull()

                if (card == null) {
                    _state.value = CardState.NoCard
                    return@launch
                }

                val subscriptions = supabase
                    .from("subscricoes")
                    .select {
                        filter {
                            eq("user_id", user.id)
                            eq("estado", "ativa")
                        }
                    }
                    .decodeList<UserSubscription>()

                val subscription = subscriptions.firstOrNull()

                if (subscription == null) {
                    _state.value = CardState.NoCard
                    return@launch
                }

                val plans = supabase
                    .from("planos")
                    .select {
                        filter {
                            eq("id", subscription.planId)
                        }
                    }
                    .decodeList<Plan>()

                val planName = plans.firstOrNull()?.nome
                    ?: "Plano não identificado"

                _state.value = CardState.Success(
                    userName = userName,
                    planName = planName,
                    cardNumber = card.cardNumber
                )

            } catch (e: Exception) {
                _state.value = CardState.Error(
                    e.message
                        ?: "Não foi possível carregar o cartão."
                )
            }
        }
    }
}

// Ecrã principal
@Composable
fun CardScreen(
    navController: NavController,
    viewModel: CardViewModel = viewModel(),
    onNavigateToLogin: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = MaterialTheme.colorScheme

    var showAddCardSheet by remember {
        mutableStateOf(false)
    }

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.loadUserData()
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        when (val currentState = state) {

            CardState.Loading -> {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = ParkInBlue
                )
            }

            CardState.NoUser -> {
                EmptyCardState(
                    title = "Inicia sessão",
                    description = "Inicia sessão para consultares o teu cartão ParkIn.",
                    buttonText = "Iniciar sessão",
                    icon = {
                        Icon(
                            Icons.Default.AddCard,
                            contentDescription = null,
                            modifier = Modifier.size(128.dp),

                        )
                    },
                    onClick = onNavigateToLogin
                )
            }

            CardState.NoCard -> {
                EmptyCardState(
                    title = "Cria o teu cartão ParkIn",
                    description = "",
                    buttonText = "Criar / Renovar cartão",
                    icon = {
                        Icon(
                            Icons.Default.AddCard,
                            contentDescription = null,
                            modifier = Modifier.size(58.dp),
                        )
                    },
                    onClick = {
                        showAddCardSheet = true
                    }
                )
            }

            is CardState.Error -> {
                EmptyCardState(
                    title = "Não foi possível carregar",
                    description = currentState.message,
                    buttonText = "Tentar novamente",
                    icon = {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(58.dp),
                            tint = colors.error
                        )
                    },
                    onClick = {
                        viewModel.loadUserData()
                    }
                )
            }

            is CardState.Success -> {
                ParkInCardContent(
                    userName = currentState.userName,
                    planName = currentState.planName,
                    cardNumber = currentState.cardNumber
                )
            }
        }
    }

    if (showAddCardSheet) {
        AddCardBottomSheet(
            navController = navController,
            onDismiss = {
                showAddCardSheet = false
            }
        )
    }
}


@Composable
private fun EmptyCardState(
    title: String,
    description: String,
    buttonText: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp)
            .padding(top = 70.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        Box(
            modifier = Modifier
                .size(88.dp),
            contentAlignment = Alignment.Center
        ) {
            CompositionLocalProvider(
                LocalContentColor provides ParkInBlue
            ) {
                icon()
            }
        }

        Spacer(Modifier.height(32.dp))

        Text(
            text = title,
            color = colors.onBackground,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )


        if (description.isNotBlank()) {
            Spacer(Modifier.height(12.dp))

            Text(
                text = description,
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }

        Spacer(Modifier.height(32.dp))

        Button(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ParkInBlue
            )
        ) {
            Text(
                text = buttonText,
                fontWeight = FontWeight.Bold
            )
        }
    }
}


@Composable
private fun ParkInCardContent(
    userName: String,
    planName: String,
    cardNumber: String
) {
    val colors = MaterialTheme.colorScheme

    var isZoomed by remember {
        mutableStateOf(false)
    }

    val scale by animateFloatAsState(
        targetValue = if (isZoomed) 1.08f else 1f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = 250f
        ),
        label = "cardZoom"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = 20.dp)
            .padding(top = 55.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.65f)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .shadow(
                    elevation = if (isZoomed) 24.dp else 8.dp,
                    shape = RoundedCornerShape(26.dp)
                )
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF2563EB),
                            Color(0xFF1744B8),
                            Color(0xFF102B5C)
                        )
                    )
                )
                .clickable {
                    isZoomed = !isZoomed
                }
                .padding(22.dp)
        ) {
            // Elemento decorativo
            Box(
                modifier = Modifier
                    .size(190.dp)
                    .align(Alignment.CenterEnd)
                    .offset(x = 75.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(Color.White.copy(alpha = 0.06f))
            )

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Logótipo
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ParkIn",
                        color = Color.White,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold
                    )

                    Icon(
                        imageVector = Icons.Default.LocalParking,
                        contentDescription = "ParkIn",
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }

                // Dados do cartão
                Column {
                    Text(
                        text = userName,
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )

                    Spacer(Modifier.height(5.dp))

                    Text(
                        text = cardNumber,
                        color = Color.White.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Surface(
                            color = Color(0xFF102B5C).copy(alpha = 0.65f),
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(
                                    horizontal = 12.dp,
                                    vertical = 7.dp
                                ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(Color(0xFF4ADE80))
                                )

                                Spacer(Modifier.width(7.dp))

                                Text(
                                    text = "Ativo",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}



@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCardBottomSheet(
    navController: NavController,
    onDismiss: () -> Unit
) {
    var selectedType by remember {
        mutableStateOf("universal")
    }

    var parks by remember {
        mutableStateOf<List<ParkOption>>(emptyList())
    }

    var selectedParkId by remember {
        mutableStateOf<String?>(null)
    }

    var selectedParkName by remember {
        mutableStateOf<String?>(null)
    }

    var loadingParks by remember {
        mutableStateOf(false)
    }

    var parkError by remember {
        mutableStateOf<String?>(null)
    }

    var retryCounter by remember {
        mutableIntStateOf(0)
    }

    val price = if (selectedType == "universal") 19.99 else 9.99

    LaunchedEffect(selectedType, retryCounter) {
        if (selectedType == "especifico") {
            loadingParks = true
            parkError = null

            try {
                parks = supabase
                    .from("parques")
                    .select()
                    .decodeList<ParkOption>()

                if (parks.isEmpty()) {
                    parkError = "Não existem parques disponíveis."
                }
            } catch (e: Exception) {
                parkError = e.message
                    ?: "Não foi possível carregar os parques."
            } finally {
                loadingParks = false
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SheetBlack,
        contentColor = SheetWhite,
        tonalElevation = 0.dp,
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = Color.Gray,
                width = 40.dp
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "O teu cartão ParkIn",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = SheetWhite
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = "Escolhe o plano mensal que melhor se adapta às tuas necessidades.",
                style = MaterialTheme.typography.bodyMedium,
                color = SheetMuted
            )

            Spacer(Modifier.height(24.dp))

            Text(
                text = "ESCOLHE O TEU PLANO",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF9CA3AF)
            )

            Spacer(Modifier.height(12.dp))

            CardTypeOption(
                title = "Universal",
                description = "Estaciona em todos os parques ParkIn.",
                price = "19,99 €",
                selected = selectedType == "universal",
                icon = {
                    Icon(
                        imageVector = Icons.Default.LocalParking,
                        contentDescription = null,
                        tint = if (selectedType == "universal") {
                            ParkInBlue
                        } else {
                            SheetMuted
                        },
                        modifier = Modifier.size(27.dp)
                    )
                },
                onClick = {
                    selectedType = "universal"
                    selectedParkId = null
                    selectedParkName = null
                }
            )

            Spacer(Modifier.height(12.dp))

            CardTypeOption(
                title = "Específico",
                description = "Escolhe um parque e estaciona nesse local.",
                price = "9,99 €",
                selected = selectedType == "especifico",
                icon = {
                    Icon(
                        imageVector = Icons.Default.LocalParking,
                        contentDescription = null,
                        tint = if (selectedType == "especifico") {
                            ParkInBlue
                        } else {
                            SheetMuted
                        },
                        modifier = Modifier.size(29.dp)
                    )
                },
                onClick = {
                    selectedType = "especifico"
                    selectedParkId = null
                    selectedParkName = null
                }
            )

            if (selectedType == "especifico") {
                Spacer(Modifier.height(24.dp))

                Text(
                    text = "Seleciona o parque",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = SheetWhite
                )

                Spacer(Modifier.height(12.dp))

                when {
                    loadingParks -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = ParkInBlue
                            )
                        }
                    }

                    parkError != null -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Color(0xFF29212A),
                                    RoundedCornerShape(14.dp)
                                )
                                .padding(16.dp)
                        ) {
                            Text(
                                text = parkError ?: "",
                                color = Color(0xFFFCA5A5)
                            )

                            TextButton(
                                onClick = {
                                    retryCounter++
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    tint = SheetWhite
                                )

                                Spacer(Modifier.width(6.dp))

                                Text(
                                    "Tentar novamente",
                                    color = SheetWhite
                                )
                            }
                        }
                    }

                    else -> {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            parks.forEach { park ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedParkId = park.id
                                            selectedParkName = park.nome
                                        },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selectedParkId == park.id) {
                                        ParkInBlue.copy(alpha = 0.18f)
                                    } else {
                                        SheetCard
                                    },
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (selectedParkId == park.id) {
                                            ParkInBlue
                                        } else {
                                            SheetBorder
                                        }
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(
                                            horizontal = 14.dp,
                                            vertical = 12.dp
                                        ),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DirectionsCar,
                                            contentDescription = null,
                                            tint = if (selectedParkId == park.id) {
                                                ParkInBlue
                                            } else {
                                                SheetMuted
                                            },
                                            modifier = Modifier.size(22.dp)
                                        )

                                        Spacer(Modifier.width(12.dp))

                                        Text(
                                            text = park.nome,
                                            color = SheetWhite,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.weight(1f)
                                        )

                                        RadioButton(
                                            selected = selectedParkId == park.id,
                                            onClick = {
                                                selectedParkId = park.id
                                                selectedParkName = park.nome
                                            },
                                            colors = RadioButtonDefaults.colors(
                                                selectedColor = ParkInBlue,
                                                unselectedColor = Color.Gray
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            HorizontalDivider(
                color = SheetBorder
            )

            Spacer(Modifier.height(20.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.CreditCard,
                    contentDescription = null,
                    tint = ParkInBlue,
                    modifier = Modifier.size(22.dp)
                )

                Spacer(Modifier.width(9.dp))

                Text(
                    text = "Resumo da compra",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = SheetWhite
                )
            }

            Spacer(Modifier.height(14.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = SheetCard,
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (selectedType == "universal") {
                                "Plano Universal"
                            } else {
                                "Plano Específico"
                            },
                            color = SheetMuted
                        )

                        Text(
                            text = "%.2f €".format(price),
                            color = SheetWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (
                        selectedType == "especifico" &&
                        selectedParkName != null
                    ) {
                        Spacer(Modifier.height(10.dp))

                        Text(
                            text = "Parque selecionado",
                            color = Color(0xFF9CA3AF),
                            style = MaterialTheme.typography.labelSmall
                        )

                        Spacer(Modifier.height(4.dp))

                        Text(
                            text = selectedParkName ?: "",
                            color = SheetWhite,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    HorizontalDivider(
                        color = SheetBorder
                    )

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                tint = SheetMuted,
                                modifier = Modifier.size(17.dp)
                            )

                            Spacer(Modifier.width(7.dp))

                            Text(
                                text = "Duração",
                                color = SheetMuted
                            )
                        }

                        Text(
                            text = "1 mês",
                            color = SheetWhite,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            Button(
                onClick = {
                    val savedStateHandle =
                        navController.currentBackStackEntry?.savedStateHandle

                    savedStateHandle?.set("card_type", selectedType)
                    savedStateHandle?.set("card_price", price)
                    savedStateHandle?.set("park_id", selectedParkId)

                    onDismiss()
                    navController.navigate("payment")
                },
                enabled = selectedType == "universal" ||
                        (selectedParkId != null && !loadingParks),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ParkInBlue,
                    disabledContainerColor = Color(0xFF414B5B)
                )
            ) {
                Icon(
                    imageVector = Icons.Default.CreditCard,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp)
                )

                Spacer(Modifier.width(9.dp))

                Text(
                    text = "Continuar para pagamento",
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = "O pagamento será confirmado antes de ativar ou renovar a subscrição.",
                color = SheetMuted,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// Opção de plano
@Composable
private fun CardTypeOption(
    title: String,
    description: String,
    price: String,
    selected: Boolean,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) {
            Color(0xFF1D3155)
        } else {
            SheetCard
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) {
                ParkInBlue
            } else {
                SheetBorder
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(
                    selectedColor = ParkInBlue,
                    unselectedColor = Color.Gray
                )
            )

            Spacer(Modifier.width(8.dp))

            icon()

            Spacer(Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    color = SheetWhite,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(Modifier.height(5.dp))

                Text(
                    text = description,
                    color = SheetMuted,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(Modifier.width(8.dp))

            Column(
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = price,
                    color = SheetWhite,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    text = "/ mês",
                    color = SheetMuted,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}
