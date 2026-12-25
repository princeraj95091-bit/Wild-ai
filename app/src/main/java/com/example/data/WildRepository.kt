package com.example.data

import com.example.data.local.ConversationEntity
import com.example.data.local.MemoryEntity
import com.example.data.local.MessageEntity
import com.example.data.local.PromptTemplateEntity
import com.example.data.local.WildDao
import com.example.data.local.WildDatabase
import kotlinx.coroutines.flow.Flow

class WildRepository(private val dao: WildDao) {
    val conversations: Flow<List<ConversationEntity>> = dao.observeConversations()
    val memories: Flow<List<MemoryEntity>> = dao.observeMemories()
    val promptTemplates: Flow<List<PromptTemplateEntity>> = dao.observePromptTemplates()

    fun observeMessages(conversationId: Long): Flow<List<MessageEntity>> =
        dao.observeMessages(conversationId)

    suspend fun ensureBuiltInPromptsSeeded() {
        if (dao.getPromptTemplateCount() == 0) {
            dao.insertPromptTemplates(WildDatabase.builtInPromptTemplates)
        }
    }

    suspend fun createConversation(title: String, personaId: String): Long =
        dao.insertConversation(
            ConversationEntity(
                title = title.ifBlank { "New conversation" },
                personaId = personaId
            )
        )

    suspend fun getConversation(id: Long): ConversationEntity? = dao.getConversation(id)

    suspend fun renameConversation(id: Long, newTitle: String) {
        val existing = dao.getConversation(id) ?: return
        val cleaned = newTitle.trim().take(60)
        if (cleaned.isNotEmpty()) {
            dao.updateConversation(
                existing.copy(title = cleaned, updatedAt = System.currentTimeMillis())
            )
        }
    }

    suspend fun updateConversationPersona(id: Long, personaId: String) {
        val existing = dao.getConversation(id) ?: return
        dao.updateConversation(existing.copy(personaId = personaId))
    }

    suspend fun togglePinConversation(conversation: ConversationEntity) {
        dao.updateConversation(conversation.copy(isPinned = !conversation.isPinned))
    }

    suspend fun deleteConversation(id: Long) = dao.deleteConversationById(id)

    suspend fun clearAllConversations() = dao.clearAllConversations()

    suspend fun addMessage(
        conversationId: Long,
        role: String,
        content: String,
        personaId: String,
        attachedImageUri: String? = null,
        isSamplePreview: Boolean = false
    ): Long {
        val id = dao.insertMessage(
            MessageEntity(
                conversationId = conversationId,
                role = role,
                content = content,
                personaId = personaId,
                attachedImageUri = attachedImageUri,
                isSamplePreview = isSamplePreview
            )
        )
        val preview = content.replace(Regex("\\s+"), " ").trim().take(90)
        dao.refreshConversationMeta(conversationId, preview)
        return id
    }

    suspend fun updateMessageContent(messageId: Long, conversationId: Long, content: String) {
        dao.updateMessageContent(messageId, content)
        val preview = content.replace(Regex("\\s+"), " ").trim().take(90)
        dao.refreshConversationMeta(conversationId, preview)
    }

    suspend fun toggleStarMessage(message: MessageEntity) {
        dao.setMessageStarred(message.id, !message.isStarred)
        dao.refreshConversationStarred(message.conversationId)
    }

    suspend fun getMessagesSnapshot(conversationId: Long): List<MessageEntity> =
        dao.getMessagesForConversation(conversationId)

    suspend fun getEnabledMemoryTexts(): List<String> =
        dao.getEnabledMemories().map { it.content }

    suspend fun addMemory(content: String, category: String) {
        val cleaned = content.trim()
        if (cleaned.isNotEmpty()) {
            dao.insertMemory(
                MemoryEntity(content = cleaned, category = category, isEnabled = true)
            )
        }
    }

    suspend fun updateMemory(memory: MemoryEntity) {
        dao.updateMemory(memory.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteMemory(id: Long) = dao.deleteMemoryById(id)

    suspend fun addPromptTemplate(title: String, body: String, category: String, personaId: String) {
        if (title.isBlank() || body.isBlank()) return
        dao.insertPromptTemplate(
            PromptTemplateEntity(
                title = title.trim().take(50),
                promptBody = body.trim(),
                category = category,
                personaId = personaId,
                isBuiltIn = false
            )
        )
    }

    suspend fun updatePromptTemplate(template: PromptTemplateEntity) {
        dao.updatePromptTemplate(template)
    }

    suspend fun deletePromptTemplate(id: Long) = dao.deletePromptTemplateById(id)

    suspend fun buildExportTranscript(): String {
        val threads = dao.getAllConversationsSnapshot()
        if (threads.isEmpty()) return "Wild AI Export — No saved conversations yet."
        return buildString {
            appendLine("Wild AI Local Conversation Export")
            appendLine("=================================")
            threads.forEach { thread ->
                appendLine()
                appendLine("## ${thread.title} [${thread.personaId}]")
                val messages = dao.getMessagesForConversation(thread.id)
                messages.forEach { msg ->
                    val speaker = if (msg.role == "user") "You" else "Wild AI"
                    appendLine("$speaker: ${msg.content}")
                    appendLine()
                }
            }
        }.trim()
    }
}
