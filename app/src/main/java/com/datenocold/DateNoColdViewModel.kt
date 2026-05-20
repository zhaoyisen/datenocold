package com.datenocold

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DateNoColdUiState(
    val user: AppUser,
    val destination: AppDestination = AppDestination.Home,
    val latestAdvice: Advice? = null,
    val lastRequest: AdviceRequest? = null,
    val busy: Boolean = false,
    val busyLabel: String = "",
    val dataVersion: Int = 0,
)

sealed interface DateNoColdUiEvent {
    data class Toast(val message: String) : DateNoColdUiEvent
}

class DateNoColdViewModel(
    val repository: DateNoColdRepository,
    private val networkMonitor: NetworkMonitor,
) : ViewModel() {
    private val _state = MutableStateFlow(DateNoColdUiState(user = repository.user()))
    val state: StateFlow<DateNoColdUiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<DateNoColdUiEvent>()
    val events: SharedFlow<DateNoColdUiEvent> = _events.asSharedFlow()

    fun setDestination(destination: AppDestination) {
        _state.update { it.copy(destination = destination) }
    }

    fun setLatestAdvice(advice: Advice) {
        _state.update { it.copy(latestAdvice = advice) }
    }

    fun refreshUser() {
        _state.update { it.copy(user = repository.user(), dataVersion = it.dataVersion + 1) }
    }

    fun refreshLocalData() {
        _state.update { it.copy(dataVersion = it.dataVersion + 1) }
    }

    fun saveUser(next: AppUser, toast: String = "已保存") {
        repository.saveUser(next)
        _state.update { it.copy(user = repository.user(), dataVersion = it.dataVersion + 1) }
        sendToast(toast)
    }

    fun syncOfficialModels() {
        if (state.value.busy) return
        val snapshot = state.value.user
        _state.update { it.copy(busy = true, busyLabel = "同步官方模型") }
        viewModelScope.launch {
            val result = runCatching { repository.syncOfficialModels(snapshot) }
            result.onSuccess {
                _state.update {
                    it.copy(
                        user = repository.user(),
                        busy = false,
                        busyLabel = "",
                        dataVersion = it.dataVersion + 1,
                    )
                }
                sendToast("官方模型已同步")
            }.onFailure { error ->
                _state.update { it.copy(busy = false, busyLabel = "") }
                sendToast("同步失败：${friendlyError(error)}")
            }
        }
    }

    fun addFavorite(title: String, content: String, type: String) {
        repository.addFavorite(title, content, type)
        _state.update { it.copy(dataVersion = it.dataVersion + 1) }
        sendToast("已加入收藏")
    }

    fun generateAdvice(type: String, title: String, details: Map<String, String>) {
        val current = state.value
        if (current.busy) return

        dangerousInputReason(details)?.let {
            sendToast(it)
            return
        }

        if (!isAiReady(current.user)) {
            _state.update { it.copy(destination = AppDestination.Mine) }
            sendToast("请先选择官方模型并校验，或配置自定义 API")
            return
        }

        if (!networkMonitor.hasInternet()) {
            sendToast("AI 生成功能暂不可用，可查看历史记录和收藏内容")
            return
        }

        val request = AdviceRequest(type = type, title = title, details = details)
        _state.update { it.copy(lastRequest = request, busy = true, busyLabel = "AI 生成中") }

        viewModelScope.launch {
            val snapshot = state.value.user
            val result = runCatching { repository.generateAdvice(snapshot, type, title, details) }
            result.onSuccess { advice ->
                repository.addGeneration(advice)
                _state.update {
                    it.copy(
                        latestAdvice = advice,
                        busy = false,
                        busyLabel = "",
                        dataVersion = it.dataVersion + 1,
                    )
                }
                sendToast("已生成建议")
            }.onFailure { error ->
                _state.update { it.copy(busy = false, busyLabel = "") }
                sendToast("生成失败：${friendlyError(error)}")
            }
        }
    }

    fun regenerateLatest() {
        val request = state.value.lastRequest
        if (request == null) {
            sendToast("还没有可重新生成的请求")
            return
        }
        generateAdvice(
            request.type,
            request.title,
            request.details + ("重新生成要求" to "保持安全边界和目标不变，换一套表达、行动路径和备选方案。"),
        )
    }

    fun verifyModel(draft: AppUser, modelId: String, thinking: Boolean) {
        if (state.value.busy) return

        repository.saveUser(draft)
        val savedUser = repository.user()
        _state.update { it.copy(user = savedUser) }
        val model = savedUser.aiModels.firstOrNull { it.id == modelId && it.provider == savedUser.aiProviderMode }
        when {
            savedUser.aiProviderMode == AiProviderMode.OFFICIAL && savedUser.serverBaseUrl.isBlank() -> {
                sendToast("官方 AI 服务暂不可用")
                return
            }
            savedUser.aiProviderMode == AiProviderMode.CUSTOM && savedUser.customBaseUrl.isBlank() -> {
                sendToast("请先填写三方 API Base URL")
                return
            }
            savedUser.aiProviderMode == AiProviderMode.CUSTOM && savedUser.customApiKey.isBlank() -> {
                sendToast("请先填写三方 API Key")
                return
            }
            model == null || model.name.isBlank() -> {
                sendToast("请先填写模型名称")
                return
            }
            thinking && !model.supportsThinking -> {
                sendToast("该模型未声明支持思考模式")
                return
            }
        }

        _state.update { it.copy(busy = true, busyLabel = if (thinking) "校验思考模式" else "校验普通模式") }
        viewModelScope.launch {
            val result = runCatching { repository.validateModel(savedUser, model, thinking) }
            result.onSuccess {
                repository.markAiModelVerified(modelId, thinking)
                _state.update {
                    it.copy(
                        user = repository.user(),
                        busy = false,
                        busyLabel = "",
                        dataVersion = it.dataVersion + 1,
                    )
                }
                sendToast(if (thinking) "思考模式校验通过" else "普通模式校验通过")
            }.onFailure { error ->
                _state.update { it.copy(busy = false, busyLabel = "") }
                sendToast("校验失败：${friendlyError(error)}")
            }
        }
    }

    private fun sendToast(message: String) {
        viewModelScope.launch {
            _events.emit(DateNoColdUiEvent.Toast(message))
        }
    }

    class Factory(context: Context) : ViewModelProvider.Factory {
        private val appContext = context.applicationContext

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(DateNoColdViewModel::class.java)) {
                return DateNoColdViewModel(
                    repository = DateNoColdRepository(appContext),
                    networkMonitor = NetworkMonitor(appContext),
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
