package com.lovecontinuation.app.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Count
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class AppRepository(private val client: SupabaseClient) {

    // ---- AUTH ----
    suspend fun signUp(email: String, password: String, username: String): Result<Unit> = try {
        client.auth.signUpWith(Email) {
            this.email = email
            this.password = password
            data = buildJsonObject {
                put("username", username)
                put("display_name", username)
            }
        }
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun signIn(email: String, password: String): Result<Unit> = try {
        client.auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun signOut() {
        client.auth.signOut()
    }

    suspend fun sendPasswordResetEmail(email: String): Result<Unit> = try {
        client.auth.resetPasswordForEmail(email)
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun currentUserId(): String? = client.auth.currentUserOrNull()?.id

    suspend fun currentSession() = client.auth.currentSessionOrNull()

    // ---- PROFILES ----
    suspend fun getProfile(id: String): Profile? = try {
        client.from("profiles").select { filter { eq("id", id) } }.decodeSingleOrNull<Profile>()
    } catch (e: Exception) {
        null
    }

    suspend fun updateProfile(id: String, displayName: String, bio: String, avatarUrl: String?) {
        val values = mutableMapOf<String, Any>("display_name" to displayName, "bio" to bio)
        avatarUrl?.let { values["avatar_url"] = it }
        client.from("profiles").update(values) { filter { eq("id", id) } }
    }

    suspend fun searchUsers(query: String): List<Profile> = try {
        client.from("profiles").select {
            filter { ilike("username", "%$query%") }
            limit(50)
        }.decodeList<Profile>()
    } catch (e: Exception) {
        emptyList()
    }

    // ---- FOLLOWS ----
    suspend fun getFollowers(userId: String): List<Profile> = try {
        val ids = client.from("follows").select(Columns.raw("follower_id")) {
            filter { eq("following_id", userId) }
        }.decodeList<Map<String, String>>().mapNotNull { it["follower_id"] }
        if (ids.isEmpty()) emptyList()
        else client.from("profiles").select { filter { isIn("id", ids) } }.decodeList<Profile>()
    } catch (e: Exception) {
        emptyList()
    }

    suspend fun getFollowing(userId: String): List<Profile> = try {
        val ids = client.from("follows").select(Columns.raw("following_id")) {
            filter { eq("follower_id", userId) }
        }.decodeList<Map<String, String>>().mapNotNull { it["following_id"] }
        if (ids.isEmpty()) emptyList()
        else client.from("profiles").select { filter { isIn("id", ids) } }.decodeList<Profile>()
    } catch (e: Exception) {
        emptyList()
    }

    suspend fun isFollowing(followerId: String, followingId: String): Boolean = try {
        val rows = client.from("follows").select(Columns.raw("follower_id")) {
            filter {
                eq("follower_id", followerId)
                eq("following_id", followingId)
            }
        }.decodeList<Map<String, String>>()
        rows.isNotEmpty()
    } catch (e: Exception) {
        false
    }

    suspend fun follow(followingId: String) {
        val me = currentUserId() ?: return
        client.from("follows").insert(mapOf("follower_id" to me, "following_id" to followingId))
    }

    suspend fun unfollow(followingId: String) {
        val me = currentUserId() ?: return
        client.from("follows").delete {
            filter {
                eq("follower_id", me)
                eq("following_id", followingId)
            }
        }
    }

    // ---- POSTS ----
    suspend fun getFeed(page: Int = 1, pageSize: Int = 20): List<Post> = try {
        client.from("posts").select(
            Columns.raw("id, user_id, content, media_url, created_at, profiles!inner(username, display_name, avatar_url)")
        ) {
            order("created_at", Order.DESCENDING)
            range(((page - 1) * pageSize).toLong(), (page * pageSize - 1).toLong())
        }.decodeList<Post>()
    } catch (e: Exception) {
        emptyList()
    }

    suspend fun getUserPosts(userId: String): List<Post> = try {
        client.from("posts").select(
            Columns.raw("id, user_id, content, media_url, created_at")
        ) {
            filter { eq("user_id", userId) }
            order("created_at", Order.DESCENDING)
        }.decodeList<Post>()
    } catch (e: Exception) {
        emptyList()
    }

    suspend fun createPost(content: String, mediaUrl: String?): Result<Unit> = try {
        val me = currentUserId() ?: return Result.failure(IllegalStateException("Not signed in"))
        client.from("posts").insert(
            mapOf(
                "user_id" to me,
                "content" to content,
                "media_url" to (mediaUrl ?: "")
            )
        )
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updatePost(postId: String, content: String): Result<Unit> = try {
        client.from("posts").update(mapOf("content" to content)) { filter { eq("id", postId) } }
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deletePost(postId: String) {
        client.from("posts").delete { filter { eq("id", postId) } }
    }

    suspend fun searchPosts(query: String): List<Post> = try {
        client.from("posts").select(
            Columns.raw("id, user_id, content, media_url, created_at, profiles!inner(username, display_name, avatar_url)")
        ) {
            filter { ilike("content", "%$query%") }
            order("created_at", Order.DESCENDING)
            limit(50)
        }.decodeList<Post>()
    } catch (e: Exception) {
        emptyList()
    }

    // ---- LIKES ----
    suspend fun toggleLike(postId: String): Result<Boolean> = try {
        val me = currentUserId() ?: return Result.failure(IllegalStateException("Not signed in"))
        val existing = client.from("likes").select(Columns.raw("post_id")) {
            filter {
                eq("user_id", me)
                eq("post_id", postId)
            }
        }.decodeList<Map<String, String>>()
        if (existing.isNotEmpty()) {
            client.from("likes").delete {
                filter {
                    eq("user_id", me)
                    eq("post_id", postId)
                }
            }
            Result.success(false)
        } else {
            client.from("likes").insert(mapOf("user_id" to me, "post_id" to postId))
            Result.success(true)
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun getLikeCount(postId: String): Int = try {
        client.from("likes").select(Columns.raw("user_id")) {
            count(Count.EXACT)
            filter { eq("post_id", postId) }
        }.countOrNull()?.toInt() ?: 0
    } catch (e: Exception) {
        0
    }

    // ---- COMMENTS ----
    suspend fun getComments(postId: String): List<Comment> = try {
        client.from("comments").select(
            Columns.raw("id, post_id, parent_id, user_id, content, created_at, profiles!inner(username, display_name, avatar_url)")
        ) {
            filter { eq("post_id", postId) }
            order("created_at", Order.ASCENDING)
        }.decodeList<Comment>()
    } catch (e: Exception) {
        emptyList()
    }

    suspend fun createComment(postId: String, parentId: String?, content: String): Result<Unit> = try {
        val me = currentUserId() ?: return Result.failure(IllegalStateException("Not signed in"))
        val map = mutableMapOf<String, Any?>(
            "post_id" to postId,
            "user_id" to me,
            "content" to content
        )
        parentId?.let { map["parent_id"] = it }
        client.from("comments").insert(map)
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteComment(commentId: String) {
        client.from("comments").delete { filter { eq("id", commentId) } }
    }

    // ---- MESSAGES ----
    suspend fun getConversation(otherUserId: String, limit: Int = 100): List<Message> = try {
        val me = currentUserId() ?: return emptyList()
        val sent = client.from("messages").select {
            filter {
                eq("sender_id", me)
                eq("recipient_id", otherUserId)
            }
            order("created_at", Order.DESCENDING)
            limit(limit.toLong())
        }.decodeList<Message>()
        val received = client.from("messages").select {
            filter {
                eq("sender_id", otherUserId)
                eq("recipient_id", me)
            }
            order("created_at", Order.DESCENDING)
            limit(limit.toLong())
        }.decodeList<Message>()
        (sent + received).sortedByDescending { it.created_at }.take(limit).reversed()
    } catch (e: Exception) {
        emptyList()
    }

    suspend fun sendMessage(recipientId: String, content: String): Result<Unit> = try {
        val me = currentUserId() ?: return Result.failure(IllegalStateException("Not signed in"))
        client.from("messages").insert(
            mapOf(
                "sender_id" to me,
                "recipient_id" to recipientId,
                "content" to content
            )
        )
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun getConversationList(): List<Message> = try {
        val me = currentUserId() ?: return emptyList()
        // Get distinct conversations by latest message
        val sent = client.from("messages").select {
            filter { eq("sender_id", me) }
            order("created_at", Order.DESCENDING)
            limit(200)
        }.decodeList<Message>()
        val received = client.from("messages").select {
            filter { eq("recipient_id", me) }
            order("created_at", Order.DESCENDING)
            limit(200)
        }.decodeList<Message>()
        val all = (sent + received).sortedByDescending { it.created_at }
        val seen = mutableSetOf<String>()
        val result = mutableListOf<Message>()
        for (m in all) {
            val other = if (m.sender_id == me) m.recipient_id else m.sender_id
            if (seen.add(other)) result.add(m)
        }
        result
    } catch (e: Exception) {
        emptyList()
    }

    // ---- LOVE MODE ----
    suspend fun getMyLoveAnswers(): LoveAnswer? = try {
        val me = currentUserId() ?: return null
        client.from("love_answers").select {
            filter { eq("user_id", me) }
        }.decodeSingleOrNull<LoveAnswer>()
    } catch (e: Exception) {
        null
    }

    suspend fun saveLoveAnswers(answers: List<Int>): Result<Unit> = try {
        val me = currentUserId() ?: return Result.failure(IllegalStateException("Not signed in"))
        client.from("love_answers").upsert(
            mapOf(
                "user_id" to me,
                "answers" to answers,
                "started_at" to null
            )
        )
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun getMutualFollowersWithAnswers(): List<Pair<Profile, LoveAnswer?>> = try {
        val me = currentUserId() ?: return emptyList()
        // I follow
        val iFollow = client.from("follows").select(Columns.raw("following_id")) {
            filter { eq("follower_id", me) }
        }.decodeList<Map<String, String>>().mapNotNull { it["following_id"] }
        // follow me
        val followMe = client.from("follows").select(Columns.raw("follower_id")) {
            filter { eq("following_id", me) }
        }.decodeList<Map<String, String>>().mapNotNull { it["follower_id"] }
        val mutuals = iFollow.intersect(followMe.toSet()).toList()
        if (mutuals.isEmpty()) {
            emptyList()
        } else {
            val profiles = client.from("profiles").select {
                filter { isIn("id", mutuals) }
            }.decodeList<Profile>()
            val answers = client.from("love_answers").select {
                filter { isIn("user_id", mutuals) }
            }.decodeList<LoveAnswer>()
            val answerMap = answers.associateBy { it.user_id }
            profiles.map { it to answerMap[it.id] }
        }
    } catch (e: Exception) {
        emptyList()
    }

    // ---- PROTESTS ----
    suspend fun getProtests(sort: String = "recent", category: String? = null): List<Protest> = try {
        client.from("protests").select(
            Columns.raw("id, user_id, title, message, category, anonymous, created_at, profiles!inner(username, display_name, avatar_url)")
        ) {
            if (category != null) filter { eq("category", category) }
            when (sort) {
                "popular", "supported" -> order("support_count", Order.DESCENDING)
                else -> order("created_at", Order.DESCENDING)
            }
        }.decodeList<Protest>()
    } catch (e: Exception) {
        emptyList()
    }

    suspend fun createProtest(title: String, message: String, category: String, anonymous: Boolean): Result<Unit> = try {
        val me = currentUserId() ?: return Result.failure(IllegalStateException("Not signed in"))
        client.from("protests").insert(
            mapOf(
                "user_id" to me,
                "title" to title,
                "message" to message,
                "category" to category,
                "anonymous" to anonymous
            )
        )
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateProtest(protestId: String, title: String, message: String, category: String, anonymous: Boolean): Result<Unit> = try {
        client.from("protests").update(
            mapOf(
                "title" to title,
                "message" to message,
                "category" to category,
                "anonymous" to anonymous
            )
        ) { filter { eq("id", protestId) } }
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteProtest(protestId: String) {
        client.from("protests").delete { filter { eq("id", protestId) } }
    }

    suspend fun toggleProtestSupport(protestId: String): Result<Boolean> = try {
        val me = currentUserId() ?: return Result.failure(IllegalStateException("Not signed in"))
        val existing = client.from("protest_supports").select(Columns.raw("protest_id")) {
            filter {
                eq("user_id", me)
                eq("protest_id", protestId)
            }
        }.decodeList<Map<String, String>>()
        if (existing.isNotEmpty()) {
            client.from("protest_supports").delete {
                filter {
                    eq("user_id", me)
                    eq("protest_id", protestId)
                }
            }
            Result.success(false)
        } else {
            client.from("protest_supports").insert(mapOf("user_id" to me, "protest_id" to protestId))
            Result.success(true)
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun getProtestComments(protestId: String): List<ProtestComment> = try {
        client.from("protest_comments").select(
            Columns.raw("id, protest_id, parent_id, user_id, content, created_at, profiles!inner(username, display_name, avatar_url)")
        ) {
            filter { eq("protest_id", protestId) }
            order("created_at", Order.ASCENDING)
        }.decodeList<ProtestComment>()
    } catch (e: Exception) {
        emptyList()
    }

    suspend fun createProtestComment(protestId: String, parentId: String?, content: String): Result<Unit> = try {
        val me = currentUserId() ?: return Result.failure(IllegalStateException("Not signed in"))
        val map = mutableMapOf<String, Any?>(
            "protest_id" to protestId,
            "user_id" to me,
            "content" to content
        )
        parentId?.let { map["parent_id"] = it }
        client.from("protest_comments").insert(map)
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    // ---- STORIES ----
    suspend fun getStories(sort: String = "recent"): List<LoveStory> = try {
        client.from("love_stories").select(
            Columns.raw("id, user_id, title, content, created_at, profiles!inner(username, display_name, avatar_url)")
        ) {
            when (sort) {
                "popular" -> order("support_count", Order.DESCENDING)
                else -> order("created_at", Order.DESCENDING)
            }
        }.decodeList<LoveStory>()
    } catch (e: Exception) {
        emptyList()
    }

    suspend fun createStory(title: String, content: String): Result<Unit> = try {
        val me = currentUserId() ?: return Result.failure(IllegalStateException("Not signed in"))
        client.from("love_stories").insert(
            mapOf("user_id" to me, "title" to title, "content" to content)
        )
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateStory(storyId: String, title: String, content: String): Result<Unit> = try {
        client.from("love_stories").update(mapOf("title" to title, "content" to content)) {
            filter { eq("id", storyId) }
        }
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteStory(storyId: String) {
        client.from("love_stories").delete { filter { eq("id", storyId) } }
    }

    suspend fun toggleStorySupport(storyId: String): Result<Boolean> = try {
        val me = currentUserId() ?: return Result.failure(IllegalStateException("Not signed in"))
        val existing = client.from("story_supports").select(Columns.raw("story_id")) {
            filter {
                eq("user_id", me)
                eq("story_id", storyId)
            }
        }.decodeList<Map<String, String>>()
        if (existing.isNotEmpty()) {
            client.from("story_supports").delete {
                filter {
                    eq("user_id", me)
                    eq("story_id", storyId)
                }
            }
            Result.success(false)
        } else {
            client.from("story_supports").insert(mapOf("user_id" to me, "story_id" to storyId))
            Result.success(true)
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun getStoryComments(storyId: String): List<StoryComment> = try {
        client.from("story_comments").select(
            Columns.raw("id, story_id, parent_id, user_id, content, created_at, profiles!inner(username, display_name, avatar_url)")
        ) {
            filter { eq("story_id", storyId) }
            order("created_at", Order.ASCENDING)
        }.decodeList<StoryComment>()
    } catch (e: Exception) {
        emptyList()
    }

    suspend fun createStoryComment(storyId: String, parentId: String?, content: String): Result<Unit> = try {
        val me = currentUserId() ?: return Result.failure(IllegalStateException("Not signed in"))
        val map = mutableMapOf<String, Any?>(
            "story_id" to storyId,
            "user_id" to me,
            "content" to content
        )
        parentId?.let { map["parent_id"] = it }
        client.from("story_comments").insert(map)
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    // ---- BLOCKS ----
    suspend fun blockUser(blockedId: String) {
        try {
            val me = currentUserId() ?: return
            client.from("blocks").insert(mapOf("blocker_id" to me, "blocked_id" to blockedId))
        } catch (e: Exception) {
            // already blocked
        }
    }

    suspend fun unblockUser(blockedId: String) {
        val me = currentUserId() ?: return
        client.from("blocks").delete {
            filter {
                eq("blocker_id", me)
                eq("blocked_id", blockedId)
            }
        }
    }

    suspend fun getBlockedUsers(): List<Profile> = try {
        val me = currentUserId() ?: return emptyList()
        val ids = client.from("blocks").select(Columns.raw("blocked_id")) {
            filter { eq("blocker_id", me) }
        }.decodeList<Map<String, String>>().mapNotNull { it["blocked_id"] }
        if (ids.isEmpty()) emptyList()
        else client.from("profiles").select { filter { isIn("id", ids) } }.decodeList<Profile>()
    } catch (e: Exception) {
        emptyList()
    }

    // ---- REPORTS ----
    suspend fun report(targetType: String, targetId: String, reason: String): Result<Unit> = try {
        val me = currentUserId() ?: return Result.failure(IllegalStateException("Not signed in"))
        client.from("reports").insert(
            mapOf(
                "reporter_id" to me,
                "target_type" to targetType,
                "target_id" to targetId,
                "reason" to reason
            )
        )
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    // ---- NOTIFICATIONS ----
    suspend fun getNotifications(): List<AppNotification> = try {
        val me = currentUserId() ?: return emptyList()
        client.from("notifications").select {
            filter { eq("user_id", me) }
            order("created_at", Order.DESCENDING)
            limit(100)
        }.decodeList<AppNotification>()
    } catch (e: Exception) {
        emptyList()
    }

    suspend fun markNotificationRead(id: String) {
        client.from("notifications").update(mapOf("read" to true)) { filter { eq("id", id) } }
    }

    suspend fun markAllNotificationsRead() {
        val me = currentUserId() ?: return
        client.from("notifications").update(mapOf("read" to true)) {
            filter {
                eq("user_id", me)
                eq("read", false)
            }
        }
    }

    // ---- ACCOUNT DELETION ----
    // Uses a SECURITY DEFINER Postgres function (see migrations) so it works with
    // the anon key and only ever deletes the caller's own account.
    suspend fun deleteAccount(): Result<Unit> {
        return try {
            currentUserId() ?: return Result.failure(IllegalStateException("Not signed in"))
            client.postgrest.rpc("delete_my_account")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ---- PRIVATE LOVE JOURNAL ----
    suspend fun getJournalEntries(): List<JournalEntry> = try {
        val me = currentUserId() ?: return emptyList()
        client.from("journal_entries").select {
            filter { eq("user_id", me) }
            order("created_at", Order.DESCENDING)
        }.decodeList<JournalEntry>()
    } catch (e: Exception) {
        emptyList()
    }

    suspend fun searchJournal(query: String): List<JournalEntry> {
        if (query.isBlank()) return getJournalEntries()
        val q = query.trim().lowercase()
        return getJournalEntries().filter {
            it.title.lowercase().contains(q) || it.content.lowercase().contains(q)
        }
    }

    suspend fun createJournalEntry(title: String, content: String, mood: String?): Result<Unit> = try {
        val me = currentUserId() ?: return Result.failure(IllegalStateException("Not signed in"))
        client.from("journal_entries").insert(
            mapOf(
                "user_id" to me,
                "title" to title,
                "content" to content,
                "mood" to (mood ?: "")
            )
        )
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateJournalEntry(id: String, title: String, content: String, mood: String?): Result<Unit> = try {
        client.from("journal_entries").update(
            mapOf("title" to title, "content" to content, "mood" to (mood ?: ""))
        ) { filter { eq("id", id) } }
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteJournalEntry(id: String) {
        client.from("journal_entries").delete { filter { eq("id", id) } }
    }

    // ---- DAILY LOVE PROMPTS ----
    suspend fun getPromptAnswers(): List<DailyPromptAnswer> = try {
        val me = currentUserId() ?: return emptyList()
        client.from("daily_prompt_answers").select {
            filter { eq("user_id", me) }
            order("prompt_date", Order.DESCENDING)
        }.decodeList<DailyPromptAnswer>()
    } catch (e: Exception) {
        emptyList()
    }

    suspend fun getPromptAnswerForDate(date: String): DailyPromptAnswer? = try {
        val me = currentUserId() ?: return null
        client.from("daily_prompt_answers").select {
            filter {
                eq("user_id", me)
                eq("prompt_date", date)
            }
        }.decodeSingleOrNull<DailyPromptAnswer>()
    } catch (e: Exception) {
        null
    }

    suspend fun savePromptAnswer(promptKey: String, promptText: String, date: String, answer: String): Result<Unit> = try {
        val me = currentUserId() ?: return Result.failure(IllegalStateException("Not signed in"))
        val existing = getPromptAnswerForDate(date)
        if (existing?.id != null) {
            client.from("daily_prompt_answers").update(
                mapOf("answer" to answer, "prompt_text" to promptText)
            ) { filter { eq("id", existing.id) } }
        } else {
            client.from("daily_prompt_answers").insert(
                mapOf(
                    "user_id" to me,
                    "prompt_key" to promptKey,
                    "prompt_text" to promptText,
                    "answer" to answer,
                    "prompt_date" to date
                )
            )
        }
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deletePromptAnswer(id: String) {
        client.from("daily_prompt_answers").delete { filter { eq("id", id) } }
    }

    // ---- LOVE RECOVERY ACTIVITIES ----
    suspend fun getRecoveryCompletions(): List<RecoveryCompletion> = try {
        val me = currentUserId() ?: return emptyList()
        client.from("recovery_completions").select {
            filter { eq("user_id", me) }
            order("completed_at", Order.DESCENDING)
        }.decodeList<RecoveryCompletion>()
    } catch (e: Exception) {
        emptyList()
    }

    suspend fun completeRecoveryActivity(activityKey: String, title: String, category: String): Result<Unit> = try {
        val me = currentUserId() ?: return Result.failure(IllegalStateException("Not signed in"))
        val existing = client.from("recovery_completions").select(Columns.raw("id")) {
            filter {
                eq("user_id", me)
                eq("activity_key", activityKey)
            }
        }.decodeList<Map<String, String>>()
        if (existing.isEmpty()) {
            client.from("recovery_completions").insert(
                mapOf(
                    "user_id" to me,
                    "activity_key" to activityKey,
                    "activity_title" to title,
                    "category" to category
                )
            )
        }
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun undoRecoveryActivity(activityKey: String) {
        val me = currentUserId() ?: return
        client.from("recovery_completions").delete {
            filter {
                eq("user_id", me)
                eq("activity_key", activityKey)
            }
        }
    }

    // ---- EMOTIONAL CHECK-INS ----
    suspend fun getCheckins(): List<EmotionalCheckin> = try {
        val me = currentUserId() ?: return emptyList()
        client.from("emotional_checkins").select {
            filter { eq("user_id", me) }
            order("created_at", Order.DESCENDING)
            limit(100)
        }.decodeList<EmotionalCheckin>()
    } catch (e: Exception) {
        emptyList()
    }

    suspend fun saveCheckin(mood: String, note: String): Result<Unit> = try {
        val me = currentUserId() ?: return Result.failure(IllegalStateException("Not signed in"))
        client.from("emotional_checkins").insert(
            mapOf("user_id" to me, "mood" to mood, "note" to note)
        )
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    // ---- LOVE JOURNEY STATS ----
    suspend fun getJourneyStats(): JourneyStats = try {
        val prompts = getPromptAnswers()
        val journal = getJournalEntries()
        val recovery = getRecoveryCompletions()
        val checkins = getCheckins()
        val activeDates = buildSet {
            prompts.forEach { it.prompt_date.take(10).let { d -> if (d.isNotBlank()) add(d) } }
            journal.forEach { it.created_at.take(10).let { d -> if (d.isNotBlank()) add(d) } }
            checkins.forEach { it.created_at.take(10).let { d -> if (d.isNotBlank()) add(d) } }
        }
        JourneyStats(
            promptAnswers = prompts.size,
            journalEntries = journal.size,
            recoveryCompletions = recovery.size,
            checkins = checkins.size,
            recoveryTotal = RecoveryCatalog.ALL.size,
            streak = computeStreak(activeDates)
        )
    } catch (e: Exception) {
        JourneyStats(recoveryTotal = RecoveryCatalog.ALL.size)
    }

    private fun computeStreak(dates: Set<String>): Int {
        if (dates.isEmpty()) return 0
        val fmt = java.time.format.DateTimeFormatter.ISO_LOCAL_DATE
        var day = java.time.LocalDate.now()
        // Allow the streak to count from today or yesterday.
        if (!dates.contains(day.format(fmt))) {
            val yesterday = day.minusDays(1)
            if (!dates.contains(yesterday.format(fmt))) return 0
            day = yesterday
        }
        var count = 0
        while (dates.contains(day.format(fmt))) {
            count++
            day = day.minusDays(1)
        }
        return count
    }

    // ---- STORAGE ----
    suspend fun uploadAvatar(bytes: ByteArray, name: String): String? = try {
        client.storage.from("avatars").upload(name, bytes) { upsert = true }
        client.storage.from("avatars").publicUrl(name)
    } catch (e: Exception) {
        null
    }

    suspend fun uploadPostMedia(bytes: ByteArray, name: String): String? = try {
        client.storage.from("post-media").upload(name, bytes) { upsert = true }
        client.storage.from("post-media").publicUrl(name)
    } catch (e: Exception) {
        null
    }
}
