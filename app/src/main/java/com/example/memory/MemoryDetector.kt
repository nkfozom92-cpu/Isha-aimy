package com.example.memory

/**
 * Natural language detector, bilingual/trilingual synonym normalizer,
 * and relevance ranker supporting English, Hinglish, and Devanagari Hindi.
 */
object MemoryDetector {

    private val stopWords = setOf(
        "the", "is", "are", "was", "were", "am", "my", "me", "i", "you", "your",
        "a", "an", "to", "of", "in", "on", "for", "with", "about", "that", "this",
        "it", "and", "or", "but", "what", "which", "who", "did", "do", "does",
        "tell", "told", "please", "hey", "isha", "can", "could", "would", "earlier",
        "hai", "hoon", "hu", "tha", "thi", "the", "mera", "meri", "mere", "tum",
        "tumhara", "tujhe", "maine", "mujhe", "kya", "kaun", "kahan", "kab", "kaise",
        "batao", "bata", "bataya", "pehle", "kal", "yaad", "rakhna", "rakh", "isko",
        "is", "baat", "ko", "ke", "ki", "ka", "se", "par", "mein", "me", "woh", "wo",
        "jo", "tha", "bhai", "yaar", "please", "just", "something", "remember",
        "मेरा", "मेरी", "मेरे", "है", "हूँ", "था", "थी", "क्या", "बताओ", "बता",
        "बताया", "याद", "रखना", "रख", "मैंने", "तुझे", "मुझे", "को", "का", "की", "के",
        "पहले", "कल", "वह", "जो", "इस", "बात"
    )

    // Cross-language concept groups so EN, Hinglish, and Hindi retrieve each other seamlessly.
    private val conceptGroups: Map<String, Set<String>> = mapOf(
        "colour" to setOf("color", "colour", "colors", "colours", "rang", "रंग", "shade"),
        "favourite" to setOf("favorite", "favourite", "fav", "pasand", "pasandida", "prefer", "preferred", "love", "पसंद", "फेवरेट"),
        "youtube" to setOf("youtube", "yt", "video", "videos", "channel", "channal", "यूट्यूब", "वीडियो", "चैनल"),
        "project" to setOf("project", "app", "channel", "building", "making", "working", "startup", "bna", "bana", "बना", "प्रोजेक्ट", "काम"),
        "assistant" to setOf("assistant", "isha", "name", "naam", "called", "नाम", "असिस्टेंट", "ईशा"),
        "birthday" to setOf("birthday", "bday", "born", "janamdin", "जन्मदिन"),
        "city" to setOf("city", "live", "living", "stay", "from", "home", "rehta", "rehti", "shahar", "शहर", "रहता", "रहती", "घर"),
        "food" to setOf("food", "dish", "eat", "khana", "खाना", "meal", "snack"),
        "music" to setOf("music", "song", "songs", "gaana", "gana", "playlist", "singer", "संगीत", "गाना"),
        "language" to setOf("language", "bhasha", "भाषा", "speak", "hindi", "hinglish", "english"),
        "app" to setOf("app", "application", "software", "open", "kholna", "ऐप", "खोलना"),
        "goal" to setOf("goal", "dream", "target", "aim", "plan", "lakshya", "लक्ष्य"),
        "blue" to setOf("blue", "neela", "nila", "नीला"),
        "purple" to setOf("purple", "violet", "baingani", "बैंगनी"),
        "red" to setOf("red", "laal", "lal", "लाल"),
        "black" to setOf("black", "kaala", "kala", "काला"),
        "green" to setOf("green", "hara", "हरा"),
        "ai" to setOf("ai", "artificial", "intelligence", "ml", "tech", "coding")
    )

    private val savePatterns = listOf(
        Regex("""(?:remember\s+that|remember\s+this|remember|don't\s+forget\s+that|dont\s+forget\s+that|don't\s+forget|dont\s+forget|save\s+this\s+information|save\s+that|save\s+this|note\s+that)\s*[:,]?\s*(.+)""", RegexOption.IGNORE_CASE),
        Regex("""(?:yaad\s+rakhna(?:\s+ki)?|yaad\s+rakh(?:\s+ki)?|is\s+baat\s+ko\s+yaad\s+rakhna(?:\s+ki)?|isko\s+yaad\s+rakhna(?:\s+ki)?|bhoolna\s+mat(?:\s+ki)?)\s*[:,]?\s*(.+)""", RegexOption.IGNORE_CASE),
        Regex("""(.+?)\s+(?:yaad\s+rakhna|yaad\s+rakh|isko\s+yaad\s+rakhna|is\s+baat\s+ko\s+yaad\s+rakhna|याद\s+रखना|याद\s+रख)\s*[.!?।]*$""", RegexOption.IGNORE_CASE),
        Regex("""(?:याद\s+रखना(?:\s+कि)?|इस\s+बात\s+को\s+याद\s+रखना(?:\s+कि)?|इसको\s+याद\s+रखना(?:\s+कि)?)\s*[:,]?\s*(.+)""")
    )

