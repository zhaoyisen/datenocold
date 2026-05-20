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
internal fun ReviewScreen(
    user: AppUser,
    repository: DateNoColdRepository,
    dataVersion: Int,
    latestAdvice: Advice?,
    busy: Boolean,
    onGenerate: (String, String, Map<String, String>) -> Unit,
    onCopy: (Advice) -> Unit,
    onFavorite: (Advice) -> Unit,
    onRegenerate: () -> Unit,
    onDataChanged: () -> Unit,
) {
    val context = LocalContext.current
    var personAlias by rememberSaveable { mutableStateOf("默认对象") }
    var selectedPersonId by rememberSaveable { mutableStateOf("") }
    var dateTime by rememberSaveable { mutableStateOf("今天晚上") }
    var dateLocation by rememberSaveable { mutableStateOf(user.city.ifBlank { "未填写地点" }) }
    var score by rememberSaveable { mutableStateOf("3") }
    var bodyDistance by rememberSaveable { mutableStateOf("正常") }
    var responseQuality by rememberSaveable { mutableStateOf("愿意接话") }
    var positiveTags by rememberSaveable { mutableStateOf(listOf("主动提问", "愿意继续聊")) }
    var riskTags by rememberSaveable { mutableStateOf(listOf("话题短暂停顿")) }
    var facts by rememberSaveable { mutableStateOf("约会整体顺利，但中间有几次短暂停顿。") }
    var signals by rememberSaveable { mutableStateOf("对方有主动提问，也愿意继续聊天。") }
    var concern by rememberSaveable { mutableStateOf("不确定对方是否期待下一次见面。") }
    var next by rememberSaveable { mutableStateOf("想发一条自然的微信，不显得太急。") }
    val people = remember(dataVersion) { repository.people() }

    ScreenContainer(
        title = "约会后复盘",
        subtitle = "判断兴趣信号，生成后续消息和下一次邀约方向。",
    ) {
        if (!isAiReady(user)) {
            AiStatusCard(user = user)
        }
        FormCard(title = "复盘材料", icon = Icons.Rounded.FactCheck) {
            PersonProfileSelector(
                label = "关联对方档案",
                people = people,
                selectedId = selectedPersonId,
                onSelected = { profile ->
                    selectedPersonId = profile?.id.orEmpty()
                    if (profile != null) {
                        personAlias = profile.alias
                    }
                },
            )
            AppTextField(value = personAlias, onValueChange = { personAlias = it }, label = "约会对象")
            AppTextField(value = dateTime, onValueChange = { dateTime = it }, label = "约会时间")
            AppTextField(value = dateLocation, onValueChange = { dateLocation = it }, label = "约会地点")
            Text("整体评分", style = MaterialTheme.typography.labelLarge)
            ChipGroup(options = listOf("1", "2", "3", "4", "5"), selected = score, onSelected = { score = it })
            Text("身体距离变化", style = MaterialTheme.typography.labelLarge)
            ChipGroup(options = listOf("远", "正常", "更近", "回避"), selected = bodyDistance, onSelected = { bodyDistance = it })
            Text("对方回应质量", style = MaterialTheme.typography.labelLarge)
            ChipGroup(options = listOf("主动", "愿意接话", "偏被动", "明显疲惫"), selected = responseQuality, onSelected = { responseQuality = it })
            Text("积极信号", style = MaterialTheme.typography.labelLarge)
            MultiChipGroup(
                options = listOf("主动提问", "愿意继续聊", "眼神/笑容自然", "接受转场", "主动分享", "没有急着结束"),
                selected = positiveTags,
                onToggle = { tag -> positiveTags = toggleTag(positiveTags, tag) },
            )
            Text("风险信号", style = MaterialTheme.typography.labelLarge)
            MultiChipGroup(
                options = listOf("话题短暂停顿", "频繁看手机", "很少反问", "身体后撤", "拒绝转场", "结束较急"),
                selected = riskTags,
                onToggle = { tag -> riskTags = toggleTag(riskTags, tag) },
            )
            AppTextField(value = facts, onValueChange = { facts = it }, label = "发生了什么", minLines = 3)
            AppTextField(value = signals, onValueChange = { signals = it }, label = "对方表现", minLines = 3)
            AppTextField(value = concern, onValueChange = { concern = it }, label = "你的不确定点", minLines = 2)
            AppTextField(value = next, onValueChange = { next = it }, label = "希望下一步", minLines = 2)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        onGenerate(
                            "review",
                            "约会复盘",
                            commonUserContext(user) + mapOf(
                                "对象档案ID" to selectedPersonId.ifBlank { "未关联" },
                                "约会对象" to personAlias,
                                "约会时间" to dateTime,
                                "约会地点" to dateLocation,
                                "整体评分" to score,
                                "身体距离变化" to bodyDistance,
                                "对方回应质量" to responseQuality,
                                "积极信号" to positiveTags.joinToString("、"),
                                "风险信号" to riskTags.joinToString("、"),
                                "事实经过" to facts,
                                "对方表现" to signals,
                                "不确定点" to concern,
                                "下一步目标" to next,
                            ),
                        )
                    },
                    enabled = !busy && isAiReady(user),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                ) {
                    Text("生成复盘")
                }
                OutlinedButton(
                    onClick = {
                        onGenerate(
                            "after_message",
                            "约会后消息",
                            commonUserContext(user) + mapOf(
                                "对象档案ID" to selectedPersonId.ifBlank { "未关联" },
                                "约会对象" to personAlias,
                                "约会时间" to dateTime,
                                "约会地点" to dateLocation,
                                "整体评分" to score,
                                "积极信号" to positiveTags.joinToString("、"),
                                "风险信号" to riskTags.joinToString("、"),
                                "事实经过" to facts,
                                "对方表现" to signals,
                                "消息目标" to next,
                            ),
                        )
                    },
                    enabled = !busy && isAiReady(user),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                ) {
                    Text("生成消息")
                }
            }
            OutlinedButton(
                onClick = {
                    repository.addDateRecord(
                        personAlias = personAlias,
                        location = dateLocation,
                        resultSummary = "时间：$dateTime；评分：$score；身体距离：$bodyDistance；回应：$responseQuality；积极信号：${positiveTags.joinToString("、")}；风险信号：${riskTags.joinToString("、")}；$facts",
                        nextAction = next,
                        personId = selectedPersonId,
                    )
                    onDataChanged()
                    Toast.makeText(context, "约会记录已保存", Toast.LENGTH_SHORT).show()
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("保存约会记录")
            }
        }

        AdviceResultPanel(
            title = "复盘结果",
            latestAdvice = latestAdvice,
            acceptedTypes = setOf("review", "after_message"),
            onCopy = onCopy,
            onFavorite = onFavorite,
            onRegenerate = onRegenerate,
        )
    }
}

