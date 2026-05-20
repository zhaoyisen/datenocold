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
internal fun HomeScreen(
    user: AppUser,
    repository: DateNoColdRepository,
    dataVersion: Int,
    latestAdvice: Advice?,
    busy: Boolean,
    onGenerate: (String, String, Map<String, String>) -> Unit,
    onCopy: (Advice) -> Unit,
    onFavorite: (Advice) -> Unit,
    onRegenerate: () -> Unit,
    onOpenAdvice: (Advice) -> Unit,
    onGoSettings: () -> Unit,
    onGoPlan: () -> Unit,
    onGoLive: () -> Unit,
    onGoReview: () -> Unit,
    onGoMine: () -> Unit,
) {
    val quickActions = listOf(
        QuickAction(
            title = "今晚怎么安排",
            detail = "约会节奏和路线",
            type = "date_plan",
            prompt = mapOf("首页快捷场景" to "今晚要约会，需要快速规划地点、节奏、话题和安全边界"),
        ),
        QuickAction(
            title = "吃完饭去哪",
            detail = "给出 2-3 个低压力转场",
            type = "after_dinner",
            prompt = mapOf("现场问题" to "吃完饭后不知道下一步去哪"),
        ),
        QuickAction(
            title = "气氛冷了",
            detail = "自然接话，不尴尬",
            type = "cold_moment",
            prompt = mapOf("现场问题" to "聊天突然冷场，需要自然话题"),
        ),
        QuickAction(
            title = "对方说随便",
            detail = "把选择变简单",
            type = "choice_help",
            prompt = mapOf("现场问题" to "对方说随便，需要给出不施压的选择"),
        ),
        QuickAction(
            title = "想推进一点",
            detail = "确认边界，低风险表达",
            type = "boundary_progress",
            prompt = mapOf("现场问题" to "想拉近关系，但不确定是否合适"),
        ),
        QuickAction(
            title = "想牵手",
            detail = "先观察，再试探",
            type = "physical_boundary",
            prompt = mapOf("现场问题" to "想牵手或拉近身体距离，但需要尊重对方意愿"),
        ),
        QuickAction(
            title = "想表白",
            detail = "判断时机和退路",
            type = "confession_check",
            prompt = mapOf("现场问题" to "想表达好感，但不确定是否适合当场表白"),
        ),
        QuickAction(
            title = "约会后发什么",
            detail = "自然收尾消息",
            type = "after_message",
            prompt = mapOf("现场问题" to "约会结束后想发一条自然、不施压的消息"),
        ),
        QuickAction(
            title = "对方不回消息",
            detail = "不追问，不失控",
            type = "message_silence",
            prompt = mapOf("现场问题" to "约会后对方暂时没有回复，需要判断是否要继续发消息"),
        ),
    )
    val recentItems = remember(dataVersion, latestAdvice) { repository.generations().take(4) }

    ScreenContainer(
        title = "约会不冷场",
        subtitle = "约会前规划、现场应急、话题卡和复盘都在这里串起来。",
    ) { wide ->
        TodayStatusCard(
            user = user,
            onGoPlan = onGoPlan,
            onGoLive = onGoLive,
            onGoReview = onGoReview,
            onGoMine = onGoMine,
        )

        if (!isAiReady(user)) {
            AiStatusCard(user = user, onGoSettings = onGoSettings)
        }

        SafetyBoundaryCard()

        SectionTitle(title = "快捷场景", subtitle = "八个高频入口，信息少也能生成。")
        ResponsiveActionGrid(
            columns = if (wide) 4 else 2,
            actions = quickActions,
            enabled = !busy && isAiReady(user),
            onAction = { action ->
                onGenerate(
                    action.type,
                    action.title,
                    action.prompt + commonUserContext(user),
                )
            },
        )

        latestAdvice?.let {
            SectionTitle(title = "最新结果", subtitle = "可以复制给自己稍后整理，也可以收藏。")
            AdviceCard(
                advice = it,
                onCopy = { onCopy(it) },
                onFavorite = { onFavorite(it) },
                onRegenerate = onRegenerate,
            )
        } ?: EmptyStateCard(
            title = "还没有生成结果",
            message = if (isAiReady(user)) "选择上面的场景，或进入计划/现场/复盘页生成更完整的建议。" else "请到“我的”选择官方模型或配置自定义 API，并至少校验一个模型。",
            icon = Icons.Rounded.AutoAwesome,
        )

        RecentHistorySection(items = recentItems, onOpenAdvice = onOpenAdvice)
    }
}

@Composable
internal fun TodayStatusCard(
    user: AppUser,
    onGoPlan: () -> Unit,
    onGoLive: () -> Unit,
    onGoReview: () -> Unit,
    onGoMine: () -> Unit,
) {
    val today = remember { SimpleDateFormat("M月d日 EEEE", Locale.CHINA).format(Date()) }
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(today, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${user.city.ifBlank { "未设置城市" }} · ${if (isAiReady(user)) "AI 可用" else "AI 未就绪"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                StatusPill(
                    text = if (user.thinkingEnabled) "思考模式" else "普通模式",
                    passed = isAiReady(user),
                    time = user.aiVerifiedAt,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                HomeNavButton("计划", Icons.Rounded.Event, onGoPlan, Modifier.weight(1f))
                HomeNavButton("现场", Icons.Rounded.FlashOn, onGoLive, Modifier.weight(1f))
                HomeNavButton("复盘", Icons.Rounded.FactCheck, onGoReview, Modifier.weight(1f))
                HomeNavButton("档案", Icons.Rounded.Person, onGoMine, Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun HomeNavButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.height(48.dp),
        contentPadding = PaddingValues(horizontal = 8.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun SafetyBoundaryCard() {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Warning, contentDescription = null, modifier = Modifier.size(24.dp))
            Text(
                text = "所有建议默认优先公开、安全、可退出。涉及身体接触、表白、送回家和深夜转场时，先确认对方意愿。",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
internal fun RecentHistorySection(
    items: List<JSONObject>,
    onOpenAdvice: (Advice) -> Unit,
) {
    SectionTitle(title = "最近生成", subtitle = "历史和收藏可离线查看。")
    if (items.isEmpty()) {
        EmptyStateCard(
            title = "暂无最近记录",
            message = "生成过的方案、话题和复盘会自动出现在这里。",
            icon = Icons.Rounded.History,
        )
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.forEach { item ->
            val advice = runCatching { Advice.fromJson(item) }.getOrNull()
            Card(
                onClick = { advice?.let(onOpenAdvice) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(item.optString("title", "生成结果"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${item.optString("type")} · ${item.optString("createdAt")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

