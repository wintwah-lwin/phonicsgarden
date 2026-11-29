package com.example.phonicsgarden.data.local

data class PhonicsStory(
    val id: Int,
    val title: String,
    val phase: Int,
    val emoji: String,
    val description: String,
    val sentences: List<String>,
    /** An emoji picture for each sentence (same order), so pre-readers can follow the story. */
    val pictures: List<String> = emptyList()
)

object SeedStories {
    val stories = listOf(
        PhonicsStory(
            id = 1,
            title = "Pat and the Cat",
            phase = 1,
            emoji = "🐱",
            description = "Phase 1 story (s, a, t, p, i, n)",
            sentences = listOf(
                "Pat sat on a mat.",
                "A cat sat on a mat.",
                "Pat and a cat sat on a mat!"
            ),
            pictures = listOf("🧒", "🐱", "🧒🐱")
        ),
        PhonicsStory(
            id = 4,
            title = "Tap the Tin",
            phase = 1,
            emoji = "🥫",
            description = "Phase 1 story (s, a, t, p, i, n)",
            sentences = listOf(
                "Pat has a tin.",
                "Pat taps the tin.",
                "Tap, tap, tap!",
                "A pin is in the tin."
            ),
            pictures = listOf("🧒🥫", "👆🥫", "🎶", "📌🥫")
        ),
        PhonicsStory(
            id = 2,
            title = "The Duck on a Drum",
            phase = 2,
            emoji = "🦆",
            description = "Phase 2 story (m, d, g, o, c, k)",
            sentences = listOf(
                "A dog and a duck played.",
                "A dog got in a net.",
                "A duck sat on a drum.",
                "The dog got a nut!"
            ),
            pictures = listOf("🐶🦆", "🐶🥅", "🦆🥁", "🐶🥜")
        ),
        PhonicsStory(
            id = 5,
            title = "Dad and the Pig",
            phase = 2,
            emoji = "🐷",
            description = "Phase 2 story (m, d, g, o, c, k)",
            sentences = listOf(
                "Dad and Mum can dig.",
                "A pig sat on a mat.",
                "The pig can nap in a cot!"
            ),
            pictures = listOf("⛏️", "🐷", "🐷🛏️")
        ),
        PhonicsStory(
            id = 3,
            title = "The Red Bug and the Frog",
            phase = 3,
            emoji = "🐸",
            description = "Phase 3 story (e, u, r, h, b, f)",
            sentences = listOf(
                "A red bug sat in a cup.",
                "A frog sat on a log.",
                "The bug and the frog run in the sun!"
            ),
            pictures = listOf("🐞☕", "🐸🪵", "🐞🐸☀️")
        ),
        PhonicsStory(
            id = 6,
            title = "Ben and the Hen",
            phase = 3,
            emoji = "🐔",
            description = "Phase 3 story (e, u, r, h, b, f)",
            sentences = listOf(
                "Ben has a hen.",
                "The hen can run.",
                "Ben fed the hen a bun!"
            ),
            pictures = listOf("🧒🐔", "🐔💨", "🧒🍞🐔")
        )
    )
}
