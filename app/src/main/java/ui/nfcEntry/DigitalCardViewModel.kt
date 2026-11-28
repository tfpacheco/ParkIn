package com.parkin.app.ui.nfcEntry

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Contactless
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import com.parkin.app.data.supabase


@Serializable
data class userProfile(
    val id: String,
    val firstName: String,
    val lastName: String
)

@Serializable
data class UserPlan(
    val planName: String,
    val cardNumber: String,
    val isActive: Boolean
)

sealed class DigitalCardState {
    object Loading : DigitalCardState()
    data class Success(
        val userName: String,
        val planName: String,
        val cardNumber: String,
        val isNfcEnabled: Boolean = true
    ) : DigitalCardState()
    data class Error(val message: String) : DigitalCardState()
    object NoUser : DigitalCardState()
}


class DigitalCardViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<DigitalCardState>(DigitalCardState.Loading)
    val uiState: StateFlow<DigitalCardState> = _uiState.asStateFlow()

    init {
        loadUserData()
    }

    private fun loadUserData() {
        viewModelScope.launch {
            _uiState.value = DigitalCardState.Loading
            try {
                val user = supabase.auth.currentSessionOrNull()?.user
                if (user == null) {
                    _uiState.value = DigitalCardState.NoUser
                    return@launch
                }

                val profile = supabase.from("profiles")
                    .select(columns = Columns.raw("id, first_name, last_name")) {
                        filter { eq("id", user.id) }
                    }
                    .decodeSingleOrNull<userProfile>()

                val plan = supabase.from("user_plans")
                    .select(columns = Columns.raw("plan_name, card_number, is_active")) {
                        filter {
                            eq("user_id", user.id)
                            eq("is_active", true)
                        }
                    }
                    .decodeSingleOrNull<UserPlan>()

                if (profile != null && plan != null) {
                    _uiState.value = DigitalCardState.Success(
                        userName = "${profile.firstName} ${profile.lastName}",
                        planName = plan.planName,
                        cardNumber = plan.cardNumber
                    )
                } else {
                    _uiState.value = DigitalCardState.Error("Dados do utilizador incompletos.")
                }

            } catch (e: Exception) {
                _uiState.value = DigitalCardState.Error("Erro ao carregar dados: ${e.localizedMessage}")
            }

        }

    }

    fun toggleAccessMode() {
        val currentState = _uiState.value
        if (currentState is DigitalCardState.Success) {
            _uiState.value = currentState.copy(isNfcEnabled = !currentState.isNfcEnabled)
        }
    }
}
@Composable
fun DigitalCardScreen(
    viewModel: DigitalCardViewModel = viewModel(),
    onNavigateToLogin: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    Box(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        when (val state = uiState) {
            is DigitalCardState.Loading -> {
                CircularProgressIndicator()
            }
            is DigitalCardState.Success -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "O Teu Cartão ParkIn",
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.padding(bottom = 24.dp)
                    )
                }
            }
            is DigitalCardState.Error -> {
                Text(text = "Erro: ${state.message}", color = MaterialTheme.colorScheme.error)
            }
            is DigitalCardState.NoUser -> {
                onNavigateToLogin()
            }
        }
    }
}
