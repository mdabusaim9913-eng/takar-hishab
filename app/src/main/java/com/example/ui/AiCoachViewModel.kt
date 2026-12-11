package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.DashboardSummary
import com.example.data.model.MonthlyRecord
import com.example.data.model.PlanSettings
import com.example.util.BengaliFormat
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "AiCoachViewModel"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class CoachChatMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String
)

sealed interface AiCoachStatus {
    data object Idle : AiCoachStatus
    data object Loading : AiCoachStatus
    data class Streaming(val partialText: String) : AiCoachStatus
    data class Error(val message: String) : AiCoachStatus
}

data class AiCoachUiState(
    val messages: List<CoachChatMessage> = emptyList(),
    val status: AiCoachStatus = AiCoachStatus.Idle
)

class AiCoachViewModel : ViewModel() {

    private val systemPrompt: Content = content {
        text(
            """
            তুমি "টাকার হিসাব" অ্যাপের একজন আন্তরিক, বাস্তববাদী ও দক্ষ বাংলাদেশি ব্যক্তিগত আর্থিক পরামর্শদাতা।
            ব্যবহারকারীর নাম সাইম (বাংলাদেশি)।
            সব উত্তর সম্পূর্ণ সাবলীল বাংলায় দেবে এবং টাকার অঙ্ক ৳ (BDT) দিয়ে লিখবে।
            উত্তর পরিষ্কার, সংক্ষিপ্ত, বুলেট-পয়েন্ট আকারে এবং বাস্তবসম্মত রাখবে যাতে ছোট ফোনের স্ক্রিনে সহজে পড়া যায়।
            কোনো অপ্রয়োজনীয় ইংরেজি বা মার্কডাউন জটিলতা ব্যবহার করবে না।
            """.trimIndent()
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val chatHistory = mutableListOf<Content>()
    private var nextMessageId = 1L

    private val _uiState = MutableStateFlow(AiCoachUiState())
    val uiState: StateFlow<AiCoachUiState> = _uiState.asStateFlow()

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun analyzeMyFinances(
        summary: DashboardSummary,
        records: List<MonthlyRecord>,
        plan: PlanSettings
    ) {
        val questionLabel = "আমার বর্তমান হিসাব ও সঞ্চয় বিশ্লেষণ করে পরামর্শ দাও"
        val promptWithContext = buildFinancialContextPrompt(
            userQuestion = questionLabel,
            summary = summary,
            records = records,
            plan = plan
        )
        sendTurn(displayQuestion = questionLabel, promptPayload = promptWithContext)
    }

    fun sendQuestion(
        question: String,
        summary: DashboardSummary,
        records: List<MonthlyRecord>,
        plan: PlanSettings
    ) {
        val trimmed = question.trim()
        if (trimmed.isEmpty()) return
        val promptPayload = if (chatHistory.isEmpty()) {
            buildFinancialContextPrompt(trimmed, summary, records, plan)
        } else {
            // Include concise fresh totals snapshot in case records changed during session
            """
            [হালনাগাদ তথ্য: মোট জমানো ${BengaliFormat.formatTaka(summary.totalKept)}, মোট সঞ্চয় ${BengaliFormat.formatTaka(summary.totalSavings)}, মোট বিনিয়োগ ${BengaliFormat.formatTaka(summary.totalInvestment)}, জরুরি তহবিল বাকি ${BengaliFormat.formatTaka(summary.emergencyRemaining)}]
            প্রশ্ন: $trimmed
            """.trimIndent()
        }
        sendTurn(displayQuestion = trimmed, promptPayload = promptPayload)
    }

    fun clearConversation() {
        chatHistory.clear()
        _uiState.value = AiCoachUiState()
    }

    private fun sendTurn(displayQuestion: String, promptPayload: String) {
        if (_uiState.value.status is AiCoachStatus.Loading ||
            _uiState.value.status is AiCoachStatus.Streaming
        ) {
            return
        }

        val userMsg = CoachChatMessage(
            id = nextMessageId++,
            isUser = true,
            text = displayQuestion
        )
        _uiState.update { state ->
            state.copy(
                messages = state.messages + userMsg,
                status = AiCoachStatus.Loading
            )
        }

        viewModelScope.launch {
            try {
                val replyText = runWithFallback { model ->
                    _uiState.update { it.copy(status = AiCoachStatus.Loading) }
                    val chat = model.startChat(history = chatHistory.toList())
                    val buffer = StringBuilder()
                    chat.sendMessageStream(promptPayload).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _uiState.update {
                                it.copy(status = AiCoachStatus.Streaming(buffer.toString()))
                            }
                        }
                    }
                    buffer.toString()
                }

                if (replyText.isNotBlank()) {
                    chatHistory.add(content("user") { text(promptPayload) })
                    chatHistory.add(content("model") { text(replyText) })
                    val modelMsg = CoachChatMessage(
                        id = nextMessageId++,
                        isUser = false,
                        text = replyText
                    )
                    _uiState.update { state ->
                        state.copy(
                            messages = state.messages + modelMsg,
                            status = AiCoachStatus.Idle
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(status = AiCoachStatus.Error("মডেল থেকে কোনো উত্তর পাওয়া যায়নি। আবার চেষ্টা করুন।"))
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI request timed out after fallback", e)
                _uiState.update {
                    it.copy(status = AiCoachStatus.Error("উত্তর আসতে বেশি সময় লাগছে। অনুগ্রহ করে আবার চেষ্টা করুন।"))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI generation failed", e)
                val rawMsg = e.localizedMessage.orEmpty()
                val friendlyMsg = if (rawMsg.contains("FirebaseApp", ignoreCase = true)) {
                    "এই APK ফাইলে Firebase কনফিগারেশন (google-services.json) যুক্ত করা হয়নি। AI পরামর্শ ও অনলাইন সিঙ্ক চালু করতে GitHub Secrets-এ GOOGLE_SERVICES_JSON যোগ করে আবার বিল্ড করুন।"
                } else {
                    rawMsg.ifBlank { "AI পরামর্শ আনতে সমস্যা হয়েছে। ইন্টারনেট সংযোগ যাচাই করে আবার চেষ্টা করুন।" }
                }
                _uiState.update {
                    it.copy(status = AiCoachStatus.Error(friendlyMsg))
                }
            }
        }
    }

    private fun buildFinancialContextPrompt(
        userQuestion: String,
        summary: DashboardSummary,
        records: List<MonthlyRecord>,
        plan: PlanSettings
    ): String {
        val recentLines = records.take(6).joinToString("\n") { rec ->
            val extras = if (rec.customExpenses.isNotEmpty()) {
                " [অতিরিক্ত: " + rec.customExpenses.joinToString(", ") { "${it.category} ৳${it.amount}" } + "]"
            } else ""
            "- ${BengaliFormat.monthYearLabel(rec.month, rec.year)}: বেতন ৳${rec.salary}, ভাড়া ৳${rec.rent}, মেস ৳${rec.messFood}, বাড়ি ৳${rec.sentHome}, সঞ্চয় ৳${rec.totalSavings}, বিনিয়োগ ৳${rec.investment}, অন্যান্য ৳${rec.effectiveOtherExpenses}, বাকি ৳${rec.remainingBalance}$extras"
        }

        return """
            সাইমের বর্তমান "টাকার হিসাব" ডেটা:
            - মোট রেকর্ড: ${records.size} মাস
            - মোট বেতন: ৳${summary.totalSalary}
            - মোট সঞ্চয়: ৳${summary.totalSavings}
            - মোট বিনিয়োগ: ৳${summary.totalInvestment}
            - মোট জমানো টাকা (সঞ্চয় + বিনিয়োগ): ৳${summary.totalKept}
            - বাড়িতে পাঠানো মোট টাকা: ৳${summary.totalSentHome}
            - জরুরি তহবিল: ৳${summary.emergencyCurrent} / ৳${summary.emergencyGoal} (${String.format("%.1f", summary.emergencyPercent)}%, বাকি ৳${summary.emergencyRemaining})
            - দীর্ঘমেয়াদী লক্ষ্য: ৳${summary.longTermCurrent} / ৳${summary.longTermGoal} (${String.format("%.2f", summary.longTermPercent)}%)
            - মাসিক পরিকল্পনা: বেতন ৳${plan.monthlySalary}, ভাড়া ৳${plan.roomRent}, মেস ৳${plan.messFood}, বাড়ি ৳${plan.sentHome}, সঞ্চয় ৳${plan.savings}, বিনিয়োগ ৳${plan.investment}
            সাম্প্রতিক মাসসমূহ:
            $recentLines

            সাইমের প্রশ্ন: $userQuestion
        """.trimIndent()
    }
}