    private val updatePatterns = listOf(
        Regex("""(?:change|update|modify|set)\s+my\s+(.+?)\s+(?:to|as|=)\s+(.+)""", RegexOption.IGNORE_CASE),
        Regex("""(?:mera|meri|mere)\s+(.+?)\s+(?:badal\s+kar|badalkar|change\s+karke|update\s+karke)\s+(.+?)\s+(?:kar\s+do|kardo|rakh\s+do|hai)?$""", RegexOption.IGNORE_CASE),
        Regex("""(?:ab\s+mera|ab\s+meri)\s+(.+?)\s+(.+?)\s+(?:hai|he)\s*[.!?]*$""", RegexOption.IGNORE_CASE)
    )

    private val deletePatterns = listOf(
        Regex("""(?:forget|delete|remove|erase)\s+(?:my\s+|the\s+|about\s+)?(?:memory\s+(?:of|about)\s+)?(.+)""", RegexOption.IGNORE_CASE),
        Regex("""(.+?)\s+(?:bhool\s+jao|bhul\s+jao|bhool\s+ja|delete\s+kar\s+do|hata\s+do|भूल\s+जाओ|हटा\s+दो)\s*[.!?।]*$""", RegexOption.IGNORE_CASE),
        Regex("""(?:bhool\s+jao|bhul\s+jao|hata\s+do|भूल\s+जाओ)\s+(.+)""", RegexOption.IGNORE_CASE)
    )

    private val recallIndicators = listOf(
        "what is my", "what's my", "whats my", "what kind of", "what did i tell you",
        "did i tell you", "do you remember", "remember what i told", "my favourite",
        "my favorite", "earlier i told", "which app do i prefer", "open my favourite",
        "open my favorite", "mera", "meri", "mere", "maine tujhe", "pehle kya bataya",
        "kal bataya", "yaad hai", "kya hai", "batao", "bata", "मेरा", "मेरी", "मेरे",
        "मैंने तुझे", "पहले क्या बताया", "कल बताया", "याद है"
    )

    fun detectExplicitDirective(userMessage: String): MemoryDirective? {
        val cleaned = userMessage.trim()
            .replace(Regex("""^(?:hey\s+|ok\s+|hi\s+|hello\s+)?isha[,:\s]+""", RegexOption.IGNORE_CASE), "")
            .trim()
        if (cleaned.isEmpty()) return null

        // Check UPDATE first (more specific than SAVE)
        for (pattern in updatePatterns) {
            val match = pattern.find(cleaned)
            if (match != null) {
                val subject = match.groupValues[1].trim().trimEnd('.', '?', '!')
                val newValue = match.groupValues[2].trim().trimEnd('.', '?', '!')
                if (subject.isNotBlank() && newValue.isNotBlank()) {
                    val content = "My $subject is $newValue."
                    return MemoryDirective(
                        action = MemoryActionType.UPDATE,
                        category = inferCategory(content),
                        slotKey = buildSlotKey(subject),
                        content = content,
                        query = subject
                    )
                }
            }
        }

        // Check DELETE / FORGET
        for (pattern in deletePatterns) {
            val match = pattern.find(cleaned)
            if (match != null) {
                val target = match.groupValues[1].trim().trimEnd('.', '?', '!', '।')
                if (target.length >= 3 && !target.equals("this", true) && !target.equals("it", true)) {
                    return MemoryDirective(
                        action = MemoryActionType.DELETE,
                        query = target
                    )
                }
            }
        }

        // Check SAVE / REMEMBER
        for (pattern in savePatterns) {
            val match = pattern.find(cleaned)
            if (match != null) {
                val payload = match.groupValues[1].trim().trimEnd('.', '!', '।')
                if (payload.length >= 3 &&
                    !payload.equals("this", true) &&
                    !payload.equals("that", true) &&
                    !payload.equals("what i told you", true)
                ) {
                    val normalizedContent = payload.replaceFirstChar { it.uppercase() }
                    return MemoryDirective(
                        action = MemoryActionType.SAVE,
                        category = inferCategory(payload),
                        slotKey = buildSlotKey(payload),
                        content = normalizedContent
                    )
                }
            }
        }

        return null
    }

    fun isLikelyRecallQuery(text: String): Boolean {
        val lower = text.lowercase()
        return recallIndicators.any { lower.contains(it) }
    }

