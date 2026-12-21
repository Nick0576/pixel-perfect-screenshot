package com.lovecontinuation.app.screens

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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.lovecontinuation.app.data.AppRepository
import com.lovecontinuation.app.data.JournalEntry
import com.lovecontinuation.app.ui.components.EmptyState
import com.lovecontinuation.app.ui.components.LoadingState
import kotlinx.coroutines.launch

@Composable
fun JournalScreen(navController: NavController, repo: AppRepository) {
    var entries by remember { mutableStateOf<List<JournalEntry>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<JournalEntry?>(null) }
    val scope = rememberCoroutineScope()

    fun load(q: String = query) {
        loading = true
        scope.launch {
            entries = if (q.isBlank()) repo.getJournalEntries() else repo.searchJournal(q)
            loading = false
        }
    }

    androidx.compose.runtime.LaunchedEffect(Unit) { load("") }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editing = null; showEditor = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("New Entry") }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Private Love Journal", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Only you can see your journal. It never appears in the community feed.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it; load(it) },
                    label = { Text("Search entries") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
            when {
                loading -> LoadingState()
                entries.isEmpty() -> EmptyState(if (query.isBlank()) "No journal entries yet. Tap New Entry to begin." else "No entries match \"$query\".")
                else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(entries, key = { it.id ?: it.created_at }) { entry ->
                        JournalCard(
                            entry = entry,
                            onEdit = { editing = entry; showEditor = true },
                            onDelete = {
                                scope.launch {
                                    repo.deleteJournalEntry(entry.id ?: return@launch)
                                    load()
                                }
                            }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            }
        }
    }

    if (showEditor) {
        JournalEditorDialog(
            existing = editing,
            repo = repo,
            onDismiss = { showEditor = false; editing = null },
            onSaved = { showEditor = false; editing = null; load() }
        )
    }
}

@Composable
private fun JournalCard(entry: JournalEntry, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(entry.created_at.take(10), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                entry.mood?.takeIf { it.isNotBlank() }?.let {
                    AssistChip(onClick = {}, label = { Text(it) })
                    Spacer(modifier = Modifier.width(4.dp))
                }
                IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = "Edit") }
                IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error) }
            }
            if (entry.title.isNotBlank()) {
                Text(entry.title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
            }
            Text(entry.content, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun JournalEditorDialog(
    existing: JournalEntry?,
    repo: AppRepository,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var content by remember { mutableStateOf(existing?.content ?: "") }
    var mood by remember { mutableStateOf(existing?.mood ?: "") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val moods = listOf("Calm", "Hopeful", "Sad", "Anxious", "Angry", "Grateful", "Numb")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Journal Entry" else "Edit Entry") },
        text = {
            Column {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title (optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Write freely...") }, modifier = Modifier.fillMaxWidth(), minLines = 5, maxLines = 10)
                Spacer(modifier = Modifier.height(8.dp))
                Text("How are you feeling?", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(4.dp))
                Row {
                    moods.take(4).forEach { m ->
                        AssistChip(
                            onClick = { mood = if (mood == m) "" else m },
                            label = { Text(if (mood == m) "$m ✓" else m) },
                            modifier = Modifier.padding(end = 4.dp)
                        )
                    }
                }
                Row {
                    moods.drop(4).forEach { m ->
                        AssistChip(
                            onClick = { mood = if (mood == m) "" else m },
                            label = { Text(if (mood == m) "$m ✓" else m) },
                            modifier = Modifier.padding(end = 4.dp)
                        )
                    }
                }
                error?.let {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (content.isBlank()) {
                        error = "Write something first."
                        return@Button
                    }
                    saving = true
                    scope.launch {
                        val result = if (existing?.id == null) {
                            repo.createJournalEntry(title.trim(), content.trim(), mood.ifBlank { null })
                        } else {
                            repo.updateJournalEntry(existing.id, title.trim(), content.trim(), mood.ifBlank { null })
                        }
                        saving = false
                        if (result.isSuccess) onSaved()
                        else error = result.exceptionOrNull()?.message ?: "Failed to save."
                    }
                },
                enabled = !saving
            ) { Text(if (saving) "Saving..." else "Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
