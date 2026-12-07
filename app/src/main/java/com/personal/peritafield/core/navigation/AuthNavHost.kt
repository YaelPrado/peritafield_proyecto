package com.personal.peritafield.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.personal.peritafield.features.auth.presentation.screens.LoginScreen
import com.personal.peritafield.features.auth.presentation.screens.RegisterScreen
import com.personal.peritafield.features.contact.presentation.screens.ContactScreen

/** Pantallas sin sesión: Login, Registro (crear equipo / unirme con código) y Contacto. */
@Composable
fun AuthNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = Screen.Login.route, modifier = modifier) {
        composable(Screen.Login.route) {
            LoginScreen(
                onRegister = { navController.navigate(Screen.Register.route) },
                onContact = { navController.navigate(Screen.Contact.route) },
            )
        }
        composable(Screen.Register.route) {
            RegisterScreen(
                onBack = { navController.popBackStack() },
                onContact = { navController.navigate(Screen.Contact.route) },
            )
        }
        composable(Screen.Contact.route) {
            ContactScreen(onBack = { navController.popBackStack() })
        }
    }
}
