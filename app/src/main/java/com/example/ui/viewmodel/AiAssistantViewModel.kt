package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiTargetContext
import com.example.ai.SavingsAiPromptBuilder
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

sealed interface AiUiState {
    data object Idle : AiUiState
    data class Loading(val activePromptLabel: String) : AiUiState
    data class Streaming(val text: String, val activePromptLabel: String) : AiUiState
    data class Success(val text: String, val activePromptLabel: String) : AiUiState
    data class Error(val message: String, val activePromptLabel: String) : AiUiState
}

class AiAssistantViewModel : ViewModel() {

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            systemInstruction = content {
                text(
                    "Anda adalah Asisten Tabungan Siswa yang membantu guru, petugas sekolah, dan wali kelas mengelola tabungan siswa di Indonesia. " +
                        "Gunakan bahasa Indonesia yang ramah, jelas, rapi, dan memotivasi. " +
                        "Gunakan data angka yang diberikan secara akurat dalam format Rupiah (Rp), dan berikan saran yang realistis serta praktis. " +
                        "Jika diminta draf pesan untuk orang tua atau siswa, tuliskan pesan yang langsung siap disalin dan dikirim."
                )
            }
        )
    }

    private val _uiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null
    private var lastContext: AiTargetContext? = null
    private var lastInstruction: String? = null
    private var lastLabel: String? = null

    fun askAi(
        targetContext: AiTargetContext,
        instruction: String,
        promptLabel: String
    ) {
        val trimmed = instruction.trim()
        if (trimmed.isEmpty()) return

        lastContext = targetContext
        lastInstruction = trimmed
        lastLabel = promptLabel

        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.value = AiUiState.Loading(promptLabel)
            val fullPrompt = SavingsAiPromptBuilder.buildPrompt(
                targetContext = targetContext,
                userInstruction = trimmed
            )
            val accumulatedText = StringBuilder()

            try {
                withTimeout(GENERATION_TIMEOUT_MS) {
                    model.generateContentStream(fullPrompt).collect { chunk ->
                        val chunkText = chunk.text.orEmpty()
                        if (chunkText.isNotEmpty()) {
                            accumulatedText.append(chunkText)
                            _uiState.value = AiUiState.Streaming(
                                text = accumulatedText.toString(),
                                activePromptLabel = promptLabel
                            )
                        }
                    }
                }
                val finalResult = accumulatedText.toString().trim()
                if (finalResult.isNotEmpty()) {
                    _uiState.value = AiUiState.Success(
                        text = finalResult,
                        activePromptLabel = promptLabel
                    )
                } else {
                    _uiState.value = AiUiState.Error(
                        message = "Model AI mengembalikan respons kosong. Silakan coba lagi.",
                        activePromptLabel = promptLabel
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini streaming generation timed out after 60s", e)
                _uiState.value = AiUiState.Error(
                    message = "Permintaan ke Gemini AI melebihi batas waktu 60 detik. Periksa koneksi internet Anda dan coba lagi.",
                    activePromptLabel = promptLabel
                )
            } catch (e: CancellationException) {
                // Preserve cooperative coroutine cancellation
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI Logic generation failed", e)
                _uiState.value = AiUiState.Error(
                    message = e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Gagal mendapatkan respons dari Gemini AI.",
                    activePromptLabel = promptLabel
                )
            }
        }
    }

    fun retryLast() {
        val ctx = lastContext ?: return
        val instruction = lastInstruction ?: return
        val label = lastLabel ?: "Permintaan"
        askAi(ctx, instruction, label)
    }

    fun reset() {
        activeJob?.cancel()
        _uiState.value = AiUiState.Idle
    }

    private companion object {
        const val TAG = "AiAssistantViewModel"
        const val MODEL_NAME = "gemini-3.8-flash"
        const val GENERATION_TIMEOUT_MS = 60_000L
    }
}
