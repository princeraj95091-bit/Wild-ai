package com.example.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppTab
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.util.SpeechController

@Composable
fun WildApp(viewModel: WildViewModel) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val speechController = remember(context) { SpeechController(context) }

    DisposableEffect(speechController) {
        onDispose { speechController.release() }
    }

    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val messages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val streamingPreview by viewModel.streamingPreview.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val activePersona by viewModel.activePersona.collectAsStateWithLifecycle()
    val responseDepth by viewModel.responseDepth.collectAsStateWithLifecycle()
    val composerText by viewModel.composerText.collectAsStateWithLifecycle()
    val pendingImageUri by viewModel.pendingImageUri.collectAsStateWithLifecycle()
    val followUpSuggestions by viewModel.followUpSuggestions.collectAsStateWithLifecycle()
    val filteredConversations by viewModel.filteredConversations.collectAsStateWithLifecycle()
    val allConversations by viewModel.allConversations.collectAsStateWithLifecycle()
    val historyQuery by viewModel.historyQuery.collectAsStateWithLifecycle()
    val historyFilter by viewModel.historyFilter.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val prompts by viewModel.promptTemplates.collectAsStateWithLifecycle()
    val speakingMessageId by speechController.speakingMessageId.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is WildUiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                is WildUiEvent.ShareText -> {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, event.title)
                        putExtra(Intent.EXTRA_TEXT, event.text)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, event.title))
                }
                is WildUiEvent.AutoSpeak -> {
                    speechController.speak(event.messageId, event.text, event.rate)
                }
            }
        }
    }

    BackHandler(enabled = currentTab != AppTab.CHAT) {
        viewModel.selectTab(AppTab.CHAT)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useRail = maxWidth >= 600.dp

        val screenContent: @Composable (Modifier) -> Unit = { contentModifier ->
            Box(
                modifier = contentModifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                when (currentTab) {
                    AppTab.CHAT -> ChatScreen(
                        messages = messages,
                        streamingPreview = streamingPreview,
                        isGenerating = isGenerating,
                        isLiveAiConnected = viewModel.isLiveAiConnected,
                        activePersona = activePersona,
                        responseDepth = responseDepth,
                        userName = preferences.displayName,
                        activeMemoryCount = memories.count { it.isEnabled },
                        composerText = composerText,
                        pendingImageUri = pendingImageUri,
                        followUpSuggestions = followUpSuggestions,
                        speakingMessageId = speakingMessageId,
                        onComposerTextChange = viewModel::updateComposerText,
                        onPendingImageSelected = viewModel::setPendingImageUri,
                        onVoiceResult = viewModel::appendVoiceText,
                        onVoiceUnavailable = {
                            viewModel.notifyMessage("Voice input is unavailable on this device")
                        },
                        onSend = { viewModel.sendMessage() },
                        onLaunchPrompt = viewModel::launchPrompt,
                        onStopGenerating = viewModel::stopGeneration,
                        onRegenerate = viewModel::regenerateLastReply,
                        onNewChat = viewModel::startNewChat,
                        onSelectPersona = viewModel::selectPersona,
                        onSelectDepth = viewModel::selectResponseDepth,
                        onToggleStar = viewModel::toggleStarMessage,
                        onSpeakMessage = { id, text ->
                            speechController.speak(id, text, preferences.speechRate)
                        },
                        onStopSpeaking = { speechController.stop() },
                        onCopyText = { viewModel.notifyMessage("Copied to clipboard") },
                        onOpenMemories = { viewModel.selectTab(AppTab.STUDIO) },
                        onOpenSettings = { viewModel.selectTab(AppTab.SETTINGS) }
                    )

                    AppTab.HISTORY -> HistoryScreen(
                        conversations = filteredConversations,
                        query = historyQuery,
                        activeFilter = historyFilter,
                        onQueryChange = viewModel::updateHistoryQuery,
                        onFilterSelected = viewModel::selectHistoryFilter,
                        onOpenConversation = viewModel::openConversation,
                        onNewChat = viewModel::startNewChat,
                        onTogglePin = viewModel::togglePin,
                        onRenameConversation = viewModel::renameConversation,
                        onShareConversation = viewModel::shareConversation,
                        onDeleteConversation = viewModel::deleteConversation
                    )

                    AppTab.STUDIO -> StudioScreen(
                        memories = memories,
                        prompts = prompts,
                        onAddMemory = viewModel::addMemory,
                        onToggleMemory = viewModel::toggleMemory,
                        onDeleteMemory = viewModel::deleteMemory,
                        onAddPrompt = viewModel::addPromptTemplate,
                        onDeletePrompt = viewModel::deletePromptTemplate,
                        onRunPrompt = viewModel::launchPrompt
                    )

                    AppTab.SETTINGS -> SettingsScreen(
                        preferences = preferences,
                        isLiveAiConnected = viewModel.isLiveAiConnected,
                        conversationCount = allConversations.size,
                        onSaveDisplayName = viewModel::updateDisplayName,
                        onSelectTheme = viewModel::updateThemeMode,
                        onSelectDefaultPersona = viewModel::updateDefaultPersona,
                        onToggleAutoSpeak = viewModel::updateAutoSpeak,
                        onSpeechRateChange = viewModel::updateSpeechRate,
                        onExportChats = viewModel::exportAllChats,
                        onClearAllChats = viewModel::clearAllChats
                    )
                }
            }
        }

        if (useRail) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                    screenContent(Modifier.weight(1f))
                }
            }
        } else {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        tonalElevation = 0.dp
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                screenContent(Modifier.padding(innerPadding))
            }
        }
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.CHAT -> if (selected) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome
    AppTab.HISTORY -> if (selected) Icons.Rounded.Forum else Icons.Outlined.Forum
    AppTab.STUDIO -> if (selected) Icons.Rounded.Tune else Icons.Outlined.Tune
    AppTab.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
}
