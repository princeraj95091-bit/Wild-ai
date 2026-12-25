package com.example.model

enum class AppTab(val label: String) {
    CHAT("Chat"),
    HISTORY("History"),
    STUDIO("Studio"),
    SETTINGS("Settings")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

enum class PersonaId(
    val displayName: String,
    val tagline: String,
    val shortCode: String,
    val accentHex: Long,
    val systemHint: String
) {
    COMPANION(
        displayName = "Companion",
        tagline = "Warm, thoughtful everyday thinking partner",
        shortCode = "CORE",
        accentHex = 0xFF2CE59B,
        systemHint = "Balanced, warm, concise personal assistant."
    ),
    CODER(
        displayName = "Coder",
        tagline = "Clean architecture, debugging, and logic",
        shortCode = "DEV",
        accentHex = 0xFF56C2FF,
        systemHint = "Technical, structured, step-by-step code guidance."
    ),
    CREATOR(
        displayName = "Creator",
        tagline = "Storytelling, captions, hooks, and fresh angles",
        shortCode = "ART",
        accentHex = 0xFFF5B041,
        systemHint = "Playful, vivid, original brainstorming."
    ),
    STRATEGIST(
        displayName = "Strategist",
        tagline = "Clear roadmaps, tradeoffs, and checklists",
        shortCode = "PLAN",
        accentHex = 0xFFA6E26E,
        systemHint = "Actionable plans, priorities, and measurable steps."
    ),
    COACH(
        displayName = "Coach",
        tagline = "Habits, calm focus, and encouraging accountability",
        shortCode = "FLOW",
        accentHex = 0xFFFF9270,
        systemHint = "Supportive, practical routines and reflection."
    ),
    ADVISOR(
        displayName = "Advisor",
        tagline = "Balanced life, career, and decision guidance",
        shortCode = "GUIDE",
        accentHex = 0xFFFFD166,
        systemHint = "Clear pros, tradeoffs, and practical next steps."
    );

    companion object {
        fun fromId(id: String?): PersonaId =
            entries.firstOrNull { it.name.equals(id, ignoreCase = true) } ?: COMPANION
    }
}

enum class MemoryCategory(val label: String) {
    PREFERENCE("Preference"),
    GOAL("Goal"),
    ROUTINE("Routine"),
    CONTEXT("Context");

    companion object {
        fun fromName(value: String?): MemoryCategory =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: PREFERENCE
    }
}

enum class PromptCategory(val label: String) {
    FOCUS("Focus"),
    CREATE("Create"),
    CODE("Code"),
    LIFE("Life");

    companion object {
        fun fromName(value: String?): PromptCategory =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: FOCUS
    }
}

data class StarterPrompt(
    val title: String,
    val subtitle: String,
    val prompt: String,
    val personaId: PersonaId
)

val DefaultStarters = listOf(
    StarterPrompt(
        title = "Life advice",
        subtitle = "Clear options & honest tradeoffs",
        prompt = "Give me practical advice on deciding between staying in my comfort zone vs trying a new opportunity.",
        personaId = PersonaId.ADVISOR
    ),
    StarterPrompt(
        title = "Plan my day",
        subtitle = "Build a calm, realistic focus schedule",
        prompt = "Help me build a focused, realistic plan for today with three top priorities and short breaks.",
        personaId = PersonaId.STRATEGIST
    ),
    StarterPrompt(
        title = "Brainstorm ideas",
        subtitle = "Spark 5 bold concepts fast",
        prompt = "Give me 5 fresh, practical project ideas I could prototype this weekend.",
        personaId = PersonaId.CREATOR
    ),
    StarterPrompt(
        title = "Evening reset",
        subtitle = "Unwind with a 2-minute reflection",
        prompt = "Guide me through a quick 3-question evening reflection to wrap up today calmly.",
        personaId = PersonaId.COACH
    )
)
