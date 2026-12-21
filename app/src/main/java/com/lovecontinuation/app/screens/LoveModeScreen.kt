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
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import com.lovecontinuation.app.data.LoveModeConstants
import com.lovecontinuation.app.data.Profile
import com.lovecontinuation.app.ui.components.Avatar
import com.lovecontinuation.app.ui.components.EmptyState
import com.lovecontinuation.app.ui.components.LoadingState
import kotlinx.coroutines.launch

@Composable
fun LoveModeScreen(navController: NavController, repo: AppRepository) {
    var answers by remember { mutableStateOf<IntArray?>(null) }
    var matches by remember { mutableStateOf<List<Pair<Profile, Int>>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun load() {
        loading = true
        scope.launch {
            val mine = repo.getMyLoveAnswers()
            answers = mine?.answers?.toIntArray() ?: IntArray(LoveModeConstants.QUESTIONS.size) { -1 }
            val mutuals = repo.getMutualFollowersWithAnswers()
            val mineArr = mine?.answers
            matches = mutuals.mapNotNull { (profile, other) ->
                if (mineArr != null && other != null) {
                    val same = mineArr.filterIndexed { i, a -> a != -1 && a == other.answers.getOrNull(i) }.size
                    val score = ((same.toDouble() / LoveModeConstants.QUESTIONS.size) * 100).toInt()
                    profile to score
                } else {
                    profile to 0
                }
            }.sortedByDescending { it.second }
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Love Mode", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Answer 20 quick questions. We only compare you with people you follow who follow you back.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        if (matches.isEmpty()) {
            item {
                EmptyState("Love Mode unlocks once you and another person follow each other.")
            }
        } else {
            items(LoveModeConstants.QUESTIONS.withIndex().toList(), key = { it.index }) { (i, q) ->
                val ans = answers?.getOrNull(i) ?: -1
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${i + 1}. $q", fontWeight = FontWeight.Medium)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row {
                            Button(
                                onClick = {
                                    val a = answers ?: return@Button
                                    a[i] = 1
                                    answers = a.copyOf()
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Yes") }
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = {
                                    val a = answers ?: return@OutlinedButton
                                    a[i] = 0
                                    answers = a.copyOf()
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("No") }
                        }
                    }
                }
            }
            item {
                Column(modifier = Modifier.padding(16.dp)) {
                    Button(
                        onClick = {
                            saving = true
                            scope.launch {
                                val result = repo.saveLoveAnswers(answers?.toList() ?: emptyList())
                                saving = false
                                if (result.isSuccess) {
                                    saved = true
                                    load()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !saving
                    ) { Text(if (saving) "Saving..." else "Save Answers") }
                    if (saved && matches.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Your Matches", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
            if (saved) {
                items(matches, key = { it.first.id }) { (profile, score) ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Avatar(profile.avatar_url, profile.display_name, 48)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(profile.display_name.takeIf { it.isNotBlank() } ?: profile.username, fontWeight = FontWeight.SemiBold)
                                Text("@${profile.username}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            }
                            Text("$score%", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
