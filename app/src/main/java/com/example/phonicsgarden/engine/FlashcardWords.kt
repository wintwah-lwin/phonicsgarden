package com.example.phonicsgarden.engine

/**
 * One sound of a word as shown on a flashcard tile. [text] is what is printed on the tile
 * ("sh", "ee", "ck") and [spoken] is what the audio player is asked to say for it.
 */
data class SoundUnit(val text: String, val spoken: String = text) {
    val isVowel: Boolean get() = text.any { it in "aeiou" } && text != "qu"
}

/** A word split into its sounds, with an optional emoji for the card picture. */
data class FlashcardWord(val text: String, val units: List<SoundUnit>, val emoji: String? = null) {
    val soundCount: Int get() = units.size
}

/** How many sounds a word has. The picker shows these as "2-3", "4", "5" and "6+". */
enum class FlashcardLevel(val title: String, val sounds: IntRange) {
    SHORT("2-3", 2..3),
    FOUR("4", 4..4),
    FIVE("5", 5..5),
    LONG("6+", 6..Int.MAX_VALUE);

    fun accepts(word: FlashcardWord): Boolean = word.soundCount in sounds
}

object FlashcardWords {

    /** What the audio player says for tiles that are not a single plain letter. */
    private val spokenFor = mapOf(
        "sh" to "shh", "ch" to "chuh", "th" to "thh", "wh" to "whuh", "ng" to "ng",
        "oo" to "oo", "oi" to "oy", "ou" to "ow",
        "ai" to "ay", "ee" to "ee", "igh" to "eye", "oa" to "oh",
        "ck" to "k", "ll" to "l", "tt" to "t", "bb" to "b", "ss" to "s", "dd" to "d"
    )

    /** Every spoken text the sound player understands, used to check the word list. */
    val playableSounds: Set<String> = ('a'..'z').map { it.toString() }.toSet() + spokenFor.values.toSet()

    /** Every tile a card can show: the 26 letters plus the digraphs and double letters above. */
    val knownTiles: Set<String> = ('a'..'z').map { it.toString() }.toSet() + spokenFor.keys

    /** Builds a card from its tiles; each tile's spoken sound is looked up. */
    fun create(text: String, tiles: List<String>, emoji: String? = null) = FlashcardWord(
        text = text,
        units = tiles.map { SoundUnit(it, spokenFor[it] ?: it) },
        emoji = emoji
    )

    /** "sh i p" becomes three tiles. */
    private fun w(text: String, units: String, emoji: String? = null) =
        create(text, units.split(" "), emoji)

