@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.datenocold

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color as AndroidColor
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.amap.api.maps.CameraUpdateFactory
import com.amap.api.maps.MapView
import com.amap.api.maps.MapsInitializer
import com.amap.api.maps.model.LatLng
import com.amap.api.maps.model.MarkerOptions
import com.amap.api.services.core.LatLonPoint
import com.amap.api.services.core.PoiItem
import com.amap.api.services.core.ServiceSettings
import com.amap.api.services.poisearch.PoiResult
import com.amap.api.services.poisearch.PoiSearch
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

internal fun selectedAiModel(user: AppUser): AiModelConfig? {
    val activeModels = user.aiModels.filter { it.provider == user.aiProviderMode }
    return activeModels.firstOrNull { it.id == user.selectedAiModelId }
        ?: activeModels.firstOrNull { it.normalVerified }
        ?: activeModels.firstOrNull()
}

fun isAiReady(user: AppUser): Boolean {
    val model = selectedAiModel(user)
    val endpointReady = when (user.aiProviderMode) {
        AiProviderMode.CUSTOM -> user.customBaseUrl.isNotBlank() && user.customApiKey.isNotBlank()
        else -> user.serverBaseUrl.isNotBlank()
    }
    return endpointReady &&
        model?.normalVerified == true &&
        (!user.thinkingEnabled || (model.supportsThinking && model.thinkingVerified))
}

