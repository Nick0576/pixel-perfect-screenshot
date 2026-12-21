package com.lovecontinuation.app.screens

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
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
import com.lovecontinuation.app.data.DailyPromptAnswer
import com.lovecontinuation.app.data.PromptCatalog
import com.lovecontinuation.app.ui.components.EmptyState
import com.lovecontinuation.app.ui.components.LoadingState
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun DailyPromptsScreen(navController: NavController, repo: AppRepository) {
    val today = remember { LocalDate.now() }
    val (promptKey, promptText) = remember { PromptCatalog.promptFor(today.dayOfYear) }

    var answers by remember { mutableStateOf<List<DailyPromptAnswer>>(emptyList()) }
    var todaysAnswer by remember { mutableStateOf<DailyPromptAnswer?>(null) }
    var draft by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<DailyPromptAnswer?>(null) }
    val scope = rememberCoroutineScope()

    fun load() {
        loading = true
        scope.launch {
            val all = repo.getPromptAnswers()
            answers = all
            todaysAnswer = all.firstOrNull { it.prompt_date.take(10) == today.toString() }
            draft = todaysAnswer?.answer ?: ""
            loading = false
        }
    }

    androidx.compose.runtime.LaunchedEffect(Unit) { load() }

    if (loading) {
        LoadingState()
        return
    }

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Daily Love Prompt", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(4.dp))
                Text("A gentle question to help you reflect. Your answers are private.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(16.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Today's prompt", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(promptText, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            label = { Text("Your reflection") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3,
                            maxLines = 8
                        )
                        error?.let {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                if (draft.isBlank()) {
                                    error = "Write a short reflection before saving."
                                    return@Button
                                }
                                saving = true
                                error = null
                                scope.launch {
                                    val result = repo.savePromptAnswer(promptKey, promptText, today.toString(), draft.trim())
                                    saving = false
                                    if (result.isSuccess) load()
                                    else error = result.exceptionOrNull()?.message ?: "Failed to save."
                                }
                            },
                            enabled = !saving,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (saving) "Saving..." else if (todaysAnswer != null) "Update Answer" else "Save Answer") }
                        if (todaysAnswer != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Saved for today.", color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
                Text("Previous answers", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
        if (answers.isEmpty()) {
            item { EmptyState("Your saved reflections will appear here.") }
        } else {
            items(answers, key = { it.id ?: it.prompt_date }) { answer ->
                PromptAnswerCard(
                    answer = answer,
                    onEdit = { editing = answer },
                    onDelete = {
                        scope.launch {
                            repo.deletePromptAnswer(answer.id ?: return@launch)
                            load()
                        }
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    editing?.let { entry ->
        EditPromptDialog(
            initial = entry.answer,
            onDismiss = { editing = null },
            onSave = { newText ->
                scope.launch {
                    repo.savePromptAnswer(entry.prompt_key, entry.prompt_text, entry.prompt_date.take(10), newText)
                    editing = null
                    load()
                }
            }
        )
    }
}

@Composable
private fun PromptAnswerCard(answer: DailyPromptAnswer, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(answer.prompt_date, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = "Edit") }
                IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error) }
            }
            Text(answer.prompt_text, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(answer.answer, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun EditPromptDialog(initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit reflection") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )
        },
        confirmButton = { Button(onClick = { if (text.isNotBlank()) onSave(text.trim()) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
