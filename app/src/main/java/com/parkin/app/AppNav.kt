
package com.parkin.app

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

import com.parkin.app.data.supabase
import com.parkin.app.ui.HomeScreen
import com.parkin.app.ui.admin.AdminScreen
import com.parkin.app.ui.auth.LoginScreen
import com.parkin.app.ui.auth.RegisterScreen
import com.parkin.app.ui.auth.SplashScreen
import com.parkin.app.ui.nfcEntry.NFCScreen
import com.parkin.app.ui.nfcEntry.CardScreen
import com.parkin.app.ui.vehicles.AddVehicleScreen
import com.parkin.app.ui.vehicles.CarsListScreen
import com.parkin.app.ui.mainPageResorces.NotificationsScreen
import com.parkin.app.ui.mainPageResorces.PaymentScreen
import com.parkin.app.ui.mainPageResorces.ProfileScreen
import com.parkin.app.ui.Parks.ParkDetailsScreen
import com.parkin.app.ui.Parks.ParksScreen
import com.parkin.app.ui.admin.AdminParksScreen
import com.parkin.app.ui.admin.UserGestion
import com.parkin.app.ui.theme.JakartaSans
import io.github.jan.supabase.auth.*
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive

private suspend fun getUserDestination(
    defaultDestination: String
): String {
    return try {
        val user = supabase.auth.currentUserOrNull()
            ?: return "login"

        val profile = supabase
            .from("users")
            .select {
                filter {
                    eq("id", user.id)
                }
            }
            .decodeSingle<JsonObject>()

        val role = profile["role"]?.jsonPrimitive?.content

        if (role == "admin") {
            "admin"
        } else {
            defaultDestination
        }

    } catch (e: Exception) {
        defaultDestination
    }
}

@Composable
fun AppNavigation(
    isDarkTheme: Boolean,
    onThemeChange: (Boolean) -> Unit
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()

    var startDestination by remember {
        mutableStateOf<String?>(null)
    }

    LaunchedEffect(Unit) {
        try {
            supabase.auth.awaitInitialization()

            startDestination = if (
                supabase.auth.currentSessionOrNull() != null
            ) {
                getUserDestination("home")
            } else {
                "login"
            }

        } catch (e: Exception) {
            startDestination = "login"
        }
    }

    if (startDestination == null) {
        SplashScreen()
        return
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        bottomBar = {

            if (currentRoute in listOf("home", "parks", "profile")) {

                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.primary,
                    tonalElevation = 0.dp
                ) {


                    NavigationBarItem(
                        selected = currentRoute == "home",
                        onClick = {
                            navController.navigate("home") {
                                launchSingleTop = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Home,
                                contentDescription = "Início"
                            )
                        },
                        label = {
                            Text(
                                text = "Início",
                                fontFamily = JakartaSans,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                            unselectedTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                        )
                    )


                    NavigationBarItem(
                        selected = currentRoute == "parks",
                        onClick = {
                            navController.navigate("parks") {
                                launchSingleTop = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.LocalParking,
                                contentDescription = "Parques"
                            )
                        },
                        label = {
                            Text(
                                text = "Parques",
                                fontFamily = JakartaSans,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                            unselectedTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                        )
                    )

                    NavigationBarItem(
                        selected = currentRoute == "profile",
                        onClick = {
                            navController.navigate("profile") {
                                launchSingleTop = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Perfil"
                            )
                        },
                        label = {
                            Text(
                                text = "Perfil",
                                fontFamily = JakartaSans,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                            unselectedTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->

        NavHost(
            navController = navController,
            startDestination = startDestination!!,
            modifier = Modifier.padding(innerPadding)
        ) {


            composable("login") {
                LoginScreen(
                    onNavigateToHome = {
                        scope.launch {
                            val destination = getUserDestination("cars_list")

                            navController.navigate(destination) {
                                popUpTo("login") {
                                    inclusive = true
                                }
                                launchSingleTop = true
                            }
                        }
                    },
                    onNavigateToRegister = {
                        navController.navigate("register")
                    }
                )
            }


            composable("register") {
                RegisterScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onNavigateToHome = {
                        navController.navigate("cars_list") {
                            popUpTo("login") {
                                inclusive = true
                            }
                            launchSingleTop = true
                        }
                    },
                    onNavigateToRegister = {
                        navController.navigate("register")
                    }
                )
            }

            composable("admin") {
                AdminScreen(
                    onUsersClick = {
                        navController.navigate("admin/users")
                    },
                    onParksClick = {
                        navController.navigate("admin/parks")
                    },
                    onLogoutClick = {
                        scope.launch {
                            supabase.auth.signOut()

                            navController.navigate("login") {
                                popUpTo("admin") {
                                    inclusive = true
                                }
                                launchSingleTop = true
                            }
                        }
                    }
                )
            }

            composable("admin/parks") {
                AdminParksScreen(
                    onBackClick = {
                        navController.popBackStack()
                    }
                )
            }

            composable("admin/users") {
                UserGestion(
                    navController = navController,
                    onBackClick = {
                        navController.popBackStack()
                    }
                )
            }

            composable("home") {
                HomeScreen(
                    navController = navController
                )
            }


            composable("home") {
                HomeScreen(
                    navController = navController
                )
            }

            composable("nfc") {
                NFCScreen(
                    navController = navController
                )
            }

            composable("card") {
                CardScreen(
                    navController = navController,
                    onNavigateToLogin = {
                        navController.navigate("login") {
                            popUpTo("card") {
                                inclusive = true
                            }
                        }
                    }
                )
            }


            composable("profile") {
                ProfileScreen(
                    navController = navController,
                    isDarkTheme = isDarkTheme,
                    onThemeChange = onThemeChange
                )
            }

            composable("payment") {
                PaymentScreen(
                    navController = navController
                )
            }


            composable("parks") {
                ParksScreen(
                    navController = navController,
                    isDarkTheme = isDarkTheme
                )
            }


            composable("park/{parkId}") { backStackEntry ->

                val parkId =
                    backStackEntry.arguments?.getString("parkId") ?: ""

                ParkDetailsScreen(
                    navController = navController,
                    parkId = parkId
                )
            }


            composable("cars_list") {
                CarsListScreen(
                    navController = navController
                )
            }


            composable("add_vehicle") {
                AddVehicleScreen(
                    navController = navController
                )
            }


            composable("notifications") {
                NotificationsScreen(
                    navController = navController
                )
            }
        }
    }
}
