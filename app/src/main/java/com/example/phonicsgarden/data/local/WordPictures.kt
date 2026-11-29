package com.example.phonicsgarden.data.local

/**
 * Emoji "pictures" for the words used in Feed the Monster.
 *
 * This doubles as a child-safety allowlist: a word is only ever shown to a child if it has an
 * entry here. Words fetched from the network that are not in this map are never displayed.
 */
object WordPictures {
    val emoji: Map<String, String> = mapOf(
        "sun" to "☀️", "sock" to "🧦", "snake" to "🐍",
        "ant" to "🐜", "apple" to "🍎",
        "tiger" to "🐯", "tent" to "⛺", "tree" to "🌳",
        "pig" to "🐷", "pen" to "🖊️", "pizza" to "🍕",
        "iguana" to "🦎",
        "net" to "🥅", "nut" to "🥜", "nose" to "👃",
        "moon" to "🌙", "mouse" to "🐭", "milk" to "🥛",
        "dog" to "🐶", "duck" to "🦆", "drum" to "🥁",
        "goat" to "🐐", "grapes" to "🍇", "gift" to "🎁",
        "octopus" to "🐙", "orange" to "🍊", "owl" to "🦉",
        "cat" to "🐱", "cow" to "🐄", "car" to "🚗",
        "kite" to "🪁", "key" to "🔑", "kangaroo" to "🦘",
        "egg" to "🥚", "elephant" to "🐘",
        "umbrella" to "☂️",
        "rabbit" to "🐰", "rainbow" to "🌈", "ring" to "💍",
        "hat" to "🎩", "horse" to "🐴", "house" to "🏠",
        "bus" to "🚌", "ball" to "⚽", "bee" to "🐝",
        "fish" to "🐟", "frog" to "🐸", "flower" to "🌸",
        "jet" to "✈️", "jeans" to "👖", "juice" to "🧃", "jacket" to "🧥",
        "lion" to "🦁", "leaf" to "🍃", "lemon" to "🍋", "ladybug" to "🐞",
        "queen" to "👑",
        "van" to "🚐", "volcano" to "🌋", "violin" to "🎻", "vest" to "🦺",
        "watch" to "⌚", "web" to "🕸️", "wolf" to "🐺", "watermelon" to "🍉",
        "yoyo" to "🪀", "yarn" to "🧶", "yacht" to "⛵",
        "zebra" to "🦓",
        // Words for digraphs and long vowels (see leadingSoundOverrides below).
        "chair" to "🪑", "cheese" to "🧀", "chicken" to "🐔", "chocolate" to "🍫",
        "ship" to "🚢", "shoe" to "👟", "sheep" to "🐑", "shell" to "🐚",
        "thumb" to "👍", "thread" to "🧵", "thunder" to "⛈️",
        "whale" to "🐳", "wheat" to "🌾",
        "oil" to "🛢️",
        "acorn" to "🌰", "angel" to "👼", "alien" to "👽",
        "eagle" to "🦅",
        "ice" to "🧊", "ivy" to "🌿",
        "ocean" to "🌊",
        "unicorn" to "🦄", "universe" to "🌌"
    )

    /**
     * Words whose first SOUND is not just their first letter: "chair" starts with the "ch" sound
     * and "ice" with the long "ī". Every other word starts with its first letter's sound.
     */
    val leadingSoundOverrides: Map<String, String> = mapOf(
        "chair" to "ch", "cheese" to "ch", "chicken" to "ch", "chocolate" to "ch", "cherry" to "ch",
        "ship" to "sh", "shoe" to "sh", "sheep" to "sh", "shell" to "sh",
        "thumb" to "th", "thread" to "th", "thunder" to "th",
        "whale" to "wh", "wheat" to "wh",
        "oil" to "oi",
        "acorn" to "ā", "angel" to "ā", "alien" to "ā",
        "eagle" to "ē",
        "ice" to "ī", "ivy" to "ī",
        "ocean" to "ō",
        "unicorn" to "ū", "universe" to "ū"
    )

    /** The sound a word starts with: a letter, a digraph (like "sh") or a long vowel (like "ā"). */
    fun leadingSound(word: String): String = leadingSoundOverrides[word] ?: word.first().toString()

    fun emojiFor(word: String): String? = emoji[word]
}
