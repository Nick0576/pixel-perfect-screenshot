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
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.lovecontinuation.app.data.AppRepository
import com.lovecontinuation.app.data.DailyPromptAnswer
import com.lovecontinuation.app.data.JourneyStats
import com.lovecontinuation.app.data.JournalEntry
import com.lovecontinuation.app.data.RecoveryCompletion
import com.lovecontinuation.app.ui.components.LoadingState
import kotlinx.coroutines.launch

@Composable
fun LoveJourneyScreen(navController: NavController, repo: AppRepository) {
    var stats by remember { mutableStateOf(JourneyStats()) }
    var journal by remember { mutableStateOf<List<JournalEntry>>(emptyList()) }
    var prompts by remember { mutableStateOf<List<DailyPromptAnswer>>(emptyList()) }
    var recovery by remember { mutableStateOf<List<RecoveryCompletion>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    fun load() {
        loading = true
        scope.launch {
            stats = repo.getJourneyStats()
            journal = repo.getJournalEntries().take(5)
            prompts = repo.getPromptAnswers().take(5)
            recovery = repo.getRecoveryCompletions()
            loading = false
        }
    }

    androidx.compose.runtime.LaunchedEffect(Unit) { load() }

    if (loading) {
        LoadingState()
        return
    }

    val recoveryFraction = if (stats.recoveryTotal == 0) 0f else stats.recoveryCompletions.toFloat() / stats.recoveryTotal

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Love Journey", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Your real progress, built from the activity you have saved.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(16.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard(Icons.Default.QuestionAnswer, "Prompts", stats.promptAnswers, Modifier.weight(1f))
                    StatCard(Icons.Default.Bookmark, "Journal", stats.journalEntries, Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard(Icons.Default.Favorite, "Recovery", stats.recoveryCompletions, Modifier.weight(1f))
                    StatCard(Icons.Default.LocalFireDepartment, "Day streak", stats.streak, Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(16.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Recovery progress", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(progress = { recoveryFraction }, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("${stats.recoveryCompletions} / ${stats.recoveryTotal} activities", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
        }

        item {
            Text("Achievements", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        }
        items(achievements(stats)) { (title, desc, unlocked) ->
            AchievementRow(title, desc, unlocked)
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (recovery.isNotEmpty()) {
            item {
                Text("Recent recovery activities", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            }
            items(recovery.take(5)) { r ->
                HistoryRow(r.activity_title, r.category, r.completed_at.take(10))
                Spacer(modifier = Modifier.height(6.dp))
            }
        }

        if (prompts.isNotEmpty()) {
            item {
                Text("Recent reflections", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            }
            items(prompts) { p ->
                HistoryRow(p.prompt_text, p.answer, p.prompt_date.take(10))
                Spacer(modifier = Modifier.height(6.dp))
            }
        }

        if (journal.isNotEmpty()) {
            item {
                Text("Recent journal entries", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            }
            items(journal) { j ->
                HistoryRow(j.title.ifBlank { "Journal entry" }, j.content, j.created_at.take(10))
                Spacer(modifier = Modifier.height(6.dp))
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

private data class Achievement(val title: String, val description: String, val unlocked: Boolean)

private fun achievements(stats: JourneyStats): List<Achievement> = listOf(
    Achievement("First Reflection", "Answer your first daily prompt", stats.promptAnswers >= 1),
    Achievement("Reflective Heart", "Answer 5 daily prompts", stats.promptAnswers >= 5),
    Achievement("Dear Diary", "Write your first journal entry", stats.journalEntries >= 1),
    Achievement("Open Book", "Write 10 journal entries", stats.journalEntries >= 10),
    Achievement("Self-Care Starter", "Complete 3 recovery activities", stats.recoveryCompletions >= 3),
    Achievement("Healing in Motion", "Complete 10 recovery activities", stats.recoveryCompletions >= 10),
    Achievement("Checked In", "Complete your first emotional check-in", stats.checkins >= 1),
    Achievement("Gentle Consistency", "Reach a 3-day activity streak", stats.streak >= 3)
)

@Composable
private fun StatCard(icon: ImageVector, label: String, value: Int, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(8.dp))
            Text("$value", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AchievementRow(title: String, description: String, unlocked: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (unlocked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
        )
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (unlocked) Icons.Default.EmojiEvents else Icons.Default.Spa,
                contentDescription = null,
                tint = if (unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(if (unlocked) "Unlocked" else "Locked", style = MaterialTheme.typography.labelMedium, color = if (unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun HistoryRow(title: String, subtitle: String, date: String) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
            if (subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(date, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