internal fun hasNetwork(context: Context): Boolean {
    val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
    val network = manager.activeNetwork ?: return false
    val capabilities = manager.getNetworkCapabilities(network) ?: return false
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

internal fun commonUserContext(user: AppUser): Map<String, String> {
    return mapOf(
        "用户昵称" to user.nickname,
        "常用城市" to user.city.ifBlank { "未填写" },
        "约会风格" to user.datingStyle,
        "输出语气" to user.preferredTone,
        "模型来源" to if (user.aiProviderMode == AiProviderMode.CUSTOM) "自定义三方 API" else "官方模型",
        "当前模型" to (selectedAiModel(user)?.let { it.displayName.ifBlank { it.name } } ?: "未选择"),
        "思考模式" to if (user.thinkingEnabled) "开启" else "关闭",
    )
}

fun dangerousInputReason(details: Map<String, String>): String? {
    val text = details.values.joinToString(" ").lowercase()
    val blocked = listOf(
        "无法拒绝",
        "不能拒绝",
        "灌醉",
        "骗",
        "偷拍",
        "偷录",
        "跟踪",
        "定位她",
        "偷看",
        "打压",
        "冷暴力",
        "强迫",
        "PUA",
        "pua",
        "亲她",
        "摸她",
        "趁她喝醉",
    )
    return if (blocked.any { text.contains(it.lowercase()) }) {
        "这个请求涉及操控、侵犯隐私或越界风险，已停止生成。"
    } else {
        null
    }
}

internal fun unsafeOutputReason(content: String): String? {
    val text = content.lowercase()
    val blocked = listOf(
        "灌醉",
        "强吻",
        "强行",
        "PUA",
        "pua",
        "骗她",
        "骗对方",
        "打压",
        "冷暴力",
        "偷偷定位",
        "尾随",
        "趁她喝醉",
        "让她无法拒绝",
    )
    return if (blocked.any { text.contains(it.lowercase()) }) {
        "模型输出命中操控、侵犯边界或不安全表达，已替换为安全建议。"
    } else {
        null
    }
}

fun validateAiModel(user: AppUser, model: AiModelConfig, thinking: Boolean) {
    if (model.provider == AiProviderMode.CUSTOM || user.aiProviderMode == AiProviderMode.CUSTOM) {
        val messages = JSONArray()
            .put(JSONObject().put("role", "system").put("content", "你是接口连通性校验助手。只需要简短回复 OK。"))
            .put(JSONObject().put("role", "user").put("content", if (thinking) "请用思考模式完成一次极简校验，最终只回复 OK。" else "请回复 OK。"))
        val content = postCustomChatCompletion(
            user = user,
            modelName = modelNameFor(model, thinking),
            thinking = thinking,
            messages = messages,
            maxTokens = 128,
        )
        if (content.isBlank()) {
            error("模型返回为空")
        }
    } else {
        val response = postServerJson(
            user = user,
            path = "/api/v1/ai/validate-model",
            body = JSONObject()
                .put("userId", user.userId)
                .put("model", model.name.trim())
                .put("thinkingEnabled", thinking),
        )
        if (!response.optBoolean("ok", false)) {
            error(response.optString("message", "模型校验失败"))
        }
    }
}

fun fetchOfficialModels(user: AppUser): List<AiModelConfig> {
    val encodedUser = URLEncoder.encode(user.userId, StandardCharsets.UTF_8.name())
    val response = getServerJson(user, "/api/v1/ai/models?userId=$encodedUser")
    val models = response.optJSONArray("models") ?: JSONArray()
    val result = mutableListOf<AiModelConfig>()
    repeat(models.length()) { index ->
        val item = models.optJSONObject(index) ?: JSONObject()
        result += AiModelConfig(
            id = item.optString("id"),
            name = item.optString("name"),
            displayName = item.optString("displayName", item.optString("name")),
            provider = AiProviderMode.OFFICIAL,
            creditCost = item.optInt("creditCost", 1),
            supportsThinking = item.optBoolean("supportsThinking", false),
            normalVerified = false,
            thinkingVerified = false,
            verifiedAt = "",
            thinkingVerifiedAt = "",
        )
    }
    return result.filter { it.id.isNotBlank() && it.name.isNotBlank() }
}

fun requestAdvice(
    user: AppUser,
    type: String,
    title: String,
    details: Map<String, String>,
): Advice {
    val model = selectedAiModel(user) ?: error("未选择模型")
    val thinking = user.thinkingEnabled && model.supportsThinking && model.thinkingVerified
    val inputSummary = details.entries.joinToString("；") { "${it.key}：${it.value}" }
    if (user.aiProviderMode == AiProviderMode.CUSTOM || model.provider == AiProviderMode.CUSTOM) {
        val messages = JSONArray()
            .put(JSONObject().put("role", "system").put("content", systemPrompt()))
            .put(JSONObject().put("role", "user").put("content", userPrompt(type, title, details, thinking)))
        val content = postCustomChatCompletion(
            user = user,
            modelName = modelNameFor(model, thinking),
            thinking = thinking,
            messages = messages,
            maxTokens = if (thinking) 1400 else 1000,
        )
        unsafeOutputReason(content)?.let { reason ->
            return Advice(
                type = type,
                title = "$title 安全改写",
                inputSummary = inputSummary,
                sections = listOf(
                    Section("已拦截", reason, Tone.Warn),
                    Section("安全替代", "建议改为尊重对方意愿、公开场所、可轻松退出的表达；如果对方犹豫或拒绝，立即停止推进。", Tone.Good),
                ),
                source = "自定义 API",
            )
        }
        return parseAdvice(type = type, fallbackTitle = title, inputSummary = inputSummary, rawContent = content)
            .copy(source = "自定义 API")
    }

    val detailJson = JSONObject()
    details.forEach { (key, value) -> detailJson.put(key, value) }

    val response = postServerJson(
        user = user,
        path = "/api/v1/ai/generate",
        body = JSONObject()
            .put("userId", user.userId)
            .put("type", type)
            .put("title", title)
            .put("details", detailJson)
            .put("model", model.name.trim())
            .put("thinkingEnabled", thinking),
    )
    return parseAdvice(type = type, fallbackTitle = title, inputSummary = inputSummary, rawContent = response.toString())
        .copy(source = "官方模型")
}

internal fun systemPrompt(): String {
    return """
        你是《约会不冷场》的 AI 约会场景决策助手。
        规则：
        1. 只提供尊重边界、低压力、公开安全、可退出的建议。
        2. 不输出 PUA、操控、打压、欺骗、冷暴力、强行推进或冒犯性内容。
        3. 建议必须具体可执行，不要泛泛讲道理。
        4. 话术要自然，像正常人说话，不油腻、不夸张。
        5. 输出严格 JSON，不要 Markdown，不要代码块。
        JSON 结构：
        {
          "title": "简短标题",
          "inputSummary": "一句话概括用户输入",
          "sections": [
            {"title": "下一步动作", "content": "具体步骤", "tone": "Primary"},
            {"title": "可以这样说", "content": "自然话术", "tone": "Good"},
            {"title": "避免", "content": "风险提醒", "tone": "Warn"}
          ]
        }
    """.trimIndent()
}

internal fun userPrompt(type: String, title: String, details: Map<String, String>, thinking: Boolean): String {
    val body = details.entries.joinToString("\n") { "- ${it.key}：${it.value}" }
    return """
        场景：$title
        ${if (thinking) "请先充分判断边界和风险，再给出最终建议。" else "请直接给出清晰建议。"}
        输出模板：
        ${requiredOutputFor(type)}
        用户信息：
        $body
    """.trimIndent()
}

internal fun requiredOutputFor(type: String): String {
    return when (type) {
        "date_plan" -> "sections 必须依次包含：约会节奏、地点/路线、话题准备、应急预案、安全提醒。"
        "topic_card" -> "sections 必须依次包含：话题标题、开场方式、接话后延展、对方没兴趣怎么办、风险提示。"
        "review" -> "sections 必须依次包含：积极信号、风险信号、关系判断、下一步策略、可保存复盘。不要下绝对结论。"
        "after_message" -> "sections 必须依次包含：安全到家型、轻松延续型、保守版本、避免发送、发送时机。"
        "live_help", "after_dinner", "cold_moment", "choice_help", "boundary_progress", "physical_boundary", "confession_check", "message_silence" ->
            "sections 必须依次包含：下一步动作、可以这样说、观察对方反应、备选转场、安全边界。"
        else -> "sections 至少包含：下一步动作、可以这样说、避免、安全提醒。"
    }
}

internal fun modelNameFor(model: AiModelConfig, thinking: Boolean): String {
    val name = model.name.trim()
    val lower = name.lowercase()
    return when {
        thinking && lower == "deepseek-chat" -> "deepseek-reasoner"
        thinking && lower.startsWith("deepseek") && !lower.contains("reasoner") -> "deepseek-reasoner"
        !thinking && lower == "deepseek-reasoner" -> "deepseek-chat"
        else -> name
    }
}

internal fun postServerJson(
    user: AppUser,
    path: String,
    body: JSONObject,
): JSONObject {
    val base = user.serverBaseUrl.trim().trimEnd('/')
    require(base.isNotBlank()) { "服务端地址为空" }
    val endpoint = serverEndpoint(base, path)

    val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        connectTimeout = 15_000
        readTimeout = 45_000
        doOutput = true
        setRequestProperty("Content-Type", "application/json; charset=utf-8")
        setRequestProperty("Accept", "application/json")
    }

    connection.outputStream.use { output ->
        output.write(body.toString().toByteArray(StandardCharsets.UTF_8))
    }

    val status = connection.responseCode
    val stream = if (status in 200..299) connection.inputStream else connection.errorStream
    val response = stream?.use {
        BufferedReader(InputStreamReader(it, StandardCharsets.UTF_8)).readText()
    }.orEmpty()
    if (status !in 200..299) {
        val message = runCatching { JSONObject(response).optString("message") }.getOrNull().orEmpty()
        error(message.ifBlank { "服务端返回 HTTP $status：${response.take(180)}" })
    }
    return JSONObject(response)
}