    fun detectLanguageHint(text: String): String {
        if (text.any { it in '\u0900'..'\u097F' }) return "hi"
        val lower = text.lowercase()
        val hinglishWords = listOf("mera", "meri", "mere", "yaad", "rakhna", "hai", "kya", "maine", "tujhe", "bataya", "batao", "pehle", "isko", "pasand", "bhool", "jao", "rakh")
        val hits = hinglishWords.count { Regex("""\b$it\b""").containsMatchIn(lower) }
        return if (hits >= 1) "hinglish" else "en"
    }

    fun inferCategory(text: String): MemoryCategory {
        val expanded = expandConcepts(tokenize(text))
        return when {
            expanded.contains("project") || expanded.contains("youtube") -> MemoryCategory.PROJECT
            expanded.contains("favourite") || expanded.contains("colour") ||
                expanded.contains("food") || expanded.contains("music") ||
                expanded.contains("app") -> MemoryCategory.PREFERENCE
            expanded.contains("birthday") || expanded.contains("city") ||
                expanded.contains("goal") || expanded.contains("assistant") -> MemoryCategory.PERSONAL
            else -> MemoryCategory.FACT
        }
    }

    fun buildSlotKey(raw: String): String {
        val tokens = tokenize(raw)
        val concepts = expandConcepts(tokens)
        val primary = when {
            concepts.contains("favourite") && concepts.contains("colour") -> "favourite_colour"
            concepts.contains("youtube") && concepts.contains("project") -> "youtube_project"
            concepts.contains("assistant") && tokens.any { it == "name" || it == "naam" || it == "नाम" || it == "called" } -> "assistant_name"
            concepts.contains("favourite") && concepts.contains("app") -> "favourite_app"
            concepts.contains("favourite") && concepts.contains("food") -> "favourite_food"
            concepts.contains("favourite") && concepts.contains("music") -> "favourite_music"
            concepts.contains("birthday") -> "birthday"
            concepts.contains("city") -> "home_city"
            concepts.contains("goal") -> "personal_goal"
            else -> {
                val stem = tokens.filterNot { it in stopWords }.take(4)
                if (stem.isEmpty()) "memory_${raw.lowercase().hashCode().toUInt()}" else stem.joinToString("_")
            }
        }
        return primary.take(48)
    }

    fun extractKeywords(text: String): List<String> {
        val rawTokens = tokenize(text).filterNot { it in stopWords }
        val expanded = expandConcepts(rawTokens)
        return (rawTokens + expanded).distinct().take(24)
    }

    fun scoreRelevance(query: String, item: MemoryItem): Double {
        val qRaw = tokenize(query).filterNot { it in stopWords }
        if (qRaw.isEmpty()) return 0.0
        val qConcepts = expandConcepts(qRaw)
        val mRaw = (tokenize(item.content) + item.keywords + tokenize(item.slotKey.replace("_", " "))).toSet()
        val mConcepts = expandConcepts(mRaw)

        var score = 0.0
        for (token in qRaw) {
            if (token in mRaw) score += 2.0
            else if (mRaw.any { it.contains(token) || token.contains(it) }) score += 1.0
        }
        for (concept in qConcepts) {
            if (concept in mConcepts) score += 2.5
        }
        if (qRaw.any { it in item.slotKey.split("_") }) {
            score += 1.5
        }
        return score
    }

    fun rankRelevant(query: String, allItems: List<MemoryItem>, maxItems: Int = 5): List<MemoryItem> {
        if (allItems.isEmpty() || query.isBlank()) return emptyList()
        val scored = allItems.map { it to scoreRelevance(query, it) }
            .filter { it.second >= 2.0 }
            .sortedWith(compareByDescending<Pair<MemoryItem, Double>> { it.second }.thenByDescending { it.first.updatedAt })
        if (scored.isNotEmpty()) {
            return scored.take(maxItems).map { it.first }
        }
        // For broad recall prompts like "What did I tell you earlier?" / "Maine tujhe pehle kya bataya tha?"
        val lower = query.lowercase()
        val isBroadRecall = lower.contains("what did i tell") ||
            lower.contains("everything you remember") ||
            lower.contains("pehle kya bataya") ||
            lower.contains("kal bataya") ||
            lower.contains("kya yaad hai") ||
            lower.contains("पहले क्या बताया")
        return if (isBroadRecall) allItems.take(maxItems) else emptyList()
    }

    fun tokenize(text: String): List<String> {
        return text.lowercase()
            .replace(Regex("""[^\p{L}\p{M}\p{N}\s_]"""), " ")
            .split(Regex("""\s+"""))
            .map { it.trim() }
            .filter { it.length >= 2 }
    }

    private fun expandConcepts(tokens: Collection<String>): Set<String> {
        val result = mutableSetOf<String>()
        for (token in tokens) {
            for ((concept, synonyms) in conceptGroups) {
                if (token == concept || token in synonyms) {
                    result.add(concept)
                }
            }
        }
        return result
    }
}
