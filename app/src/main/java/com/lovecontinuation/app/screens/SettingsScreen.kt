package com.lovecontinuation.app.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.lovecontinuation.app.data.AppRepository
import com.lovecontinuation.app.data.LoveModeConstants
import com.lovecontinuation.app.data.Profile
import com.lovecontinuation.app.ui.components.Avatar
import com.lovecontinuation.app.ui.components.EmptyState
import com.lovecontinuation.app.ui.components.LoadingState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(navController: NavController, repo: AppRepository) {
    val context = LocalContext.current
    var notifEnabled by remember { mutableStateOf(true) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showBlocked by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    if (showBlocked) {
        BlockedUsersScreen(repo = repo, onBack = { showBlocked = false })
        return
    }

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            Text("Settings", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp))
        }

        item {
            SettingsSection(title = "Appearance") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Palette, contentDescription = null)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Theme", fontWeight = FontWeight.Medium)
                        Text("Light, dark, or system", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = true, onClick = {}, label = { Text("System") })
                    FilterChip(selected = false, onClick = {}, label = { Text("Light") })
                    FilterChip(selected = false, onClick = {}, label = { Text("Dark") })
                }
            }
        }

        item {
            SettingsSection(title = "Notifications") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.MailOutline, contentDescription = null)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Push notifications", modifier = Modifier.weight(1f))
                    Switch(checked = notifEnabled, onCheckedChange = { notifEnabled = it })
                }
            }
        }

        item {
            SettingsSection(title = "Privacy") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp).let { Modifier.then(it) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Block, contentDescription = null)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Blocked users", modifier = Modifier.weight(1f))
                    TextButton(onClick = { showBlocked = true }) { Text("Manage") }
                }
            }
        }

        item {
            SettingsSection(title = "Support") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.MonetizationOn, contentDescription = null)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Donate a File", fontWeight = FontWeight.Medium)
                        Text("Support Love Continuation", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(LoveModeConstants.DONATE_URL))
                        context.startActivity(intent)
                    }) { Text("Open") }
                }
            }
        }

        item {
            SettingsSection(title = "Account") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Delete Account", fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.error)
                        Text("Permanently delete your account and data", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { showDeleteDialog = true }) { Text("Delete") }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedButton(
                onClick = {
                    scope.launch {
                        repo.signOut()
                        navController.navigate("auth") { popUpTo(0) { inclusive = true } }
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            ) { Text("Log Out") }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showDeleteDialog) {
        DeleteAccountDialog(repo = repo, onDismiss = { showDeleteDialog = false }, onDeleted = {
            navController.navigate("auth") { popUpTo(0) { inclusive = true } }
        })
    }
}

@Composable
fun SettingsSection(title: String, content: @Composable () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), color = MaterialTheme.colorScheme.primary)
        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            content()
        }
    }
}

@Composable
fun DeleteAccountDialog(repo: AppRepository, onDismiss: () -> Unit, onDeleted: () -> Unit) {
    var confirmText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete Account", color = MaterialTheme.colorScheme.error) },
        text = {
            Column {
                Text("This action is permanent and cannot be undone.")
                Spacer(modifier = Modifier.height(8.dp))
                Text("Your profile, posts, comments, stories, follows, messages, and uploaded media will be deleted. You will be logged out.")
                Spacer(modifier = Modifier.height(12.dp))
                Text("Type DELETE to confirm:")
                OutlinedTextField(
                    value = confirmText,
                    onValueChange = { confirmText = it },
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (confirmText != "DELETE") {
                        error = "Type DELETE to confirm."
                        return@Button
                    }
                    deleting = true
                    scope.launch {
                        val result = repo.deleteAccount()
                        deleting = false
                        if (result.isSuccess) {
                            repo.signOut()
                            onDeleted()
                        } else {
                            error = result.exceptionOrNull()?.message ?: "Failed to delete account."
                        }
                    }
                },
                enabled = !deleting
            ) { Text(if (deleting) "Deleting..." else "Delete Forever") }
        },
        dismissButton = { Button(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun BlockedUsersScreen(repo: AppRepository, onBack: () -> Unit) {
    var blocked by remember { mutableStateOf<List<Profile>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    fun load() {
        loading = true
        scope.launch {
            blocked = repo.getBlockedUsers()
            loading = false
        }
    }

    androidx.compose.runtime.LaunchedEffect(Unit) { load() }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("< Back") }
            Spacer(modifier = Modifier.width(8.dp))
            Text("Blocked Users", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        if (loading) {
            LoadingState()
        } else if (blocked.isEmpty()) {
            EmptyState("No blocked users.")
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(blocked, key = { it.id }) { user ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Avatar(user.avatar_url, user.display_name, 44)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(user.display_name.takeIf { it.isNotBlank() } ?: user.username, fontWeight = FontWeight.SemiBold)
                            Text("@${user.username}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = {
                            scope.launch {
                                repo.unblockUser(user.id)
                                load()
                            }
                        }) { Text("Unblock") }
                    }
                }
            }
        }
    }
}
