    package com.parkin.app.ui.auth


    import androidx.compose.ui.text.style.TextAlign
    import android.content.Context
    import androidx.compose.animation.AnimatedVisibility
    import androidx.compose.foundation.Image
    import androidx.compose.foundation.background
    import androidx.compose.foundation.border
    import androidx.compose.foundation.clickable
    import androidx.compose.foundation.layout.*
    import androidx.compose.foundation.rememberScrollState
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.foundation.verticalScroll
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.filled.Visibility
    import androidx.compose.material.icons.filled.VisibilityOff
    import androidx.compose.material3.*
    import androidx.compose.runtime.*
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.draw.clip
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.platform.LocalContext
    import androidx.compose.ui.res.painterResource
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.text.input.PasswordVisualTransformation
    import androidx.compose.ui.text.input.VisualTransformation
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.unit.sp
    import androidx.credentials.CredentialManager
    import androidx.credentials.GetCredentialRequest
    import androidx.credentials.exceptions.GetCredentialException
    import com.google.android.libraries.identity.googleid.GetGoogleIdOption
    import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
    import com.parkin.app.R
    import com.parkin.app.data.supabase
    import com.parkin.app.ui.theme.JakartaSans
    import com.parkin.app.ui.theme.LightBg
    import io.github.jan.supabase.auth.auth
    import io.github.jan.supabase.auth.providers.Google
    import io.github.jan.supabase.auth.providers.builtin.Email
    import io.github.jan.supabase.auth.providers.builtin.IDToken
    import kotlinx.coroutines.delay
    import kotlinx.coroutines.launch
    import kotlinx.serialization.json.buildJsonObject
    import kotlinx.serialization.json.put
    import java.security.MessageDigest
    import java.util.UUID

    private const val GOOGLE_WEB_CLIENT_ID =
        "406521318774-ambfk1lvv6cc61schu9cgi9pt2avsoar.apps.googleusercontent.com"

    private val ParkInBlue = Color(0xFF4169E1)
    private val ParkInDarkBlue = Color(0xFF1D52BA)
    private val TextDark = Color(0xFF172033)
    private val TextGray = Color(0xFF718096)
    private val FieldBackground = Color(0xFFF8FAFC)

    @Suppress("UNUSED_PARAMETER")
    @Composable
    fun LoginScreen(
        onNavigateToHome: () -> Unit,
        onNavigateToRegister: () -> Unit,
    ) {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()

        val credentialManager = remember {
            CredentialManager.create(context)
        }

        var isRegisterMode by remember { mutableStateOf(false) }

        var firstName by remember { mutableStateOf("") }
        var lastName by remember { mutableStateOf("") }
        var emailInput by remember { mutableStateOf("") }
        var passwordInput by remember { mutableStateOf("") }
        var passwordConfirmation by remember { mutableStateOf("") }

        var passwordVisible by remember { mutableStateOf(false) }
        var confirmationVisible by remember { mutableStateOf(false) }

        var mensagem by remember { mutableStateOf("") }
        var isLoading by remember { mutableStateOf(false) }

        LaunchedEffect(Unit) {
            val user = supabase.auth.currentUserOrNull()

            if (user != null) {
                if (user.emailConfirmedAt != null) {
                    onNavigateToHome()
                } else {
                    mensagem = "Por favor, confirma o teu e-mail antes de entrar."
                }
            }
        }

        val fieldColors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ParkInBlue,
            unfocusedBorderColor = Color(0xFFE2E8F0),
            focusedTextColor = TextDark,
            unfocusedTextColor = TextDark,
            focusedLabelColor = ParkInBlue,
            unfocusedLabelColor = TextGray,
            cursorColor = ParkInBlue,
            focusedContainerColor = Color.White,
            unfocusedContainerColor = FieldBackground
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(LightBg)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(36.dp))

            Image(
                painter = painterResource(id = R.drawable.parkin_logo_f),
                contentDescription = "ParkIn",
                modifier = Modifier.size(82.dp)
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "ParkIn",
                fontSize = 29.sp,
                fontFamily = JakartaSans,
                fontWeight = FontWeight.Bold,
                color = ParkInDarkBlue,
                letterSpacing = 0.5.sp
            )

            Spacer(modifier = Modifier.height(5.dp))

            Text(
                text = "Chegue. Estacione. Saia.",
                fontSize = 13.sp,
                fontFamily = JakartaSans,
                color = TextGray
            )

            Spacer(modifier = Modifier.height(30.dp))

            // Seletor entre início de sessão e registo
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFE9EEF8))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(
                            if (!isRegisterMode) Color.White
                            else Color.Transparent
                        )
                        .clickable(enabled = !isLoading) {
                            isRegisterMode = false
                            mensagem = ""
                        }
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Iniciar sessão",
                        fontSize = 13.sp,
                        fontFamily = JakartaSans,
                        fontWeight = if (!isRegisterMode) {
                            FontWeight.Bold
                        } else {
                            FontWeight.Medium
                        },
                        color = if (!isRegisterMode) ParkInDarkBlue else TextGray
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(
                            if (isRegisterMode) Color.White
                            else Color.Transparent
                        )
                        .clickable(enabled = !isLoading) {
                            isRegisterMode = true
                            mensagem = ""
                        }
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Registar",
                        fontSize = 13.sp,
                        fontFamily = JakartaSans,
                        fontWeight = if (isRegisterMode) {
                            FontWeight.Bold
                        } else {
                            FontWeight.Medium
                        },
                        color = if (isRegisterMode) ParkInDarkBlue else TextGray
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Cartão principal
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White)
                    .border(
                        width = 1.dp,
                        color = Color(0xFFE8EDF5),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (isRegisterMode) {
                        "Cria a tua conta"
                    } else {
                        "Bem-vindo de volta"
                    },
                    fontSize = 21.sp,
                    fontFamily = JakartaSans,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )

                Spacer(modifier = Modifier.height(6.dp))


                Spacer(modifier = Modifier.height(24.dp))

                AnimatedVisibility(visible = isRegisterMode) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = firstName,
                                onValueChange = { firstName = it },
                                label = { Text("Nome") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = fieldColors
                            )

                            OutlinedTextField(
                                value = lastName,
                                onValueChange = { lastName = it },
                                label = { Text("Apelido") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = fieldColors
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                    }
                }

                OutlinedTextField(
                    value = emailInput,
                    onValueChange = { emailInput = it },
                    label = { Text("Email") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors
                )

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = passwordInput,
                    onValueChange = { passwordInput = it },
                    label = { Text("Palavra-passe") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    visualTransformation = if (passwordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                passwordVisible = !passwordVisible
                            }
                        ) {
                            Icon(
                                imageVector = if (passwordVisible) {
                                    Icons.Default.Visibility
                                } else {
                                    Icons.Default.VisibilityOff
                                },
                                contentDescription = "Mostrar palavra-passe",
                                tint = TextGray
                            )
                        }
                    },
                    colors = fieldColors
                )

                AnimatedVisibility(visible = !isRegisterMode) {
                    Text(
                        text = "Esqueceste-te da palavra-passe?",
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isLoading) {
                                mensagem = ""

                                if (emailInput.isBlank()) {
                                    mensagem = "Introduz primeiro o teu email."
                                    return@clickable
                                }

                                isLoading = true

                                scope.launch {
                                    try {
                                        supabase.auth.resetPasswordForEmail(
                                            email = emailInput.trim(),
                                            redirectUrl = "parkin://reset-password"
                                        )

                                        mensagem =
                                            "Se o endereço estiver registado, receberás um email para recuperar a palavra-passe."

                                    } catch (e: Exception) {
                                        mensagem =
                                            "Não foi possível enviar o email. Tenta novamente."
                                    } finally {
                                        isLoading = false
                                    }
                                }
                            }
                            .padding(top = 10.dp),
                        textAlign = TextAlign.End,
                        fontSize = 12.sp,
                        fontFamily = JakartaSans,
                        fontWeight = FontWeight.SemiBold,
                        color = ParkInBlue
                    )

                }


                AnimatedVisibility(visible = isRegisterMode) {
                    Column {
                        Spacer(modifier = Modifier.height(14.dp))

                        OutlinedTextField(
                            value = passwordConfirmation,
                            onValueChange = { passwordConfirmation = it },
                            label = { Text("Confirmar palavra-passe") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            visualTransformation = if (confirmationVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        confirmationVisible = !confirmationVisible
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (confirmationVisible) {
                                            Icons.Default.Visibility
                                        } else {
                                            Icons.Default.VisibilityOff
                                        },
                                        contentDescription = "Mostrar confirmação",
                                        tint = TextGray
                                    )
                                }
                            },
                            colors = fieldColors
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Button(
                    onClick = {
                        mensagem = ""

                        if (isRegisterMode) {
                            if (
                                firstName.isBlank() ||
                                lastName.isBlank() ||
                                emailInput.isBlank() ||
                                passwordInput.isBlank() ||
                                passwordConfirmation.isBlank()
                            ) {
                                mensagem = "Preenche todos os campos."
                                return@Button
                            }

                            if (passwordInput != passwordConfirmation) {
                                mensagem = "As palavras-passe não coincidem."
                                return@Button
                            }

                            isLoading = true

                            scope.launch {
                                try {
                                    supabase.auth.signUpWith(Email) {
                                        email = emailInput.trim()
                                        password = passwordInput
                                        data = buildJsonObject {
                                            put("first_name", firstName.trim())
                                            put("last_name", lastName.trim())
                                        }
                                    }

                                    mensagem = "Registo efetuado! Verifica o teu email."
                                    isRegisterMode = false
                                    passwordInput = ""
                                    passwordConfirmation = ""

                                } catch (e: Exception) {
                                    mensagem = "Erro no registo: ${
                                        e.localizedMessage ?: "Tenta novamente."
                                    }"
                                } finally {
                                    isLoading = false
                                }
                            }
                        } else {
                            if (
                                emailInput.isBlank() ||
                                passwordInput.isBlank()
                            ) {
                                mensagem = "Preenche o email e a palavra-passe."
                                return@Button
                            }

                            isLoading = true

                            scope.launch {
                                try {
                                    supabase.auth.signInWith(Email) {
                                        email = emailInput.trim()
                                        password = passwordInput
                                    }

                                    val sharedPref = context.getSharedPreferences(
                                        "preferences",
                                        Context.MODE_PRIVATE
                                    )

                                    sharedPref.edit().apply {
                                        putBoolean("is_logged_in", true)
                                        putString("user_email", emailInput.trim())
                                        apply()
                                    }

                                    onNavigateToHome()

                                } catch (e: Exception) {
                                    mensagem = "Verifique o seu email."
                                } finally {
                                    isLoading = false
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(13.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ParkInBlue
                    ),
                    enabled = !isLoading
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(23.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = if (isRegisterMode) "Criar conta" else "Entrar",
                            fontFamily = JakartaSans,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }

                if (mensagem.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = mensagem,
                        color = if (
                            mensagem.startsWith("Registo") ||
                            mensagem.startsWith("Se o endereço")
                        ) {
                            Color(0xFF16834A)
                        } else {
                            Color(0xFFD14343)
                        },
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = Color(0xFFE2E8F0)
                    )

                    Text(
                        text = "  OU  ",
                        color = TextGray,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )

                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = Color(0xFFE2E8F0)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                OutlinedButton   (
                    onClick = {
                        if (isLoading) return@OutlinedButton

                        isLoading = true
                        mensagem = ""

                        scope.launch {
                            try {
                                val rawNonce = UUID.randomUUID().toString()

                                val digest = MessageDigest
                                    .getInstance("SHA-256")
                                    .digest(rawNonce.toByteArray())

                                val hashedNonce = digest.joinToString("") {
                                    "%02x".format(it)
                                }

                                val googleIdOption =
                                    GetGoogleIdOption.Builder()
                                        .setFilterByAuthorizedAccounts(false)
                                        .setServerClientId(GOOGLE_WEB_CLIENT_ID)
                                        .setNonce(hashedNonce)
                                        .build()

                                val request = GetCredentialRequest.Builder()
                                    .addCredentialOption(googleIdOption)
                                    .build()

                                val result = credentialManager.getCredential(
                                    context = context,
                                    request = request
                                )

                                val googleCredential =
                                    GoogleIdTokenCredential.createFrom(
                                        result.credential.data
                                    )

                                supabase.auth.signInWith(IDToken) {
                                    idToken = googleCredential.idToken
                                    provider = Google
                                    nonce = rawNonce
                                }

                                val sharedPref = context.getSharedPreferences(
                                    "preferences",
                                    Context.MODE_PRIVATE
                                )

                                sharedPref.edit().apply {
                                    putBoolean("is_logged_in", true)
                                    putString(
                                        "user_email",
                                        supabase.auth.currentUserOrNull()?.email
                                    )
                                    apply()
                                }

                                onNavigateToHome()

                            } catch (e: GetCredentialException) {
                                mensagem =
                                    "Não foi possível selecionar a conta Google. " +
                                            (e.message ?: "")
                            } catch (e: Exception) {
                                mensagem =
                                    "Erro no login Google: " +
                                            (e.message ?: "Erro desconhecido.")
                            } finally {
                                isLoading = false
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(13.dp),
                    enabled = !isLoading,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = TextDark
                    )
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.google),
                        contentDescription = "Google",
                        modifier = Modifier.size(21.dp)
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = "Continuar com Google",
                        fontFamily = JakartaSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))


            Spacer(modifier = Modifier.height(24.dp))
        }
    }
