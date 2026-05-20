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
internal fun PlanScreen(
    user: AppUser,
    repository: DateNoColdRepository,
    dataVersion: Int,
    latestAdvice: Advice?,
    busy: Boolean,
    onGenerate: (String, String, Map<String, String>) -> Unit,
    onCopy: (Advice) -> Unit,
    onFavorite: (Advice) -> Unit,
    onRegenerate: () -> Unit,
) {
    var person by rememberSaveable { mutableStateOf("默认对象") }
    var selectedPersonId by rememberSaveable { mutableStateOf("") }
    var stage by rememberSaveable { mutableStateOf("第一次见面/暧昧中") }
    var location by rememberSaveable { mutableStateOf(user.city.ifBlank { "附近商圈或你所在区域" }) }
    var dateTime by rememberSaveable { mutableStateOf("今天晚上 19:00") }
    var personality by rememberSaveable { mutableStateOf("慢热、理性") }
    var currentStatus by rememberSaveable { mutableStateOf("准备见面") }
    var budget by rememberSaveable { mutableStateOf("人均 100-200") }
    var transport by rememberSaveable { mutableStateOf("步行/打车都方便") }
    var goal by rememberSaveable { mutableStateOf("轻松相处，判断是否适合下次见面") }
    var duration by rememberSaveable { mutableStateOf("2-3 小时") }
    var preferences by rememberSaveable { mutableStateOf("轻松聊天，公开安全，方便结束") }
    val defaultPoint = remember(user.city) { defaultMapPoint(user.city) }
    var mapLatitude by rememberSaveable(user.city) { mutableStateOf(defaultPoint.latitude) }
    var mapLongitude by rememberSaveable(user.city) { mutableStateOf(defaultPoint.longitude) }
    var mapLabel by rememberSaveable(user.city) { mutableStateOf(defaultPoint.label) }
    val mapPoint = MapPoint(mapLatitude, mapLongitude, mapLabel)
    val people = remember(dataVersion) { repository.people() }

    ScreenContainer(
        title = "约会前计划",
        subtitle = "生成路线、节奏、话题和应急预案。",
    ) {
        if (!isAiReady(user)) {
            AiStatusCard(user = user)
        }
        GaodeMapCard(
            apiKey = AppConfig.AMAP_API_KEY,
            city = user.city,
            point = mapPoint,
            onPointSelected = { point ->
                mapLatitude = point.latitude
                mapLongitude = point.longitude
                mapLabel = point.label
                location = "${point.label}：${"%.6f".format(Locale.US, point.latitude)}, ${"%.6f".format(Locale.US, point.longitude)}"
            },
        )
        FormCard(title = "基础信息", icon = Icons.Rounded.Event) {
            PersonProfileSelector(
                label = "选择对方档案",
                people = people,
                selectedId = selectedPersonId,
                onSelected = { profile ->
                    selectedPersonId = profile?.id.orEmpty()
                    if (profile != null) {
                        person = profile.alias
                        stage = profile.relationshipStage
                        personality = profile.personalityTags.ifBlank { personality }
                        preferences = listOf(profile.likes, profile.dislikes, profile.nextTopics, profile.notes)
                            .filter { it.isNotBlank() }
                            .joinToString("；")
                            .ifBlank { preferences }
                    }
                },
            )
            AppTextField(value = person, onValueChange = { person = it }, label = "对象备注")
            AppTextField(value = stage, onValueChange = { stage = it }, label = "关系阶段")
            AppTextField(value = location, onValueChange = { location = it }, label = "地点范围")
            AppTextField(value = dateTime, onValueChange = { dateTime = it }, label = "当前时间/约会时间")
            AppTextField(value = personality, onValueChange = { personality = it }, label = "对方性格")
            AppTextField(value = currentStatus, onValueChange = { currentStatus = it }, label = "当前状态")
            AppTextField(value = budget, onValueChange = { budget = it }, label = "预算")
            AppTextField(value = transport, onValueChange = { transport = it }, label = "交通方式")
            AppTextField(value = goal, onValueChange = { goal = it }, label = "约会目标")
            AppTextField(value = duration, onValueChange = { duration = it }, label = "期望时长")
            AppTextField(
                value = preferences,
                onValueChange = { preferences = it },
                label = "偏好/限制",
                minLines = 3,
            )
            PrimaryActionButton(
                text = "生成约会方案",
                icon = Icons.Rounded.AutoAwesome,
                enabled = !busy && isAiReady(user),
                onClick = {
                    onGenerate(
                        "date_plan",
                        "约会前计划",
                        commonUserContext(user) + mapOf(
                            "对象档案ID" to selectedPersonId.ifBlank { "未关联" },
                            "对象" to person,
                            "关系阶段" to stage,
                            "地点范围" to location,
                            "高德地图选点" to "${mapPoint.label} (${mapPoint.latitude}, ${mapPoint.longitude})",
                            "当前时间" to dateTime,
                            "对方性格" to personality,
                            "当前状态" to currentStatus,
                            "预算" to budget,
                            "交通方式" to transport,
                            "约会目标" to goal,
                            "期望时长" to duration,
                            "偏好限制" to preferences,
                        ),
                    )
                },
            )
        }

        AdviceResultPanel(
            title = "约会方案结果",
            latestAdvice = latestAdvice,
            acceptedTypes = setOf("date_plan"),
            onCopy = onCopy,
            onFavorite = onFavorite,
            onRegenerate = onRegenerate,
        )
    }
}

