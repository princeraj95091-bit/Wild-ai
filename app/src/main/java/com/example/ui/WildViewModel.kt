package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AiRepository
import com.example.data.AiRequest
import com.example.data.PreferencesRepository
import com.example.data.UserPreferences
import com.example.data.WildRepository
import com.example.data.local.ConversationEntity
import com.example.data.local.MemoryEntity
import com.example.data.local.MessageEntity
import com.example.data.local.PromptTemplateEntity
import com.example.model.AppTab
import com.example.model.PersonaId
import com.example.model.ThemeMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ResponseDepth(val label: String, val hint: String) {
    QUICK("Quick", "Crisp, bullet-first replies"),
    BALANCED("Balanced", "Clear structure with examples"),
    DEEP("Deep", "Thorough breakdown & tradeoffs")
}

enum class HistoryFilter(val label: String) {
    ALL("All"),
    PINNED("Pinned"),
    STARRED("Starred")
}

sealed interface WildUiEvent {
    data class ShowMessage(val message: String) : WildUiEvent
    data class ShareText(val title: String, val text: String) : WildUiEvent
    data class AutoSpeak(val messageId: Long, val text: String, val rate: Float) : WildUiEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class WildViewModel(
    private val repository: WildRepository,
    private val aiRepository: AiRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val _currentTab = MutableStateFlow(AppTab.CHAT)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _activeConversationId = MutableStateFlow<Long?>(null)
    val activeConversationId: StateFlow<Long?> = _activeConversationId.asStateFlow()

    private val _activePersona = MutableStateFlow(PersonaId.COMPANION)
    val activePersona: StateFlow<PersonaId> = _activePersona.asStateFlow()

    private val _responseDepth = MutableStateFlow(ResponseDepth.BALANCED)
    val responseDepth: StateFlow<ResponseDepth> = _responseDepth.asStateFlow()

    private val _composerText = MutableStateFlow("")
    val composerText: StateFlow<String> = _composerText.asStateFlow()

    private val _pendingImageUri = MutableStateFlow<String?>(null)
    val pendingImageUri: StateFlow<String?> = _pendingImageUri.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _streamingPreview = MutableStateFlow<String?>(null)
    val streamingPreview: StateFlow<String?> = _streamingPreview.asStateFlow()

    private val _followUpSuggestions = MutableStateFlow<List<String>>(emptyList())
    val followUpSuggestions: StateFlow<List<String>> = _followUpSuggestions.asStateFlow()

    private val _historyQuery = MutableStateFlow("")
    val historyQuery: StateFlow<String> = _historyQuery.asStateFlow()

    private val _historyFilter = MutableStateFlow(HistoryFilter.ALL)
    val historyFilter: StateFlow<HistoryFilter> = _historyFilter.asStateFlow()

    private val _events = MutableSharedFlow<WildUiEvent>()
    val events: SharedFlow<WildUiEvent> = _events.asSharedFlow()

    val isLiveAiConnected: Boolean = aiRepository.isLiveModelConnected

    private var generationJob: Job? = null

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences()
        )

