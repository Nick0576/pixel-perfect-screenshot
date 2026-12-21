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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.lovecontinuation.app.data.AppRepository
import com.lovecontinuation.app.data.Post
import com.lovecontinuation.app.data.Profile
import com.lovecontinuation.app.ui.components.Avatar
import com.lovecontinuation.app.ui.components.EmptyState
import com.lovecontinuation.app.ui.components.LoadingState
import kotlinx.coroutines.launch

@Composable
fun ExploreScreen(navController: NavController, repo: AppRepository) {
    var query by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf(0) }
    var users by remember { mutableStateOf<List<Profile>>(emptyList()) }
    var posts by remember { mutableStateOf<List<Post>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun search() {
        if (query.isBlank()) return
        loading = true
        scope.launch {
            if (tab == 0) users = repo.searchUsers(query)
            else posts = repo.searchPosts(query)
            loading = false
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Search") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            singleLine = true
        )
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Users") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Posts") })
        }
        Spacer(modifier = Modifier.height(8.dp))
        if (loading) {
            LoadingState()
        } else if (query.isBlank()) {
            EmptyState("Search for users or posts")
        } else if (tab == 0 && users.isEmpty()) {
            EmptyState("No users found")
        } else if (tab == 1 && posts.isEmpty()) {
            EmptyState("No posts found")
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                if (tab == 0) {
                    items(users, key = { it.id }) { user ->
                        UserRow(user) { navController.navigate("user/${user.id}") }
                    }
                } else {
                    items(posts, key = { it.id ?: it.created_at }) { post ->
                        PostCard(post, repo,
                            onAuthorClick = { navController.navigate("user/${post.user_id}") },
                            onPostClick = { navController.navigate("post/${post.id}") },
                            onLikeChanged = {})
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
fun UserRow(user: Profile, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Avatar(user.avatar_url, user.display_name, 44)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    user.display_name.takeIf { it.isNotBlank() } ?: user.username,
                    fontWeight = FontWeight.SemiBold
                )
                Text("@${user.username}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
