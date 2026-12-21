package com.lovecontinuation.app.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.lovecontinuation.app.data.AppRepository

@Composable
fun DiscoverScreen(navController: NavController, repo: AppRepository) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("Discover", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(4.dp))
        Text("Explore the community and the tools that support your journey.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(16.dp))

        DiscoverCard(
            icon = Icons.Default.Groups,
            title = "Community Feed",
            subtitle = "Read public stories, encouragement, and experiences from the community."
        ) { navController.navigate("feed") }

        DiscoverCard(
            icon = Icons.Default.Search,
            title = "Search",
            subtitle = "Find people and posts by keyword."
        ) { navController.navigate("search") }

        DiscoverCard(
            icon = Icons.Default.MenuBook,
            title = "Love Stories",
            subtitle = "Long-form stories of love, loss, and growth."
        ) { navController.navigate("stories") }

        DiscoverCard(
            icon = Icons.Default.VolunteerActivism,
            title = "Love Protests",
            subtitle = "Share your voice and support others, anonymously if you prefer."
        ) { navController.navigate("protests") }

        DiscoverCard(
            icon = Icons.Default.Favorite,
            title = "Love Mode",
            subtitle = "Answer 20 quick questions and see how you match with mutual follows."
        ) { navController.navigate("lovemode") }

        DiscoverCard(
            icon = Icons.Default.ChatBubbleOutline,
            title = "Messages",
            subtitle = "Private conversations with people you connect with."
        ) { navController.navigate("messages") }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun DiscoverCard(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
            Spacer(modifier = Modifier.size(14.dp))
            Column {
                Text(title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
