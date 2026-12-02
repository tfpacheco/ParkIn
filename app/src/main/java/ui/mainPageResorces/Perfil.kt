
package com.parkin.app.ui.mainPageResorces

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.navigation.NavController
import com.parkin.app.data.supabase
import com.parkin.app.ui.theme.JakartaSans
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.functions.functions
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    navController: NavController,
    isDarkTheme: Boolean,
    onThemeChange: (Boolean) -> Unit
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onPrimary = MaterialTheme.colorScheme.onPrimary

    val scope = rememberCoroutineScope()

    var mensagemDeLogout by remember { mutableStateOf(false) }
    var mensagemDeEliminarConta by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var mensagem by remember { mutableStateOf("") }

    val utilizador = supabase.auth.currentUserOrNull()
    val email = utilizador?.email ?: "Sem email"

    // Obtém o nome a partir dos metadados do Supabase.
    // O Google pode utilizar name, full_name, given_name e family_name.
    val metadata = utilizador?.userMetadata

    fun obterDado(vararg chaves: String): String {
        return chaves.firstNotNullOfOrNull { chave ->
            metadata?.get(chave)
                ?.toString()
                ?.trim('"')
                ?.takeIf { it.isNotBlank() && it != "null" }
        } ?: ""
    }

    val firstName = obterDado("first_name", "given_name")
    val lastName = obterDado("last_name", "family_name")

    val nomeDoUtilizador = listOf(firstName, lastName)
        .filter { it.isNotBlank() }
        .joinToString(" ")
        .ifBlank {
            obterDado("full_name", "name", "display_name")
        }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column(
                        modifier = Modifier.fillMaxHeight(),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Perfil",
                            fontFamily = JakartaSans,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = { navController.popBackStack() }
                    ) {
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF4169E1)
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
    ) { innerPadding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20 .dp),
            horizontalAlignment = Alignment.Start
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = "Foto de perfil",
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE9F0FA))
                        .padding(8.dp),
                    tint = Color(0xFF1D52BA)
                )

                Spacer(modifier = Modifier.width(16.dp))

                Column {
                    Text(
                        text = nomeDoUtilizador.ifEmpty { "Utilizador" },
                        fontFamily = JakartaSans,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = email,
                        fontFamily = JakartaSans,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(
                            alpha = 0.7f
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            Text(
                text = "Opções da Conta",
                fontFamily = JakartaSans,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = onSurface,
                modifier = Modifier.padding(bottom = 10.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(20.dp)
                    )
                    .padding(vertical = 6.dp)
            ) {

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DarkMode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )

                        Text(
                            text = "Modo escuro",
                            fontFamily = JakartaSans,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Switch(
                        checked = isDarkTheme,
                        onCheckedChange = onThemeChange
                    )
                }

                ProfileMenuOption(
                    icon = Icons.Default.DirectionsCar,
                    title = "Os meus veículos",
                    onClick = {
                        navController.navigate("cars_list")
                    }
                )

                ProfileMenuOption(
                    icon = Icons.Default.Notifications,
                    title = "Notificações",
                    onClick = {
                        navController.navigate("notifications")
                    }
                )

                ProfileMenuOption(
                    icon = Icons.Default.History,
                    title = "Histórico",
                    onClick = {
                        navController.navigate("historical")
                    }
                )

                ProfileMenuOption(
                    icon = Icons.AutoMirrored.Filled.ExitToApp,
                    title = "Terminar sessão",
                    tint = Color(0xFFD32F2F),
                    textColor = Color(0xFFD32F2F),
                    onClick = {
                        if (!isLoading) mensagemDeLogout = true
                    }
                )

                ProfileMenuOption(
                    icon = Icons.Default.Delete,
                    title = "Eliminar conta",
                    tint = Color(0xFFD32F2F),
                    textColor = Color(0xFFD32F2F),
                    onClick = {
                        if (!isLoading) mensagemDeEliminarConta = true
                    }
                )
            }

            if (mensagem.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = mensagem,
                    color = Color(0xFFD32F2F),
                    fontSize = 13.sp
                )
            }
        }
    }


    if (mensagemDeLogout) {
        AlertDialog(
            onDismissRequest = {
                if (!isLoading) mensagemDeLogout = false
            },
            title = {
                Text(
                    text = "Terminar sessão",
                    fontFamily = JakartaSans,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Tens a certeza de que queres terminar a sessão?",
                    fontFamily = JakartaSans
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !isLoading,
                    onClick = {
                        scope.launch {
                            isLoading = true
                            mensagem = ""

                            try {
                                supabase.auth.signOut()

                                val preferences =
                                    navController.context.getSharedPreferences(
                                        "preferences",
                                        Context.MODE_PRIVATE
                                    )

                                preferences.edit {
                                    remove("está ativo")
                                    remove("email_do_utilizador")
                                }

                                mensagemDeLogout = false

                                navController.navigate("login") {
                                    popUpTo(0) {
                                        inclusive = true
                                    }
                                    launchSingleTop = true
                                }
                            } catch (e: Exception) {
                                mensagem = "Não foi possível terminar sessão."
                            } finally {
                                isLoading = false
                            }
                        }
                    }
                ) {
                    Text(
                        text = if (isLoading) "A sair..." else "Terminar sessão",
                        color = Color(0xFFD32F2F)
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        mensagemDeLogout = false
                    },
                    enabled = !isLoading
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Diálogo para eliminar conta
    if (mensagemDeEliminarConta) {
        AlertDialog(
            onDismissRequest = {
                if (!isLoading) mensagemDeEliminarConta = false
            },
            title = {
                Text(
                    text = "Eliminar a conta",
                    fontFamily = JakartaSans,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Tens a certeza de que queres eliminar permanentemente a tua conta? Esta ação não pode ser revertida.",
                    fontFamily = JakartaSans
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !isLoading,
                    onClick = {
                        scope.launch {
                            isLoading = true
                            mensagem = ""

                            try {
                                // Chama a Edge Function que elimina
                                // o utilizador no Supabase Auth.
                                supabase.functions.invoke("delete-account")

                                // Depois da eliminação, termina a sessão
                                // local na aplicação.
                                supabase.auth.signOut()

                                val preferences =
                                    navController.context.getSharedPreferences(
                                        "preferences",
                                        Context.MODE_PRIVATE
                                    )

                                preferences.edit {
                                    remove("está ativo")
                                    remove("is_logged_in")
                                    remove("email_do_utilizador")
                                }

                                mensagemDeEliminarConta = false

                                navController.navigate("login") {
                                    popUpTo(0) {
                                        inclusive = true
                                    }
                                    launchSingleTop = true
                                }
                            } catch (e: Exception) {
                                mensagem =
                                    "Não foi possível eliminar a conta. Verifica a ligação e tenta novamente."
                            } finally {
                                isLoading = false
                            }
                        }
                    }
                ) {
                    Text(
                        text = if (isLoading) "A eliminar..." else "Eliminar conta",
                        color = Color(0xFFD32F2F)
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        mensagemDeEliminarConta = false
                    },
                    enabled = !isLoading
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
fun ProfileMenuOption(
    icon: ImageVector,
    title: String,
    tint: Color = MaterialTheme.colorScheme.primary,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )

            Text(
                text = title,
                fontFamily = JakartaSans,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = textColor
            )
        }

        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = textColor.copy(alpha = 0.5f),
            modifier = Modifier.size(20.dp)
        )
    }
}