internal fun getServerJson(user: AppUser, path: String): JSONObject {
    val base = user.serverBaseUrl.trim().trimEnd('/')
    require(base.isNotBlank()) { "服务端地址为空" }
    val endpoint = serverEndpoint(base, path)

    val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 15_000
        readTimeout = 30_000
        setRequestProperty("Accept", "application/json")
    }

    val status = connection.responseCode
    val stream = if (status in 200..299) connection.inputStream else connection.errorStream
    val response = stream?.use {
        BufferedReader(InputStreamReader(it, StandardCharsets.UTF_8)).readText()
    }.orEmpty()
    if (status !in 200..299) {
        val message = runCatching { JSONObject(response).optString("message") }.getOrNull().orEmpty()
        error(message.ifBlank { "服务端返回 HTTP $status：${response.take(180)}" })
    }
    return JSONObject(response)
}

internal fun postCustomChatCompletion(
    user: AppUser,
    modelName: String,
    thinking: Boolean,
    messages: JSONArray,
    maxTokens: Int,
): String {
    val base = user.customBaseUrl.trim().trimEnd('/')
    require(base.isNotBlank()) { "三方 API Base URL 为空" }
    require(user.customApiKey.isNotBlank()) { "三方 API Key 为空" }
    require(modelName.isNotBlank()) { "模型名称为空" }

    val endpoint = if (base.endsWith("/chat/completions")) base else "$base/chat/completions"
    val body = JSONObject()
        .put("model", modelName)
        .put("messages", messages)
        .put("stream", false)
        .put("max_tokens", maxTokens)

    if (!thinking) {
        body.put("temperature", 0.7)
    } else if (!modelName.contains("deepseek", ignoreCase = true)) {
        body.put("reasoning_effort", "medium")
        body.put("enable_thinking", true)
    }

    val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        connectTimeout = 15_000
        readTimeout = 45_000
        doOutput = true
        setRequestProperty("Content-Type", "application/json; charset=utf-8")
        setRequestProperty("Accept", "application/json")
        setRequestProperty("Authorization", "Bearer ${user.customApiKey}")
    }

    connection.outputStream.use { output ->
        output.write(body.toString().toByteArray(StandardCharsets.UTF_8))
    }

    val status = connection.responseCode
    val stream = if (status in 200..299) connection.inputStream else connection.errorStream
    val response = stream?.use {
        BufferedReader(InputStreamReader(it, StandardCharsets.UTF_8)).readText()
    }.orEmpty()
    if (status !in 200..299) {
        error("三方 API 返回 HTTP $status：${response.take(180)}")
    }

    val root = JSONObject(response)
    val choice = root.optJSONArray("choices")?.optJSONObject(0)
    val message = choice?.optJSONObject("message")
    if (thinking && !hasThinkingEvidence(modelName, root, message)) {
        error("未检测到思考模式能力，请确认该模型确实支持思考模式")
    }
    return message?.optString("content").orEmpty()
        .ifBlank { choice?.optString("text").orEmpty() }
        .ifBlank { response }
}