    val all: List<FlashcardWord> = listOf(
        // 2-3 sounds
        w("at", "a t"), w("am", "a m"), w("an", "a n"), w("in", "i n"), w("it", "i t"),
        w("on", "o n"), w("up", "u p", "⬆️"),
        w("cat", "c a t", "🐱"), w("hat", "h a t", "🎩"), w("bat", "b a t", "🦇"),
        w("dog", "d o g", "🐶"), w("log", "l o g", "🪵"), w("sun", "s u n", "☀️"),
        w("bus", "b u s", "🚌"), w("cup", "c u p", "☕"), w("pig", "p i g", "🐷"),
        w("pin", "p i n", "📌"), w("bed", "b e d", "🛏️"), w("pen", "p e n", "🖊️"),
        w("hen", "h e n", "🐔"), w("net", "n e t", "🥅"), w("jam", "j a m", "🍓"),
        w("box", "b o x", "📦"), w("mop", "m o p", "🧹"), w("pot", "p o t", "🍲"),
        w("van", "v a n", "🚐"), w("bug", "b u g", "🐞"), w("pan", "p a n", "🍳"),
        w("ant", "a n t", "🐜"), w("tap", "t a p", "🚰"), w("sit", "s i t", "🪑"),
        w("run", "r u n", "🏃"), w("red", "r e d", "🔴"), w("map", "m a p", "🗺️"),
        w("fox", "f o x", "🦊"), w("web", "w e b", "🕸️"), w("kit", "k i t", "🧰"),
        w("ship", "sh i p", "🚢"), w("chip", "ch i p", "🍟"), w("shop", "sh o p", "🏪"),
        w("fish", "f i sh", "🐟"), w("chin", "ch i n"), w("bath", "b a th", "🛁"),
        w("moon", "m oo n", "🌙"), w("coin", "c oi n", "🪙"), w("tree", "t r ee", "🌳"),
        w("rain", "r ai n", "🌧️"), w("boat", "b oa t", "⛵"), w("night", "n igh t", "🌃"),
        w("king", "k i ng", "🤴"), w("duck", "d u ck", "🦆"), w("sock", "s o ck", "🧦"),
        w("sheep", "sh ee p", "🐑"), w("book", "b oo k", "📖"),

        // 4 sounds
        w("lamp", "l a m p", "💡"), w("jump", "j u m p", "🤸"), w("hand", "h a n d", "✋"),
        w("nest", "n e s t", "🪺"), w("milk", "m i l k", "🥛"), w("desk", "d e s k"),
        w("tent", "t e n t", "⛺"), w("belt", "b e l t"), w("frog", "f r o g", "🐸"),
        w("crab", "c r a b", "🦀"), w("drum", "d r u m", "🥁"), w("flag", "f l a g", "🚩"),
        w("plum", "p l u m"), w("swim", "s w i m", "🏊"), w("step", "s t e p", "👣"),
        w("spot", "s p o t"), w("clap", "c l a p", "👏"), w("stop", "s t o p", "🛑"),
        w("chimp", "ch i m p", "🐒"), w("think", "th i n k", "💭"), w("bench", "b e n ch"),
        w("lunch", "l u n ch", "🍱"), w("bring", "b r i ng"), w("swing", "s w i ng"),
        w("train", "t r ai n", "🚂"), w("snail", "s n ai l", "🐌"), w("spoon", "s p oo n", "🥄"),
        w("cloud", "c l ou d", "☁️"), w("sleep", "s l ee p", "😴"), w("green", "g r ee n", "🟢"),
        w("truck", "t r u ck", "🚚"), w("stick", "s t i ck"), w("shell", "sh e ll", "🐚"),
        w("grass", "g r a ss", "🌱"), w("skin", "s k i n"),

        // 5 sounds
        w("stamp", "s t a m p"), w("drink", "d r i n k", "🥤"), w("plant", "p l a n t", "🪴"),
        w("stand", "s t a n d"), w("spring", "s p r i ng", "🌸"), w("string", "s t r i ng", "🧵"),
        w("splash", "s p l a sh", "💦"), w("scrap", "s c r a p"), w("strap", "s t r a p"),
        w("crunch", "c r u n ch"), w("branch", "b r a n ch", "🌿"), w("clamp", "c l a m p"),
        w("blast", "b l a s t", "💥"), w("trust", "t r u s t"), w("twist", "t w i s t"),
        w("skunk", "s k u n k", "🦨"), w("plump", "p l u m p"), w("crisp", "c r i s p"),
        w("frost", "f r o s t"), w("grunt", "g r u n t"), w("kitten", "k i tt e n", "🐈"),
        w("rabbit", "r a bb i t", "🐰"),

        // 6 or more sounds
        w("sprint", "s p r i n t", "🏃"), w("napkin", "n a p k i n"), w("sunset", "s u n s e t", "🌅"),
        w("bathtub", "b a th t u b", "🛁"), w("laptop", "l a p t o p", "💻"),
        w("hotdog", "h o t d o g", "🌭"), w("magnet", "m a g n e t", "🧲"),
        w("basket", "b a s k e t", "🧺"), w("rocket", "r o c k e t", "🚀"),
        w("helmet", "h e l m e t", "🪖"), w("picnic", "p i c n i c", "🧺"),
        w("backpack", "b a ck p a ck", "🎒"), w("pumpkin", "p u m p k i n", "🎃"),
        w("trumpet", "t r u m p e t", "🎺"), w("blanket", "b l a n k e t"),
        w("plastic", "p l a s t i c"), w("windmill", "w i n d m i ll"),
        w("desktop", "d e s k t o p")
    )

    /** Words for the chosen levels; no levels chosen means every word. */
    fun forLevels(levels: Set<FlashcardLevel>, source: List<FlashcardWord> = all): List<FlashcardWord> =
        if (levels.isEmpty()) source else source.filter { word -> levels.any { it.accepts(word) } }

    fun encode(levels: Collection<FlashcardLevel>): String = levels.sortedBy { it.ordinal }.joinToString(",") { it.name }

    fun decode(encoded: String?): Set<FlashcardLevel> =
        encoded.orEmpty().split(",").mapNotNull { name -> FlashcardLevel.entries.firstOrNull { it.name == name.trim() } }.toSet()
}
