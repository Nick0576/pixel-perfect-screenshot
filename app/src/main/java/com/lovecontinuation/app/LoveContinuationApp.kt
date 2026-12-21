package com.lovecontinuation.app

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AddCircle
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.lovecontinuation.app.data.AppRepository
import com.lovecontinuation.app.data.SupabaseClientHolder
import com.lovecontinuation.app.screens.AuthScreen
import com.lovecontinuation.app.screens.CreatePostScreen
import com.lovecontinuation.app.screens.DailyPromptsScreen
import com.lovecontinuation.app.screens.DiscoverScreen
import com.lovecontinuation.app.screens.ExploreScreen
import com.lovecontinuation.app.screens.FeedScreen
import com.lovecontinuation.app.screens.HomeDashboardScreen
import com.lovecontinuation.app.screens.JournalScreen
import com.lovecontinuation.app.screens.LoveJourneyScreen
import com.lovecontinuation.app.screens.LoveModeScreen
import com.lovecontinuation.app.screens.LoveProtestsScreen
import com.lovecontinuation.app.screens.LoveRecoveryScreen
import com.lovecontinuation.app.screens.LoveStoriesScreen
import com.lovecontinuation.app.screens.MessagesScreen
import com.lovecontinuation.app.screens.NotificationScreen
import com.lovecontinuation.app.screens.PostDetailScreen
import com.lovecontinuation.app.screens.ProfileScreen
import com.lovecontinuation.app.screens.SettingsScreen
import com.lovecontinuation.app.screens.UserProfileScreen

sealed class Screen(val route: String, val title: String) {
    data object Home : Screen("home", "Home")
    data object Discover : Screen("discover", "Discover")
    data object Create : Screen("create", "Create")
    data object Journey : Screen("journey", "Love Journey")
    data object Profile : Screen("profile", "Profile")
}

val bottomNavItems = listOf(
    Screen.Home,
    Screen.Discover,
    Screen.Create,
    Screen.Journey,
    Screen.Profile
)

@Composable
fun LoveContinuationApp() {
    val navController = rememberNavController()
    val repository = AppRepository(SupabaseClientHolder.client)
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val showBottomBar = bottomNavItems.any { it.route == currentDestination?.route }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomNavItems.forEach { screen ->
                        val selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true
                        NavigationBarItem(
                            icon = {
                                val icon = when (screen) {
                                    Screen.Home -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                                    Screen.Discover -> if (selected) Icons.Filled.Explore else Icons.Outlined.Explore
                                    Screen.Create -> if (selected) Icons.Filled.AddCircle else Icons.Outlined.AddCircle
                                    Screen.Journey -> if (selected) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder
                                    Screen.Profile -> if (selected) Icons.Filled.Person else Icons.Outlined.Person
                                }
                                Icon(icon, contentDescription = screen.title)
                            },
                            label = { Text(screen.title) },
                            selected = selected,
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "auth",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("auth") { AuthScreen(navController, repository) }

            // Bottom navigation destinations
            composable(Screen.Home.route) { HomeDashboardScreen(navController, repository) }
            composable(Screen.Discover.route) { DiscoverScreen(navController, repository) }
            composable(Screen.Create.route) { CreatePostScreen(navController, repository) }
            composable(Screen.Journey.route) { LoveJourneyScreen(navController, repository) }
            composable(Screen.Profile.route) { ProfileScreen(navController, repository) }

            // Love Continuation features
            composable("journal") { JournalScreen(navController, repository) }
            composable("prompts") { DailyPromptsScreen(navController, repository) }
            composable("recovery") { LoveRecoveryScreen(navController, repository) }

            // Community & existing Postly-based functionality
            composable("feed") { FeedScreen(navController, repository) }
            composable("search") { ExploreScreen(navController, repository) }
            composable("stories") { LoveStoriesScreen(navController, repository) }
            composable("protests") { LoveProtestsScreen(navController, repository) }
            composable("messages") { MessagesScreen(navController, repository) }
            composable("lovemode") { LoveModeScreen(navController, repository) }
            composable("settings") { SettingsScreen(navController, repository) }
            composable("notifications") { NotificationScreen(navController, repository) }
            composable("post/{postId}") { backStack ->
                val postId = backStack.arguments?.getString("postId") ?: return@composable
                PostDetailScreen(navController, repository, postId)
            }
            composable("user/{userId}") { backStack ->
                val userId = backStack.arguments?.getString("userId") ?: return@composable
                UserProfileScreen(navController, repository, userId)
            }
        }
    }
}
