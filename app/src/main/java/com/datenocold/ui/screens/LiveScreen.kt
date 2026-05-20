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
import java.net.URL
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
internal fun LiveScreen(
    user: AppUser,
    latestAdvice: Advice?,
    busy: Boolean,
    onGenerate: (String, String, Map<String, String>) -> Unit,
    onCopy: (Advice) -> Unit,
    onFavorite: (Advice) -> Unit,
    onRegenerate: () -> Unit,
    onCopyText: (String, String) -> Unit,
    onFavoriteText: (String, String, String) -> Unit,
) {
    val scenarios = listOf(
        "冷场",
        "吃完饭",
        "对方说随便",
        "对方看手机",
        "对方说累了",
        "说错话补救",
        "想牵手",
        "想表白",
        "准备送回家",
        "对方拒绝了",
        "不回消息",
        "想结束",
    )
    var scenario by rememberSaveable { mutableStateOf(scenarios.first()) }
    var contextText by rememberSaveable { mutableStateOf("当前在外面见面，对方状态不太确定。") }
    var goal by rememberSaveable { mutableStateOf("自然推进，不给压力，保留退路") }
    var topicCategory by rememberSaveable { mutableStateOf("轻松生活") }
    var topicContext by rememberSaveable { mutableStateOf("适合咖啡、散步或吃饭时自然聊起来") }

    ScreenContainer(
        title = "约会中应急",
        subtitle = "少输入，快速拿到下一步动作和可直接说出口的话。",
    ) {
        if (!isAiReady(user)) {
            AiStatusCard(user = user)
        }
        FormCard(title = "现场情况", icon = Icons.Rounded.FlashOn) {
            Text("当前场景", style = MaterialTheme.typography.labelLarge)
            ChipGroup(options = scenarios, selected = scenario, onSelected = { scenario = it })
            AppTextField(
                value = contextText,
                onValueChange = { contextText = it },
                label = "补充现场信息",
                minLines = 4,
            )
            AppTextField(value = goal, onValueChange = { goal = it }, label = "你的目标")
            PrimaryActionButton(
                text = "获取现场建议",
                icon = Icons.Rounded.AutoAwesome,
                enabled = !busy && isAiReady(user),
                onClick = {
                    onGenerate(
                        "live_help",
                        "约会中应急",
                        commonUserContext(user) + mapOf(
                            "当前场景" to scenario,
                            "现场信息" to contextText,
                            "用户目标" to goal,
                        ),
                    )
                },
            )
        }
        TopicAssistantSection(
            user = user,
            busy = busy,
            category = topicCategory,
            onCategoryChange = { topicCategory = it },
            contextText = topicContext,
            onContextChange = { topicContext = it },
            onGenerate = onGenerate,
            onCopyText = onCopyText,
            onFavoriteText = onFavoriteText,
        )
        AdviceResultPanel(
            title = "现场结果",
            latestAdvice = latestAdvice,
            acceptedTypes = setOf(
                "live_help",
                "topic_card",
                "after_dinner",
                "cold_moment",
                "choice_help",
                "boundary_progress",
                "physical_boundary",
                "confession_check",
                "message_silence",
            ),
            onCopy = onCopy,
            onFavorite = onFavorite,
            onRegenerate = onRegenerate,
        )
    }
}

@Composable
internal fun TopicAssistantSection(
    user: AppUser,
    busy: Boolean,
    category: String,
    onCategoryChange: (String) -> Unit,
    contextText: String,
    onContextChange: (String) -> Unit,
    onGenerate: (String, String, Map<String, String>) -> Unit,
    onCopyText: (String, String) -> Unit,
    onFavoriteText: (String, String, String) -> Unit,
) {
    val categories = listOf("轻松生活", "旅行见闻", "最近兴趣", "吃喝探店", "工作边界", "童年回忆", "未来计划", "暧昧轻推进")
    var selectedTemplateTitle by rememberSaveable(category) { mutableStateOf("") }
    val templates = topicTemplates().filter { it.category == category }.ifEmpty { topicTemplates().take(3) }
    FormCard(title = "不冷场话题卡", icon = Icons.Rounded.AutoAwesome) {
        Text("话题会包含适合场景、可直接说的话、延展追问、转场和风险提示。", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("话题分类", style = MaterialTheme.typography.labelLarge)
        ChipGroup(options = categories, selected = category, onSelected = onCategoryChange)
        AppTextField(
            value = contextText,
            onValueChange = onContextChange,
            label = "当前场景和对方状态",
            minLines = 3,
        )
        PrimaryActionButton(
            text = "生成话题卡",
            icon = Icons.Rounded.AutoAwesome,
            enabled = !busy && isAiReady(user),
            onClick = {
                onGenerate(
                    "topic_card",
                    "不冷场话题卡",
                    commonUserContext(user) + mapOf(
                        "话题分类" to category,
                        "当前场景" to contextText,
                        "输出要求" to "输出话题标题、适合场景、不适合场景、可直接说的话、对方接话后的追问、对方兴趣不高时的转场、风险提示。",
                    ),
                )
            },
        )

        HorizontalDivider()
        SectionTitle(title = "话题库", subtitle = "可直接复制、收藏，也可以让 AI 按你的风格改写。")
        templates.forEach { template ->
            TopicTemplateRow(
                template = template,
                expanded = selectedTemplateTitle == template.title,
                onToggle = {
                    selectedTemplateTitle = if (selectedTemplateTitle == template.title) "" else template.title
                },
                onCopy = { onCopyText(template.title, template.toPlainText()) },
                onFavorite = { onFavoriteText(template.title, template.toPlainText(), "topic_card") },
                onGenerate = {
                    onGenerate(
                        "topic_card",
                        "不冷场话题卡",
                        commonUserContext(user) + mapOf(
                            "话题分类" to template.category,
                            "参考话题" to template.toPlainText(),
                            "当前场景" to contextText,
                            "输出要求" to "按参考话题改写成更贴近用户语气的自然表达，保留开场、延展、转场和风险提示。",
                        ),
                    )
                },
            )
        }
    }
}