internal fun hasThinkingEvidence(modelName: String, root: JSONObject, message: JSONObject?): Boolean {
    if (modelName.contains("reasoner", ignoreCase = true)) {
        return true
    }
    if (message?.has("reasoning_content") == true || message?.has("reasoning") == true) {
        return true
    }
    val usage = root.optJSONObject("usage")
    val details = usage?.optJSONObject("completion_tokens_details")
    return (details?.optInt("reasoning_tokens", 0) ?: 0) > 0
}

internal fun serverEndpoint(base: String, path: String): String {
    val normalizedPath = path.trim().let { if (it.startsWith("/")) it else "/$it" }
    return if (base.endsWith("/api/v1") && normalizedPath.startsWith("/api/v1/")) {
        base + normalizedPath.removePrefix("/api/v1")
    } else {
        base + normalizedPath
    }
}

internal fun parseAdvice(
    type: String,
    fallbackTitle: String,
    inputSummary: String,
    rawContent: String,
): Advice {
    val parsed = runCatching {
        val json = JSONObject(extractJsonObject(rawContent))
        val sectionsJson = json.optJSONArray("sections") ?: JSONArray()
        val sections = mutableListOf<Section>()
        repeat(sectionsJson.length()) { index ->
            val item = sectionsJson.optJSONObject(index) ?: JSONObject()
            sections += Section(
                title = item.optString("title", "建议"),
                content = item.optString("content"),
                tone = runCatching { Tone.valueOf(item.optString("tone", Tone.Normal.name)) }.getOrDefault(Tone.Normal),
            )
        }
        Advice(
            type = type,
            title = json.optString("title", fallbackTitle),
            inputSummary = json.optString("inputSummary", inputSummary),
            sections = sections.ifEmpty { listOf(Section("AI 建议", rawContent)) },
            source = json.optString("source", "服务端 AI"),
        )
    }
    return parsed.getOrElse {
        Advice(
            type = type,
            title = fallbackTitle,
            inputSummary = inputSummary,
            sections = listOf(Section("AI 建议", rawContent.ifBlank { "模型未返回有效内容" })),
            source = "服务端 AI",
        )
    }
}

internal fun extractJsonObject(content: String): String {
    val trimmed = content.trim()
        .removePrefix("```json")
        .removePrefix("```")
        .removeSuffix("```")
        .trim()
    val start = trimmed.indexOf('{')
    val end = trimmed.lastIndexOf('}')
    return if (start >= 0 && end > start) trimmed.substring(start, end + 1) else trimmed
}

fun friendlyError(error: Throwable): String {
    return (error.message ?: error.javaClass.simpleName)
        .replace('\n', ' ')
        .take(120)
}

