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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.lovecontinuation.app.data.AppRepository
import com.lovecontinuation.app.data.Post
import com.lovecontinuation.app.ui.components.Avatar
import kotlinx.coroutines.launch

@Composable
fun FeedScreen(navController: NavController, repo: AppRepository) {
    var posts by remember { mutableStateOf<List<Post>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    fun load() {
        loading = true
        scope.launch {
            posts = repo.getFeed()
            loading = false
        }
    }

    androidx.compose.runtime.LaunchedEffect(Unit) { load() }

    if (loading) {
        com.lovecontinuation.app.ui.components.LoadingState("Loading feed...")
    } else if (posts.isEmpty()) {
        com.lovecontinuation.app.ui.components.EmptyState("No posts yet. Be the first to share!")
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Love Continuation", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }
            items(posts, key = { it.id ?: it.created_at }) { post ->
                PostCard(
                    post = post,
                    repo = repo,
                    onAuthorClick = { navController.navigate("user/${post.user_id}") },
                    onPostClick = { navController.navigate("post/${post.id}") },
                    onLikeChanged = { load() }
                )
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
fun PostCard(
    post: Post,
    repo: AppRepository,
    onAuthorClick: () -> Unit,
    onPostClick: () -> Unit,
    onLikeChanged: () -> Unit,
    showFullContent: Boolean = false
) {
    var liked by remember { mutableStateOf(post.liked_by_me) }
    var likeCount by remember { mutableStateOf(post.like_count) }
    var menuExpanded by remember { mutableStateOf(false) }
    var commentCount by remember { mutableStateOf(post.comment_count) }
    val scope = rememberCoroutineScope()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Avatar(post.author?.avatar_url, post.author?.display_name ?: "User", 40)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        post.author?.display_name?.takeIf { it.isNotBlank() } ?: post.author?.username ?: "User",
                        fontWeight = FontWeight.SemiBold
                    )
                    Text("@${post.author?.username}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More")
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(text = { Text("Report post") }, onClick = {
                            menuExpanded = false
                        })
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                post.content,
                style = if (showFullContent) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium
            )
            post.media_url?.takeIf { it.isNotBlank() }?.let { url ->
                Spacer(modifier = Modifier.height(8.dp))
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = {
                    scope.launch {
                        val result = repo.toggleLike(post.id ?: return@launch)
                        result.onSuccess { nowLiked ->
                            liked = nowLiked
                            likeCount += if (nowLiked) 1 else -1
                        }
                        onLikeChanged()
                    }
                }) {
                    Icon(
                        if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Like",
                        tint = if (liked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text("$likeCount", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.width(16.dp))
                IconButton(onClick = onPostClick) {
                    Icon(Icons.Default.ChatBubbleOutline, contentDescription = "Comments", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("$commentCount", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
