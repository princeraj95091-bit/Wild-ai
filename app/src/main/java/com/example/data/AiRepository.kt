package com.example.data

import com.example.model.PersonaId
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

data class AiRequest(
    val prompt: String,
    val persona: PersonaId,
    val depthLabel: String = "Balanced",
    val userName: String = "",
    val activeMemories: List<String> = emptyList(),
    val hasImageAttachment: Boolean = false,
    val conversationTurns: Int = 0
)

/**
 * Single AI boundary for Wild AI.
 * Currently backed by [PlaceholderAiRepository] because Firebase setup was declined.
 * When Firebase AI Logic is enabled later, swap in a Gemini-backed implementation here.
 */
interface AiRepository {
    val isLiveModelConnected: Boolean
    fun streamReply(request: AiRequest): Flow<String>
    fun suggestThreadTitle(firstPrompt: String): String
}

class PlaceholderAiRepository : AiRepository {
    override val isLiveModelConnected: Boolean = false

    override fun suggestThreadTitle(firstPrompt: String): String {
        val cleaned = firstPrompt.replace(Regex("\\s+"), " ").trim()
        if (cleaned.isEmpty()) return "New conversation"
        val words = cleaned.split(" ").take(5).joinToString(" ")
        return words.replaceFirstChar { it.uppercase() }
            .trimEnd('.', ',', '?', '!', ':', ';')
            .take(36)
    }

    override fun streamReply(request: AiRequest): Flow<String> = flow {
        val fullText = buildSampleReply(request)
        val tokens = fullText.split(Regex("(?<=\\s)"))
        delay(200L)
        for (token in tokens) {
            emit(token)
            delay(20L)
        }
    }

    private fun buildSampleReply(request: AiRequest): String {
        val lower = request.prompt.lowercase()
        val greeting = if (request.userName.isNotBlank()) {
            "Hey ${request.userName}"
        } else {
            "Hey there"
        }
        val isQuick = request.depthLabel.equals("Quick", ignoreCase = true)
        val isDeep = request.depthLabel.equals("Deep", ignoreCase = true)

        val attachmentNote = if (request.hasImageAttachment) {
            "\n\nPhoto attachment detected: your image is safely attached in this local thread. Live multimodal analysis requires enabling Firebase AI Logic."
        } else {
            ""
        }

        val memoryNote = if (request.activeMemories.isNotEmpty()) {
            val preview = request.activeMemories.take(2).joinToString(" • ")
            "\n\nActive local memory context (${request.activeMemories.size}): $preview"
        } else {
            ""
        }

        val body = when {
            request.persona == PersonaId.ADVISOR ||
                listOf("advice", "decide", "decision", "career", "choose", "should i", "option", "dilemma", "study").any { it in lower } -> {
                if (isQuick) {
                    """
                    $greeting — quick ${request.persona.displayName} take:

                    • Focus on reversibility: pick the path that's easier to test for 30 days.
                    • Compare real downside vs upside, not worst-case fear.
                    • Next step: write one tiny experiment you can run this week.
                    """.trimIndent()
                } else {
                    val deepExtra = if (isDeep) {
                        "\n\nDeep check:\n• What would you advise a close friend in this exact spot?\n• Which option keeps more doors open 12 months from now?\n• What single fact would change your mind?"
                    } else ""
                    """
                    $greeting — here's a balanced sample advice breakdown (${request.persona.displayName} • ${request.depthLabel}):

                    • Option A (Stay steady): Lower short-term stress, slower upside.
                    • Option B (Take the leap): Higher learning curve, stronger long-term growth.
                    • Smart middle path: Test Option B on a small scale for 2 weeks before fully committing.
                    • Recommended next step: Jot down your #1 goal for the next 90 days and check which path serves it best.$deepExtra
                    """.trimIndent()
                }
            }

            listOf("plan", "schedule", "day", "priority", "routine").any { it in lower } ->
                """
                $greeting — here's a sample day framework in ${request.persona.displayName} mode (${request.depthLabel}):

                • Block 1 (Focus, 60m): Tackle your highest-impact task while energy is fresh.
                • Break (10m): Step away from screens and hydrate.
                • Block 2 (Progress, 45m): Finish one practical errand or follow-up.
                • Block 3 (Wrap, 20m): Review wins and jot down tomorrow's first step.
                """.trimIndent()

            listOf("idea", "brainstorm", "creative", "hook", "story", "caption").any { it in lower } ->
                """
                $greeting — here are 5 sample sparks from ${request.persona.displayName} mode (${request.depthLabel}):

                1. Tiny Tool: Build a one-screen helper for a task you repeat daily.
                2. Visual Journal: Turn one quick photo a day into a weekly recap card.
                3. Focus Sprint: Pair a 25-minute timer with a one-sentence finish goal.
                4. Contrast Hook: Start with the common habit, then flip the expectation.
                5. Weekend Mini-Lab: Ship version 0.1 in two hours and refine later.
                """.trimIndent()

            listOf("code", "bug", "debug", "error", "kotlin", "app", "state").any { it in lower } ->
                """
                $greeting — here's a sample checklist from ${request.persona.displayName} mode (${request.depthLabel}):

                • Reproduce: Capture the exact input or screen transition that triggers it.
                • Isolate: Confirm state values before and after the action runs.
                • Simplify: Test the smallest single path without extra side effects.
                • Verify: Re-run the full flow and check empty/error states too.
                """.trimIndent()

            listOf("reflect", "evening", "reset", "calm", "stress", "habit").any { it in lower } ->
                """
                $greeting — take a quick breath with this sample check-in:

                1. What's one small thing that went right today?
                2. What drained your focus that you can let go of tonight?
                3. What's one gentle, easy win to start tomorrow with?
                """.trimIndent()

            listOf("hi", "hello", "hey", "wild").any { lower == it || lower.startsWith("$it ") } ->
                """
                $greeting! Welcome to Wild AI in ${request.persona.displayName} mode.

                Try asking for life or decision advice, planning your day, brainstorming ideas, or walking through a checklist. Your threads, memories, and prompts stay saved right on your device!
                """.trimIndent()

            else ->
                """
                $greeting — I received: "${request.prompt.trim().take(120)}"

                Here's a structured sample reply (${request.persona.displayName} • ${request.depthLabel}):
                • Key takeaway: Break this into one clear outcome first.
                • Next action: Write down the smallest concrete step you can test in 10 minutes.
                • Follow-up: Save any detail you want me to keep handy inside Studio → Memories.
                """.trimIndent()
        }

        return "$body$attachmentNote$memoryNote\n\n[Sample Preview — Connect Firebase AI Logic for live Gemini responses]"
    }
}
