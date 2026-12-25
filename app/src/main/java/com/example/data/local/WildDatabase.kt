package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.model.PersonaId
import com.example.model.PromptCategory

@Database(
    entities = [
        ConversationEntity::class,
        MessageEntity::class,
        MemoryEntity::class,
        PromptTemplateEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class WildDatabase : RoomDatabase() {
    abstract fun wildDao(): WildDao

    companion object {
        @Volatile
        private var instance: WildDatabase? = null

        fun getInstance(context: Context): WildDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    WildDatabase::class.java,
                    "wild_ai_local.db"
                ).build().also { instance = it }
            }
        }

        val builtInPromptTemplates: List<PromptTemplateEntity> = listOf(
            PromptTemplateEntity(
                title = "Morning Focus Brief",
                promptBody = "Turn my rough task list into a calm 3-block schedule with one clear win for this morning.",
                category = PromptCategory.FOCUS.name,
                personaId = PersonaId.STRATEGIST.name,
                isBuiltIn = true
            ),
            PromptTemplateEntity(
                title = "5 Fresh Hooks",
                promptBody = "Give me 5 punchy opening lines for a short post about building something creative from scratch.",
                category = PromptCategory.CREATE.name,
                personaId = PersonaId.CREATOR.name,
                isBuiltIn = true
            ),
            PromptTemplateEntity(
                title = "Debug Checklist",
                promptBody = "Walk me through a clean, step-by-step checklist to isolate an intermittent crash or UI bug.",
                category = PromptCategory.CODE.name,
                personaId = PersonaId.CODER.name,
                isBuiltIn = true
            ),
            PromptTemplateEntity(
                title = "Two-Minute Reset",
                promptBody = "Help me slow down with a quick check-in: what drained my energy, what worked, and one gentle next step.",
                category = PromptCategory.LIFE.name,
                personaId = PersonaId.COACH.name,
                isBuiltIn = true
            ),
            PromptTemplateEntity(
                title = "Rewrite Shorter",
                promptBody = "Trim this message so it sounds warm, confident, and easy to read in under 10 seconds.",
                category = PromptCategory.CREATE.name,
                personaId = PersonaId.COMPANION.name,
                isBuiltIn = true
            ),
            PromptTemplateEntity(
                title = "Decision Matrix",
                promptBody = "Compare my two options across effort, upside, risk, and how I'll feel about it in six months.",
                category = PromptCategory.FOCUS.name,
                personaId = PersonaId.STRATEGIST.name,
                isBuiltIn = true
            )
        )
    }
}
