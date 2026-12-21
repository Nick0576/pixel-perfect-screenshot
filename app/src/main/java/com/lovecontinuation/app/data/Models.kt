package com.lovecontinuation.app.data

import kotlinx.serialization.Serializable

@Serializable
data class Profile(
    val id: String,
    val username: String,
    val display_name: String = "",
    val bio: String = "",
    val avatar_url: String? = null,
    val created_at: String = "",
    val theme: String? = null
)

@Serializable
data class Post(
    val id: String? = null,
    val user_id: String,
    val content: String,
    val media_url: String? = null,
    val media_type: String? = null,
    val created_at: String = "",
    // joined fields
    val author: Profile? = null,
    val like_count: Int = 0,
    val comment_count: Int = 0,
    val liked_by_me: Boolean = false
)

@Serializable
data class Like(
    val user_id: String,
    val post_id: String,
    val created_at: String = ""
)

@Serializable
data class Comment(
    val id: String? = null,
    val post_id: String,
    val parent_id: String? = null,
    val user_id: String,
    val content: String,
    val created_at: String = "",
    val author: Profile? = null
)

@Serializable
data class Follow(
    val follower_id: String,
    val following_id: String,
    val created_at: String = ""
)

@Serializable
data class Message(
    val id: String? = null,
    val sender_id: String,
    val recipient_id: String,
    val content: String,
    val created_at: String = "",
    val media_type: String? = null,
    val read: Boolean = false
)

@Serializable
data class LoveAnswer(
    val user_id: String,
    val answers: List<Int>,
    val started_at: String? = null,
    val updated_at: String = ""
)

@Serializable
data class Protest(
    val id: String? = null,
    val user_id: String,
    val title: String,
    val message: String,
    val category: String,
    val anonymous: Boolean = false,
    val created_at: String = "",
    val author: Profile? = null,
    val support_count: Int = 0,
    val supported_by_me: Boolean = false,
    val comment_count: Int = 0
)

@Serializable
data class ProtestSupport(
    val user_id: String,
    val protest_id: String,
    val created_at: String = ""
)

@Serializable
data class ProtestComment(
    val id: String? = null,
    val protest_id: String,
    val parent_id: String? = null,
    val user_id: String,
    val content: String,
    val created_at: String = "",
    val author: Profile? = null
)

@Serializable
data class LoveStory(
    val id: String? = null,
    val user_id: String,
    val title: String,
    val content: String,
    val created_at: String = "",
    val author: Profile? = null,
    val support_count: Int = 0,
    val supported_by_me: Boolean = false,
    val comment_count: Int = 0
)

@Serializable
data class StorySupport(
    val user_id: String,
    val story_id: String,
    val created_at: String = ""
)

@Serializable
data class StoryComment(
    val id: String? = null,
    val story_id: String,
    val parent_id: String? = null,
    val user_id: String,
    val content: String,
    val created_at: String = "",
    val author: Profile? = null
)

@Serializable
data class Block(
    val blocker_id: String,
    val blocked_id: String,
    val created_at: String = ""
)

@Serializable
data class Report(
    val id: String? = null,
    val reporter_id: String,
    val target_type: String,
    val target_id: String,
    val reason: String,
    val created_at: String = ""
)

@Serializable
data class AppNotification(
    val id: String? = null,
    val user_id: String,
    val type: String,
    val actor_id: String? = null,
    val target_id: String? = null,
    val content: String,
    val read: Boolean = false,
    val created_at: String = ""
)

// ---- LOVE CONTINUATION: RECOVERY, JOURNAL, PROMPTS, JOURNEY ----

/** A private journal entry. Never shown in the public community feed. */
@Serializable
data class JournalEntry(
    val id: String? = null,
    val user_id: String,
    val title: String = "",
    val content: String,
    val mood: String? = null,
    val created_at: String = "",
    val updated_at: String = ""
)

/** A saved answer to a daily love prompt. Private to the author. */
@Serializable
data class DailyPromptAnswer(
    val id: String? = null,
    val user_id: String,
    val prompt_key: String,
    val prompt_text: String,
    val answer: String,
    val prompt_date: String,
    val created_at: String = "",
    val updated_at: String = ""
)

/** A completed love-recovery activity. */
@Serializable
data class RecoveryCompletion(
    val id: String? = null,
    val user_id: String,
    val activity_key: String,
    val activity_title: String,
    val category: String,
    val completed_at: String = ""
)

/** A private emotional check-in. */
@Serializable
data class EmotionalCheckin(
    val id: String? = null,
    val user_id: String,
    val mood: String,
    val note: String = "",
    val created_at: String = ""
)

/** Aggregated, real progress data used by the Love Journey dashboard. */
data class JourneyStats(
    val promptAnswers: Int = 0,
    val journalEntries: Int = 0,
    val recoveryCompletions: Int = 0,
    val checkins: Int = 0,
    val recoveryTotal: Int = 0,
    val streak: Int = 0
)

object RecoveryCatalog {
    data class Activity(val key: String, val title: String, val prompt: String)

