package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.api.Content
import com.example.api.GeminiRepository
import com.example.api.Part
import com.example.data.ChatDatabase
import com.example.data.ChatMessage
import com.example.data.ChatSession
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class ChatViewModel(application: Application) : AndroidViewModel(application) {
    private val db = ChatDatabase.getDatabase(application)
    private val dao = db.chatDao()

    val sessions: StateFlow<List<ChatSession>> = dao.getAllSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedSessionId = MutableStateFlow<Int?>(null)
    val selectedSessionId: StateFlow<Int?> = _selectedSessionId.asStateFlow()

    val currentSession: StateFlow<ChatSession?> = combine(sessions, _selectedSessionId) { sessionsList, id ->
        sessionsList.find { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val messages: StateFlow<List<ChatMessage>> = _selectedSessionId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList())
            else dao.getMessagesForSession(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    init {
        // Automatically create a default session if there are none on start
        viewModelScope.launch {
            sessions.collect { list ->
                if (list.isEmpty() && _selectedSessionId.value == null) {
                    createNewSession(
                        title = "General AI Assistant",
                        systemRole = "You are a helpful and intelligent AI studio assistant.",
                        temperature = 0.7f
                    )
                } else if (_selectedSessionId.value == null && list.isNotEmpty()) {
                    _selectedSessionId.value = list.first().id
                }
            }
        }
    }

    fun selectSession(sessionId: Int) {
        _selectedSessionId.value = sessionId
    }

    fun createNewSession(title: String, systemRole: String, temperature: Float) {
        viewModelScope.launch {
            val session = ChatSession(
                title = title.ifBlank { "Untitled Session" },
                systemRole = systemRole,
                temperature = temperature
            )
            val id = dao.insertSession(session)
            _selectedSessionId.value = id.toInt()
        }
    }

    fun deleteSession(sessionId: Int) {
        viewModelScope.launch {
            dao.deleteSessionById(sessionId)
            val remaining = dao.getAllSessions().firstOrNull() ?: emptyList()
            if (_selectedSessionId.value == sessionId) {
                _selectedSessionId.value = remaining.firstOrNull()?.id
            }
        }
    }

    fun clearMessages(sessionId: Int) {
        viewModelScope.launch {
            dao.clearMessagesForSession(sessionId)
        }
    }

    fun sendMessage(text: String) {
        val sessionId = _selectedSessionId.value ?: return
        val session = currentSession.value ?: return
        if (text.isBlank()) return

        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            // 1. Insert user message
            val userMsg = ChatMessage(sessionId = sessionId, role = "user", text = text)
            dao.insertMessage(userMsg)

            // 2. Fetch current messages for the API history
            val history = messages.value.map {
                Content(
                    role = if (it.role == "user") "user" else "model",
                    parts = listOf(Part(text = it.text))
                )
            }

            // 3. Request from Gemini API
            val responseText = GeminiRepository.generateResponse(
                prompt = text,
                history = history,
                systemRole = session.systemRole,
                temperature = session.temperature
            )

            // 4. Insert response message
            val responseMsg = ChatMessage(
                sessionId = sessionId,
                role = "model",
                text = responseText
            )
            dao.insertMessage(responseMsg)

            _isLoading.value = false
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }
}
