package com.example.nasaexplorer

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.nasaexplorer.ui.MainViewModel
import com.example.nasaexplorer.ui.navigation.Screen
import com.example.nasaexplorer.ui.screens.DetailScreen
import com.example.nasaexplorer.ui.screens.FavoritesScreen
import com.example.nasaexplorer.ui.screens.HomeScreen
import com.example.nasaexplorer.ui.screens.WelcomeScreen
import com.example.nasaexplorer.ui.theme.NasaExplorerTheme
import dagger.hilt.android.AndroidEntryPoint

// Această anotare este CRITICĂ. Fără ea, aplicația dă crash la pornire.
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    // Register for notification permission result (Android 13+)
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        // Handle permission result (optional logging)
        if (isGranted) {
            // Permission granted
        } else {
            // Permission denied
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Request notification permission for Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        setContent {
            NasaExplorerApp()
        }
    }
}

@Composable
fun NasaExplorerApp() {
    // Theme state management
    val systemInDarkTheme = isSystemInDarkTheme()
    val isDarkTheme = remember { mutableStateOf(systemInDarkTheme) }

    val navController = rememberNavController()
    // Folosim un singur ViewModel partajat între toate ecranele
    val viewModel: MainViewModel = hiltViewModel()

    NasaExplorerTheme(darkTheme = isDarkTheme.value) {
        NavHost(
            navController = navController,
            startDestination = Screen.Welcome.route
        ) {
            // Ecranul de bun venit (Welcome)
            composable(
                route = Screen.Welcome.route,
                exitTransition = {
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Left,
                        animationSpec = tween(300)
                    )
                }
            ) {
                WelcomeScreen(
                    onStartClick = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Welcome.route) { inclusive = true }
                        }
                    }
                )
            }

            // Ecranul principal (Home)
            composable(
                route = Screen.Home.route,
                enterTransition = {
                    // Slide in from Right (when navigating forward)
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Left,
                        animationSpec = tween(300)
                    )
                },
                exitTransition = {
                    // Slide out to Left (when navigating forward to another screen)
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Left,
                        animationSpec = tween(300)
                    )
                },
                popEnterTransition = {
                    // Slide in from Left (when returning via back button)
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Right,
                        animationSpec = tween(300)
                    )
                },
                popExitTransition = {
                    // Slide out to Right (when another screen is popped)
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Right,
                        animationSpec = tween(300)
                    )
                }
            ) {
                HomeScreen(
                    viewModel = viewModel,
                    isDarkTheme = isDarkTheme.value,
                    onThemeToggle = { isDarkTheme.value = !isDarkTheme.value },
                    onApodClick = { apod ->
                        // Navigăm la ecranul de detalii când se dă click pe un item
                        navController.navigate(Screen.Detail.createRoute(apod.date))
                    },
                    onNavigateToFavorites = {
                        // Navigăm la ecranul de favorite
                        navController.navigate(Screen.Favorites.route)
                    }
                )
            }

            // Ecranul de detalii (Detail)
            composable(
                route = Screen.Detail.route,
                arguments = listOf(
                    navArgument("date") { type = NavType.StringType }
                ),
                enterTransition = {
                    // Slide in from Right (when navigating forward)
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Left,
                        animationSpec = tween(300)
                    )
                },
                exitTransition = {
                    // Slide out to Left (when navigating forward to another screen)
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Left,
                        animationSpec = tween(300)
                    )
                },
                popEnterTransition = {
                    // Slide in from Left (when returning via back button)
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Right,
                        animationSpec = tween(300)
                    )
                },
                popExitTransition = {
                    // Slide out to Right (when popping back)
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Right,
                        animationSpec = tween(300)
                    )
                }
            ) { backStackEntry ->
                val date = backStackEntry.arguments?.getString("date") ?: ""
                DetailScreen(
                    date = date,
                    viewModel = viewModel,
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            // Ecranul de favorite (Favorites)
            composable(
                route = Screen.Favorites.route,
                enterTransition = {
                    // Slide in from Right (when navigating forward)
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Left,
                        animationSpec = tween(300)
                    )
                },
                exitTransition = {
                    // Slide out to Left (when navigating forward to another screen)
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Left,
                        animationSpec = tween(300)
                    )
                },
                popEnterTransition = {
                    // Slide in from Left (when returning via back button)
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Right,
                        animationSpec = tween(300)
                    )
                },
                popExitTransition = {
                    // Slide out to Right (when popping back)
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Right,
                        animationSpec = tween(300)
                    )
                }
            ) {
                FavoritesScreen(
                    viewModel = viewModel,
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onApodClick = { apod ->
                        // Navigăm la detalii și când se dă click din favorite
                        navController.navigate(Screen.Detail.createRoute(apod.date))
                    }
                )
            }
        }
    }
}