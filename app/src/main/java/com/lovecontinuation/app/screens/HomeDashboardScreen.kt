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
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.lovecontinuation.app.data.AppRepository
import com.lovecontinuation.app.data.JourneyStats
import com.lovecontinuation.app.data.JournalEntry
import com.lovecontinuation.app.data.PromptCatalog
import com.lovecontinuation.app.data.RecoveryCatalog
import com.lovecontinuation.app.ui.components.LoadingState
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun HomeDashboardScreen(navController: NavController, repo: AppRepository) {
    val today = remember { LocalDate.now() }
    val encouragement = remember { PromptCatalog.encouragementFor(today.dayOfYear) }
    val (_, promptText) = remember { PromptCatalog.promptFor(today.dayOfYear) }

    var name by remember { mutableStateOf("") }
    var stats by remember { mutableStateOf(JourneyStats()) }
    var journal by remember { mutableStateOf<List<JournalEntry>>(emptyList()) }
    var checkedInToday by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var checkinMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun load() {
        loading = true
        scope.launch {
            val me = repo.currentUserId()
            name = me?.let { repo.getProfile(it)?.display_name?.ifBlank { repo.getProfile(it)?.username } } ?: ""
            stats = repo.getJourneyStats()
            journal = repo.getJournalEntries().take(3)
            checkedInToday = repo.getCheckins().any { it.created_at.take(10) == today.toString() }
            loading = false
        }
    }

    androidx.compose.runtime.LaunchedEffect(Unit) { load() }

    if (loading) {
        LoadingState()
        return
    }

    val greeting = when (LocalTime.now().hour) {
        in 5..11 -> "Good morning"
        in 12..17 -> "Good afternoon"
        else -> "Good evening"
    }
    val recoveryFraction = if (stats.recoveryTotal == 0) 0f else stats.recoveryCompletions.toFloat() / stats.recoveryTotal

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "$greeting${if (name.isNotBlank()) ", $name" else ""}",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text("Welcome back to Love Continuation.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(16.dp))

                // Daily encouraging message
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Today's encouragement", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(encouragement, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Daily love prompt
                Text("Daily love prompt", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(promptText, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = { navController.navigate("prompts") }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (stats.promptAnswers > 0) "Answer today's prompt" else "Start your first prompt")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Emotional check-in
                Text("Emotional check-in", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            if (checkedInToday) "You checked in today. How are you feeling now?" else "How are you feeling right now?",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        val moods = listOf("Calm", "Hopeful", "Sad", "Anxious", "Angry", "Grateful", "Numb", "Okay")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            moods.take(4).forEach { mood ->
                                AssistChip(
                                    onClick = {
                                        scope.launch {
                                            repo.saveCheckin(mood, "")
                                            checkedInToday = true
                                            checkinMessage = "Check-in saved: $mood"
                                            stats = repo.getJourneyStats()
                                        }
                                    },
                                    label = { Text(mood) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            moods.drop(4).forEach { mood ->
                                AssistChip(
                                    onClick = {
                                        scope.launch {
                                            repo.saveCheckin(mood, "")
                                            checkedInToday = true
                                            checkinMessage = "Check-in saved: $mood"
                                            stats = repo.getJourneyStats()
                                        }
                                    },
                                    label = { Text(mood) }
                                )
                            }
                        }
                        checkinMessage?.let {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Love journey progress
                Text("Your love journey", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { navController.navigate("journey") },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            JourneyPill("Prompts", stats.promptAnswers)
                            JourneyPill("Journal", stats.journalEntries)
                            JourneyPill("Recovery", stats.recoveryCompletions)
                            JourneyPill("Streak", stats.streak)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        LinearProgressIndicator(progress = { recoveryFraction }, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("${stats.recoveryCompletions} of ${stats.recoveryTotal} recovery activities", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Recent journal
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Recent journal", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("Open journal", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable { navController.navigate("journal") })
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        if (journal.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("No journal entries yet.", fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Your private journal is a safe place to write what you feel.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(onClick = { navController.navigate("journal") }) { Text("Write an entry") }
                    }
                }
            }
        } else {
            items(journal, key = { it.id ?: it.created_at }) { entry ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).clickable { navController.navigate("journal") },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(entry.created_at.take(10), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (entry.title.isNotBlank()) {
                            Text(entry.title, fontWeight = FontWeight.SemiBold)
                        }
                        Text(entry.content, maxLines = 2, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        item {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Quick recovery activities", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                val quick = RecoveryCatalog.CATEGORIES.take(4)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    quick.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { (category, activities) ->
                                Card(
                                    modifier = Modifier.weight(1f).clickable { navController.navigate("recovery") },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Icon(Icons.Default.SelfImprovement, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(category, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                        Text("${activities.size} activities", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                Text("Explore more", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExploreChip("Community", Icons.Default.Groups, Modifier.weight(1f)) { navController.navigate("feed") }
                    ExploreChip("Recovery", Icons.Default.SelfImprovement, Modifier.weight(1f)) { navController.navigate("recovery") }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExploreChip("Prompts", Icons.Default.QuestionAnswer, Modifier.weight(1f)) { navController.navigate("prompts") }
                    ExploreChip("Journal", Icons.Default.Bookmark, Modifier.weight(1f)) { navController.navigate("journal") }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun JourneyPill(label: String, value: Int) {
    Column {
        Text("$value", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ExploreChip(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(label, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