    val CATEGORIES: List<Pair<String, List<Activity>>> = listOf(
        "Heartbreak Reflection" to listOf(
            Activity("hb_1", "Name what hurts", "Write down the specific feelings you carry today. Naming them makes them smaller."),
            Activity("hb_2", "What I miss vs. what I need", "List what you miss, then list what you truly need. Notice the difference."),
            Activity("hb_3", "Release the story", "Finish this sentence in one paragraph: 'The story I keep replaying is...'")
        ),
        "Self-Love Exercises" to listOf(
            Activity("sl_1", "Speak to yourself kindly", "Write one sentence you would say to a close friend in your situation — then say it to yourself."),
            Activity("sl_2", "Three things you like about you", "List three qualities you appreciate in yourself today."),
            Activity("sl_3", "Care ritual", "Choose one small act of care for yourself today and do it.")
        ),
        "Emotional Check-ins" to listOf(
            Activity("ec_1", "How am I, right now?", "Take three slow breaths and describe your mood in a single honest word."),
            Activity("ec_2", "Body scan", "Where do you feel tension? Breathe into that place and release it.")
        ),
        "Letting-Go Activities" to listOf(
            Activity("lg_1", "The unsent letter", "Write the letter you will not send. Say everything you need to say."),
            Activity("lg_2", "Return what isn't yours", "Write down one thing you have been carrying that was never your responsibility.")
        ),
        "Gratitude Exercises" to listOf(
            Activity("gr_1", "Three good things", "Name three things that went well today, however small."),
            Activity("gr_2", "Thank your past self", "Thank yourself for something you did that helped you survive and grow.")
        ),
        "Personal Growth Reflections" to listOf(
            Activity("pg_1", "One lesson learned", "What is one thing this chapter taught you about yourself?"),
            Activity("pg_2", "A small next step", "Name one tiny step toward the person you are becoming.")
        ),
        "Relationship Reflection" to listOf(
            Activity("rr_1", "What healthy love looks like", "Describe three qualities of a healthy relationship you want to build."),
            Activity("rr_2", "Boundaries I want", "Write one boundary you want to honor in your next relationship.")
        )
    )

    val ALL: List<Activity> = CATEGORIES.flatMap { it.second }

    fun find(key: String): Activity? = ALL.firstOrNull { it.key == key }
}

object PromptCatalog {
    /** Encouraging message rotated by day of year. */
    val ENCOURAGEMENTS = listOf(
        "You are allowed to take up space while you heal.",
        "Healing is not linear — every small step still counts.",
        "Your worth was never defined by someone else's love.",
        "Be as gentle with yourself as you would be with a friend.",
        "The love you are looking for can begin with you.",
        "It is okay to feel everything you feel today.",
        "You are becoming someone you will be proud of.",
        "Missing someone does not mean you must go back.",
        "Slow progress is still progress.",
        "You survived harder days than this one.",
        "Your heart is still capable of beautiful things.",
        "Today, choose yourself — even a little."
    )

    /** Daily private journal prompts. */
    val PROMPTS = listOf(
        "What does love mean to you?",
        "What have you learned from your previous relationship?",
        "What makes you feel appreciated?",
        "What would you tell your past self?",
        "What does a healthy relationship look like?",
        "What kind of love do you want to experience?",
        "What makes you feel safe and understood?",
        "What are you grateful for in your life right now?",
        "How do you want to be loved?",
        "What boundary do you want to honor going forward?",
        "What is one small act of self-love you can do today?",
        "Who or what has helped you grow this year?"
    )

    fun encouragementFor(dayOfYear: Int): String = ENCOURAGEMENTS[dayOfYear % ENCOURAGEMENTS.size]

    fun promptFor(dayOfYear: Int): Pair<String, String> {
        val idx = dayOfYear % PROMPTS.size
        return "prompt_$idx" to PROMPTS[idx]
    }
}

object LoveModeConstants {
    val QUESTIONS = listOf(
        "Do you believe in true love?",
        "Do you believe love can last forever?",
        "Do you believe in love at first sight?",
        "Can love grow over time?",
        "Can two best friends fall in love?",
        "Is trust important in love?",
        "Is communication important in a relationship?",
        "Can long-distance love work?",
        "Can love survive without trust?",
        "Can someone fall in love more than once?",
        "Can love change a person?",
        "Is forgiveness important in love?",
        "Should couples always be honest with each other?",
        "Can opposites fall in love?",
        "Can love make people happier?",
        "Can love survive difficult times?",
        "Is loyalty important in a relationship?",
        "Can friendship become love?",
        "Can love exist without a relationship?",
        "Is love worth taking a risk for? ❤️"
    )

    const val DONATE_URL = "https://zappfiles.com/r/rK5zOMxn5MAnweARKJVOVQ"

    val PROTEST_CATEGORIES = listOf(
        "Second Chance",
        "Still in Love",
        "Relationship Recovery",
        "Apology",
        "Reconciliation",
        "Hope"
    )
}
