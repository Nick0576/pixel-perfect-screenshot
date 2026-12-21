package com.lovecontinuation.app.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.lovecontinuation.app.data.AppRepository
import com.lovecontinuation.app.data.Message
import com.lovecontinuation.app.data.Profile
import com.lovecontinuation.app.ui.components.Avatar
import com.lovecontinuation.app.ui.components.EmptyState
import com.lovecontinuation.app.ui.components.LoadingState
import kotlinx.coroutines.launch

@Composable
fun MessagesScreen(navController: NavController, repo: AppRepository) {
    var selectedUserId by remember { mutableStateOf<String?>(null) }
    var conversationList by remember { mutableStateOf<List<Message>>(emptyList()) }
    var profiles by remember { mutableStateOf<Map<String, Profile>>(emptyMap()) }
    var loading by remember { mutableStateOf(true) }
    var myId by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun load() {
        loading = true
        scope.launch {
            val me = repo.currentUserId()
            myId = me
            val list = repo.getConversationList()
            conversationList = list
            val ids = list.map { if (it.sender_id == me) it.recipient_id else it.sender_id }.distinct()
            val profs = ids.mapNotNull { id -> repo.getProfile(id)?.let { id to it } }.toMap()
            profiles = profs
            loading = false
        }
    }

    androidx.compose.runtime.LaunchedEffect(Unit) { load() }

    if (selectedUserId != null) {
        ConversationScreen(
            repo = repo,
            otherUserId = selectedUserId!!,
            otherProfile = profiles[selectedUserId],
            onBack = { selectedUserId = null }
        )
        return
    }

    if (loading) {
        LoadingState()
    } else if (conversationList.isEmpty()) {
        EmptyState("No conversations yet. Start chatting!")
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item {
                Text("Messages", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp))
            }
            items(conversationList, key = { it.id ?: "${it.sender_id}-${it.recipient_id}-${it.created_at}" }) { msg ->
                val otherId = if (msg.sender_id == myId) msg.recipient_id else msg.sender_id
                val other = profiles[otherId]
                ConversationItem(
                    profile = other,
                    lastMessage = msg.content,
                    onClick = { selectedUserId = otherId }
                )
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
fun ConversationItem(profile: Profile?, lastMessage: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        onClick = onClick
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(profile?.avatar_url, profile?.display_name ?: "User", 48)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(profile?.display_name?.takeIf { it.isNotBlank() } ?: profile?.username ?: "User", fontWeight = FontWeight.SemiBold)
                Text(lastMessage, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1)
            }
        }
    }
}

@Composable
fun ConversationScreen(repo: AppRepository, otherUserId: String, otherProfile: Profile?, onBack: () -> Unit) {
    var messages by remember { mutableStateOf<List<Message>>(emptyList()) }
    var input by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var myId by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun load() {
        loading = true
        scope.launch {
            myId = repo.currentUserId()
            messages = repo.getConversation(otherUserId)
            loading = false
        }
    }

    androidx.compose.runtime.LaunchedEffect(Unit) { load() }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("< Back") }
            Spacer(modifier = Modifier.width(8.dp))
            Avatar(otherProfile?.avatar_url, otherProfile?.display_name ?: "User", 40)
            Spacer(modifier = Modifier.width(8.dp))
            Text(otherProfile?.display_name?.takeIf { it.isNotBlank() } ?: otherProfile?.username ?: "User", fontWeight = FontWeight.Bold)
        }
        if (loading) {
            LoadingState()
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (messages.isEmpty()) {
                    item { EmptyState("No messages yet. Say hello!") }
                } else {
                    items(messages, key = { it.id ?: it.created_at }) { msg ->
                        val isMe = msg.sender_id == myId
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                            horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (isMe) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .padding(12.dp)
                            ) {
                                Text(
                                    msg.content,
                                    color = if (isMe) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text("Message") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            IconButton(
                onClick = {
                    if (input.isBlank()) return@IconButton
                    scope.launch {
                        val result = repo.sendMessage(otherUserId, input)
                        if (result.isSuccess) {
                            input = ""
                            load()
                        }
                    }
                }
            ) {
                Icon(Icons.Default.Send, contentDescription = "Send")
            }
        }
    }
}