    val allConversations: StateFlow<List<ConversationEntity>> = repository.conversations
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val filteredConversations: StateFlow<List<ConversationEntity>> = combine(
        repository.conversations,
        _historyQuery,
        _historyFilter
    ) { list, query, filter ->
        val trimmed = query.trim().lowercase()
        list.filter { convo ->
            val matchesFilter = when (filter) {
                HistoryFilter.ALL -> true
                HistoryFilter.PINNED -> convo.isPinned
                HistoryFilter.STARRED -> convo.hasStarredMessage
            }
            val matchesQuery = trimmed.isEmpty() ||
                convo.title.lowercase().contains(trimmed) ||
                convo.previewText.lowercase().contains(trimmed)
            matchesFilter && matchesQuery
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val activeMessages: StateFlow<List<MessageEntity>> = _activeConversationId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repository.observeMessages(id)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val memories: StateFlow<List<MemoryEntity>> = repository.memories
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val promptTemplates: StateFlow<List<PromptTemplateEntity>> = repository.promptTemplates
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch {
            repository.ensureBuiltInPromptsSeeded()
        }
        viewModelScope.launch {
            preferencesRepository.preferencesFlow.collect { prefs ->
                if (_activeConversationId.value == null && _composerText.value.isEmpty()) {
                    _activePersona.value = prefs.defaultPersona
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _currentTab.value = tab
    }

    fun updateComposerText(text: String) {
        _composerText.value = text
    }

    fun appendVoiceText(spokenText: String) {
        val cleaned = spokenText.trim()
        if (cleaned.isEmpty()) return
        val current = _composerText.value
        _composerText.value = if (current.isBlank()) cleaned else "$current $cleaned"
    }

    fun setPendingImageUri(uri: String?) {
        _pendingImageUri.value = uri
    }

    fun selectPersona(persona: PersonaId) {
        _activePersona.value = persona
        val convoId = _activeConversationId.value
        if (convoId != null) {
            viewModelScope.launch {
                repository.updateConversationPersona(convoId, persona.name)
            }
        }
    }

    fun selectResponseDepth(depth: ResponseDepth) {
        _responseDepth.value = depth
    }

    fun startNewChat() {
        stopGeneration()
        _activeConversationId.value = null
        _pendingImageUri.value = null
        _composerText.value = ""
        _followUpSuggestions.value = emptyList()
        _activePersona.value = preferences.value.defaultPersona
        _currentTab.value = AppTab.CHAT
    }

    fun openConversation(conversation: ConversationEntity) {
        stopGeneration()
        _activeConversationId.value = conversation.id
        _activePersona.value = PersonaId.fromId(conversation.personaId)
        _pendingImageUri.value = null
        _followUpSuggestions.value = emptyList()
        _currentTab.value = AppTab.CHAT
    }

    fun launchPrompt(prompt: String, personaId: PersonaId? = null) {
        if (personaId != null) {
            _activePersona.value = personaId
        }
        _currentTab.value = AppTab.CHAT
        sendMessage(overridePrompt = prompt)
    }

    fun sendMessage(overridePrompt: String? = null) {
        val text = (overridePrompt ?: _composerText.value).trim()
        val imageUri = if (overridePrompt == null) _pendingImageUri.value else null
        if (text.isEmpty() && imageUri == null) return
        if (_isGenerating.value) return

        val effectivePrompt = if (text.isEmpty()) "Take a look at this photo." else text
        val persona = _activePersona.value
        val depth = _responseDepth.value

        if (overridePrompt == null) {
            _composerText.value = ""
            _pendingImageUri.value = null
        }
        _followUpSuggestions.value = emptyList()

        generationJob = viewModelScope.launch {
            _isGenerating.value = true
            _streamingPreview.value = ""
            try {
                val conversationId = _activeConversationId.value ?: run {
                    val title = aiRepository.suggestThreadTitle(effectivePrompt)
                    val newId = repository.createConversation(title, persona.name)
                    _activeConversationId.value = newId
                    newId
                }

                repository.addMessage(
                    conversationId = conversationId,
                    role = "user",
                    content = effectivePrompt,
                    personaId = persona.name,
                    attachedImageUri = imageUri,
                    isSamplePreview = false
                )

                val existingTurns = repository.getMessagesSnapshot(conversationId).size
                val activeMemoryTexts = repository.getEnabledMemoryTexts()
                val enrichedPrompt = if (depth == ResponseDepth.DEEP) {
                    "$effectivePrompt [Depth: Deep]"
                } else {
                    effectivePrompt
                }

                val request = AiRequest(
                    prompt = enrichedPrompt,
                    persona = persona,
                    userName = preferences.value.displayName,
                    activeMemories = activeMemoryTexts,
                    hasImageAttachment = imageUri != null,
                    conversationTurns = existingTurns
                )

                val buffer = StringBuilder()
                aiRepository.streamReply(request).collect { token ->
                    buffer.append(token)
                    _streamingPreview.value = buffer.toString()
                }

                val finalReply = buffer.toString().trim()
                if (finalReply.isNotEmpty()) {
                    val assistantId = repository.addMessage(
                        conversationId = conversationId,
                        role = "assistant",
                        content = finalReply,
                        personaId = persona.name,
                        isSamplePreview = !aiRepository.isLiveModelConnected
                    )
                    _followUpSuggestions.value = buildFollowUpSuggestions(effectivePrompt, persona)
                    val prefs = preferences.value
                    if (prefs.autoSpeakReplies) {
                        _events.emit(WildUiEvent.AutoSpeak(assistantId, finalReply, prefs.speechRate))
                    }
                }
            } catch (e: CancellationException) {
                val partial = _streamingPreview.value?.trim().orEmpty()
                val convoId = _activeConversationId.value
                if (partial.isNotEmpty() && convoId != null) {
                    repository.addMessage(
                        conversationId = convoId,
                        role = "assistant",
                        content = "$partial\n\n[Stopped]",
                        personaId = persona.name,
                        isSamplePreview = !aiRepository.isLiveModelConnected
                    )
                }
                throw e
            } finally {
                _streamingPreview.value = null
                _isGenerating.value = false
            }
        }
    }

    fun regenerateLastReply() {
        val convoId = _activeConversationId.value ?: return
        if (_isGenerating.value) return
        viewModelScope.launch {
            val messages = repository.getMessagesSnapshot(convoId)
            val lastUser = messages.lastOrNull { it.role == "user" } ?: return@launch
            sendMessage(overridePrompt = lastUser.content)
        }
    }

    fun stopGeneration() {
        generationJob?.cancel()
        generationJob = null
    }

    fun toggleStarMessage(message: MessageEntity) {
        viewModelScope.launch {
            repository.toggleStarMessage(message)
        }
    }

    // History actions
    fun updateHistoryQuery(query: String) {
        _historyQuery.value = query
    }

    fun selectHistoryFilter(filter: HistoryFilter) {
        _historyFilter.value = filter
    }

    fun togglePin(conversation: ConversationEntity) {
        viewModelScope.launch {
            repository.togglePinConversation(conversation)
        }
    }

    fun renameConversation(id: Long, title: String) {
        viewModelScope.launch {
            repository.renameConversation(id, title)
            _events.emit(WildUiEvent.ShowMessage("Conversation renamed"))
        }
    }

    fun deleteConversation(id: Long) {
        viewModelScope.launch {
            repository.deleteConversation(id)
            if (_activeConversationId.value == id) {
                _activeConversationId.value = null
                _followUpSuggestions.value = emptyList()
            }
            _events.emit(WildUiEvent.ShowMessage("Conversation deleted"))
        }
    }

    fun shareConversation(conversation: ConversationEntity) {
        viewModelScope.launch {
            val msgs = repository.getMessagesSnapshot(conversation.id)
            val formatted = buildString {
                appendLine(conversation.title)
                appendLine()
                msgs.forEach { msg ->
                    val label = if (msg.role == "user") "You" else "Wild AI"
                    appendLine("$label: ${msg.content}")
                    appendLine()
                }
            }.trim()
            _events.emit(WildUiEvent.ShareText(conversation.title, formatted))
        }
    }

    // Memories
    fun addMemory(content: String, category: String) {
        viewModelScope.launch {
            repository.addMemory(content, category)
            _events.emit(WildUiEvent.ShowMessage("Saved to Wild memory"))
        }
    }

    fun toggleMemory(memory: MemoryEntity) {
        viewModelScope.launch {
            repository.updateMemory(memory.copy(isEnabled = !memory.isEnabled))
        }
    }

    fun updateMemory(memory: MemoryEntity, content: String, category: String) {
        viewModelScope.launch {
            if (content.isNotBlank()) {
                repository.updateMemory(
                    memory.copy(content = content.trim(), category = category)
                )
            }
        }
    }

    fun deleteMemory(id: Long) {
        viewModelScope.launch {
            repository.deleteMemory(id)
            _events.emit(WildUiEvent.ShowMessage("Memory removed"))
        }
    }

    // Prompt Templates
    fun addPromptTemplate(title: String, body: String, category: String, personaId: String) {
        viewModelScope.launch {
            repository.addPromptTemplate(title, body, category, personaId)
            _events.emit(WildUiEvent.ShowMessage("Prompt saved"))
        }
    }

    fun deletePromptTemplate(id: Long) {
        viewModelScope.launch {
            repository.deletePromptTemplate(id)
            _events.emit(WildUiEvent.ShowMessage("Prompt removed"))
        }
    }

    // Settings
    fun updateDisplayName(name: String) {
        viewModelScope.launch {
            preferencesRepository.setDisplayName(name)
            _events.emit(WildUiEvent.ShowMessage("Profile updated"))
        }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun updateDefaultPersona(persona: PersonaId) {
        viewModelScope.launch {
            preferencesRepository.setDefaultPersona(persona)
            if (_activeConversationId.value == null) {
                _activePersona.value = persona
            }
        }
    }

    fun updateAutoSpeak(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoSpeakReplies(enabled) }
    }

    fun updateSpeechRate(rate: Float) {
        viewModelScope.launch { preferencesRepository.setSpeechRate(rate) }
    }

    fun exportAllChats() {
        viewModelScope.launch {
            val transcript = repository.buildExportTranscript()
            _events.emit(WildUiEvent.ShareText("Wild AI Export", transcript))
        }
    }

    fun clearAllChats() {
        viewModelScope.launch {
            stopGeneration()
            repository.clearAllConversations()
            _activeConversationId.value = null
            _followUpSuggestions.value = emptyList()
            _events.emit(WildUiEvent.ShowMessage("All conversations cleared"))
        }
    }

    fun notifyMessage(message: String) {
        viewModelScope.launch { _events.emit(WildUiEvent.ShowMessage(message)) }
    }

    private fun buildFollowUpSuggestions(prompt: String, persona: PersonaId): List<String> {
        val lower = prompt.lowercase()
        return when {
            "advice" in lower || "decide" in lower || "decision" in lower || "career" in lower -> listOf(
                "Compare the risks of each option",
                "Give me a 7-day low-risk test"
            )
            "plan" in lower || "day" in lower -> listOf(
                "Shorten this to my top 2 priorities",
                "Turn this into a quick evening check-in"
            )
            "idea" in lower || "brainstorm" in lower -> listOf(
                "Pick the simplest idea and outline step 1",
                "Give me 3 bolder variations"
            )
            "code" in lower || "debug" in lower -> listOf(
                "Turn that checklist into a quick test plan",
                "Explain the common root cause"
            )
            else -> when (persona) {
                PersonaId.ADVISOR -> listOf(
                    "Compare the pros and tradeoffs",
                    "What's the smallest test step?"
                )
                PersonaId.STRATEGIST -> listOf(
                    "Break that into 3 action steps",
                    "List the biggest tradeoff"
                )
                PersonaId.CREATOR -> listOf(
                    "Rewrite in a bolder tone",
                    "Give me 3 shorter options"
                )
                else -> listOf(
                    "Summarize that in one sentence",
                    "What should I do next?"
                )
            }
        }
    }
}

class WildViewModelFactory(
    private val repository: WildRepository,
    private val aiRepository: AiRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(WildViewModel::class.java)) {
            return WildViewModel(repository, aiRepository, preferencesRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
