package com.lovecontinuation.app.screens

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import com.lovecontinuation.app.data.LoveStory
import com.lovecontinuation.app.ui.components.Avatar
import com.lovecontinuation.app.ui.components.EmptyState
import com.lovecontinuation.app.ui.components.LoadingState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoveStoriesScreen(navController: NavController, repo: AppRepository) {
    var stories by remember { mutableStateOf<List<LoveStory>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var sort by remember { mutableStateOf("recent") }
    var showCreate by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun load() {
        loading = true
        scope.launch {
            stories = repo.getStories(sort)
            loading = false
        }
    }

    androidx.compose.runtime.LaunchedEffect(sort) { load() }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreate = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("New Story") }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Text("Love Stories", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp))
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = sort == "recent", onClick = { sort = "recent" }, label = { Text("Recent") })
                FilterChip(selected = sort == "popular", onClick = { sort = "popular" }, label = { Text("Popular") })
                FilterChip(selected = false, onClick = {}, label = { Text("Community") })
            }
            if (loading) {
                LoadingState()
            } else if (stories.isEmpty()) {
                EmptyState("No stories yet. Share your love story!")
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(stories, key = { it.id ?: it.created_at }) { story ->
                        StoryCard(story, repo,
                            onAuthorClick = { navController.navigate("user/${story.user_id}") },
                            onSupportChanged = { load() })
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            }
        }
    }

    if (showCreate) {
        CreateStoryDialog(repo, onDismiss = { showCreate = false }, onCreated = { showCreate = false; load() })
    }
}

@Composable
fun StoryCard(story: LoveStory, repo: AppRepository, onAuthorClick: () -> Unit, onSupportChanged: () -> Unit) {
    var supported by remember { mutableStateOf(story.supported_by_me) }
    var supportCount by remember { mutableStateOf(story.support_count) }
    val scope = rememberCoroutineScope()

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(story.author?.avatar_url, story.author?.display_name ?: "User", 36)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(story.author?.display_name?.takeIf { it.isNotBlank() } ?: story.author?.username ?: "User", fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(story.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(story.content, style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Button(onClick = {
                scope.launch {
                    val result = repo.toggleStorySupport(story.id ?: return@launch)
                    result.onSuccess { nowSupported ->
                        supported = nowSupported
                        supportCount += if (nowSupported) 1 else -1
                    }
                    onSupportChanged()
                }
            }) {
                Icon(if (supported) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("$supportCount")
            }
        }
    }
}

@Composable
fun CreateStoryDialog(repo: AppRepository, onDismiss: () -> Unit, onCreated: () -> Unit) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Share Your Love Story") },
        text = {
            Column {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Your story") }, modifier = Modifier.fillMaxWidth(), minLines = 4)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isBlank() || content.isBlank()) {
                    error = "Title and content are required."
                    return@Button
                }
                scope.launch {
                    val result = repo.createStory(title, content)
                    if (result.isSuccess) onCreated()
                    else error = result.exceptionOrNull()?.message
                }
            }) { Text("Publish") }
        },
        dismissButton = { Button(onClick = onDismiss) { Text("Cancel") } }
    )
}
