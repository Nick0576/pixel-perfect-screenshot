package com.lovecontinuation.app.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(navController: NavController, repo: AppRepository) {
    var profile by remember { mutableStateOf<Profile?>(null) }
    var posts by remember { mutableStateOf<List<Post>>(emptyList()) }
    var followers by remember { mutableStateOf(0) }
    var following by remember { mutableStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    fun load() {
        loading = true
        scope.launch {
            val me = repo.currentUserId()
            if (me != null) {
                profile = repo.getProfile(me)
                posts = repo.getUserPosts(me)
                followers = repo.getFollowers(me).size
                following = repo.getFollowing(me).size
            }
            loading = false
        }
    }

    androidx.compose.runtime.LaunchedEffect(Unit) { load() }

    if (loading) {
        LoadingState()
        return
    }
    val p = profile
    if (p == null) {
        EmptyState("Profile not found")
        return
    }

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Avatar(p.avatar_url, p.display_name, 80)
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.display_name.takeIf { it.isNotBlank() } ?: p.username, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text("@${p.username}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { navController.navigate("settings") }) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (p.bio.isNotBlank()) {
                    Text(p.bio, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Column {
                        Text("${posts.size}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text("Posts", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                    Column {
                        Text("$followers", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text("Followers", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                    Column {
                        Text("$following", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text("Following", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row {
                    AssistChip(
                        onClick = { /* edit profile */ },
                        label = { Text("Edit Profile") },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    AssistChip(
                        onClick = {
                            scope.launch {
                                repo.signOut()
                                navController.navigate("auth") { popUpTo(0) { inclusive = true } }
                            }
                        },
                        label = { Text("Logout") },
                        leadingIcon = { Icon(Icons.Default.ExitToApp, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
            }
        }
        if (posts.isEmpty()) {
            item { EmptyState("You haven't posted anything yet.") }
        } else {
            items(posts, key = { it.id ?: it.created_at }) { post ->
                PostCard(
                    post = post,
                    repo = repo,
                    onAuthorClick = {},
                    onPostClick = { navController.navigate("post/${post.id}") },
                    onLikeChanged = { load() }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileScreen(navController: NavController, repo: AppRepository, userId: String) {
    var profile by remember { mutableStateOf<Profile?>(null) }
    var posts by remember { mutableStateOf<List<Post>>(emptyList()) }
    var isFollowing by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var myId by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun load() {
        loading = true
        scope.launch {
            profile = repo.getProfile(userId)
            posts = repo.getUserPosts(userId)
            val me = repo.currentUserId()
            myId = me
            isFollowing = me != null && repo.isFollowing(me, userId)
            loading = false
        }
    }

    androidx.compose.runtime.LaunchedEffect(Unit) { load() }

    if (loading) { LoadingState(); return }
    val p = profile ?: run { EmptyState("User not found"); return }

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(p.avatar_url, p.display_name, 80)
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.display_name.takeIf { it.isNotBlank() } ?: p.username, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text("@${p.username}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (p.bio.isNotBlank()) {
                    Text(p.bio)
                    Spacer(modifier = Modifier.height(8.dp))
                }
                if (myId != userId) {
                    Button(onClick = {
                        scope.launch {
                            if (isFollowing) repo.unfollow(userId) else repo.follow(userId)
                            isFollowing = !isFollowing
                        }
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (isFollowing) "Unfollow" else "Follow")
                    }
                }
            }
        }
        if (posts.isEmpty()) {
            item { EmptyState("No posts yet.") }
        } else {
            items(posts, key = { it.id ?: it.created_at }) { post ->
                PostCard(post, repo, onAuthorClick = {}, onPostClick = { navController.navigate("post/${post.id}") }, onLikeChanged = {})
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
