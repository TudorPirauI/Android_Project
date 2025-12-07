package com.example.nasaexplorer.ui.navigation

sealed class Screen(val route: String) {
    object Welcome : Screen("welcome")
    object Home : Screen("home")
    object Detail : Screen("detail/{date}") {
        fun createRoute(date: String) = "detail/$date"
    }
    object Favorites : Screen("favorites")
}

