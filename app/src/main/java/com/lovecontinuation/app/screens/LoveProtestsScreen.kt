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
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.AssistChip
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
import androidx.compose.material3.Switch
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
import com.lovecontinuation.app.data.LoveModeConstants
import com.lovecontinuation.app.data.Protest
import com.lovecontinuation.app.ui.components.Avatar
import com.lovecontinuation.app.ui.components.EmptyState
import com.lovecontinuation.app.ui.components.LoadingState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoveProtestsScreen(navController: NavController, repo: AppRepository) {
    var protests by remember { mutableStateOf<List<Protest>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var sort by remember { mutableStateOf("recent") }
    var category by remember { mutableStateOf<String?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun load() {
        loading = true
        scope.launch {
            protests = repo.getProtests(sort, category)
            loading = false
        }
    }

    androidx.compose.runtime.LaunchedEffect(sort, category) { load() }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreate = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("New Protest") }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Text("Love Protests", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp))
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = sort == "recent", onClick = { sort = "recent" }, label = { Text("Recent") })
                FilterChip(selected = sort == "popular", onClick = { sort = "popular" }, label = { Text("Popular") })
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = category == null, onClick = { category = null }, label = { Text("All") })
                LoveModeConstants.PROTEST_CATEGORIES.take(3).forEach { cat ->
                    FilterChip(selected = category == cat, onClick = { category = if (category == cat) null else cat }, label = { Text(cat) })
                }
            }
            if (loading) {
                LoadingState()
            } else if (protests.isEmpty()) {
                EmptyState("No protests yet. Start one to share your voice!")
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(protests, key = { it.id ?: it.created_at }) { protest ->
                        ProtestCard(
                            protest = protest,
                            repo = repo,
                            onAuthorClick = { if (!protest.anonymous) navController.navigate("user/${protest.user_id}") },
                            onSupportChanged = { load() }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            }
        }
    }

    if (showCreate) {
        CreateProtestDialog(repo = repo, onDismiss = { showCreate = false }, onCreated = { showCreate = false; load() })
    }
}

@Composable
fun ProtestCard(protest: Protest, repo: AppRepository, onAuthorClick: () -> Unit, onSupportChanged: () -> Unit) {
    var supported by remember { mutableStateOf(protest.supported_by_me) }
    var supportCount by remember { mutableStateOf(protest.support_count) }
    val scope = rememberCoroutineScope()

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (protest.anonymous) {
                    Avatar(null, "?", 36)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Anonymous", fontWeight = FontWeight.SemiBold)
                        AssistChip(onClick = {}, label = { Text(protest.category) })
                    }
                } else {
                    Avatar(protest.author?.avatar_url, protest.author?.display_name ?: "User", 36)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(protest.author?.display_name?.takeIf { it.isNotBlank() } ?: protest.author?.username ?: "User", fontWeight = FontWeight.SemiBold)
                        AssistChip(onClick = {}, label = { Text(protest.category) })
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(protest.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(protest.message, style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = {
                    scope.launch {
                        val result = repo.toggleProtestSupport(protest.id ?: return@launch)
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
}

@Composable
fun CreateProtestDialog(repo: AppRepository, onDismiss: () -> Unit, onCreated: () -> Unit) {
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(LoveModeConstants.PROTEST_CATEGORIES.first()) }
    var anonymous by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create a Love Protest") },
        text = {
            Column {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Message") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Category")
                Row {
                    LoveModeConstants.PROTEST_CATEGORIES.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Post anonymously")
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(checked = anonymous, onCheckedChange = { anonymous = it })
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isBlank() || message.isBlank()) {
                    error = "Title and message are required."
                    return@Button
                }
                scope.launch {
                    val result = repo.createProtest(title, message, category, anonymous)
                    if (result.isSuccess) onCreated()
                    else error = result.exceptionOrNull()?.message
                }
            }) { Text("Publish") }
        },
        dismissButton = { Button(onClick = onDismiss) { Text("Cancel") } }
    )
}
