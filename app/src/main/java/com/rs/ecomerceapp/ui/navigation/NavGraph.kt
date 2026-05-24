package com.rs.ecomerceapp.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.rs.ecomerceapp.ui.screens.*

sealed class Screen(val route: String) {
    data object Listings : Screen("listings")
    data object Favorites : Screen("favorites")
    data object CreateListing : Screen("create_listing")
    data object ListingDetail : Screen("listing/{listingId}") {
        fun withId(id: String) = "listing/$id"
    }
    data object EditListing : Screen("edit_listing/{listingId}") {
        fun withId(id: String) = "edit_listing/$id"
    }
}

@Composable
fun MarketplaceNavGraph(
    navController: NavHostController = rememberNavController()
) {
    NavHost(navController = navController, startDestination = Screen.Listings.route) {
        composable(Screen.Listings.route) {
            ListingsScreen(
                onNavigateToDetail = { navController.navigate(Screen.ListingDetail.withId(it)) },
                onNavigateToFavorites = { navController.navigate(Screen.Favorites.route) },
                onNavigateToCreate = { navController.navigate(Screen.CreateListing.route) }
            )
        }
        composable(Screen.Favorites.route) {
            FavoritesScreen(
                onBack = { navController.popBackStack() },
                onNavigateToDetail = { navController.navigate(Screen.ListingDetail.withId(it)) }
            )
        }
        composable(Screen.CreateListing.route) {
            CreateListingScreen(onBack = { navController.popBackStack() })
        }
        composable(
            route = Screen.ListingDetail.route,
            arguments = listOf(navArgument("listingId") { type = NavType.StringType })
        ) {
            ListingDetailScreen(
                onBack = { navController.popBackStack() },
                onNavigateToEdit = { navController.navigate(Screen.EditListing.withId(it)) }
            )
        }
        composable(
            route = Screen.EditListing.route,
            arguments = listOf(navArgument("listingId") { type = NavType.StringType })
        ) {
            EditListingScreen(onBack = { navController.popBackStack() })
        }
    }
}
