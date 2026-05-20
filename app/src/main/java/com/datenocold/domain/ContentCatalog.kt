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

internal fun officialAiModels(): List<AiModelConfig> {
    return listOf(
        AiModelConfig(
            id = "deepseek-chat",
            name = "deepseek-chat",
            displayName = "DeepSeek Chat",
            provider = AiProviderMode.OFFICIAL,
            creditCost = 2,
            supportsThinking = true,
            normalVerified = false,
            thinkingVerified = false,
            verifiedAt = "",
            thinkingVerifiedAt = "",
        ),
        AiModelConfig(
            id = "gpt-4o-mini",
            name = "gpt-4o-mini",
            displayName = "GPT-4o mini",
            provider = AiProviderMode.OFFICIAL,
            creditCost = 3,
            supportsThinking = false,
            normalVerified = false,
            thinkingVerified = false,
            verifiedAt = "",
            thinkingVerifiedAt = "",
        ),
        AiModelConfig(
            id = "qwen-plus",
            name = "qwen-plus",
            displayName = "Qwen Plus",
            provider = AiProviderMode.OFFICIAL,
            creditCost = 2,
            supportsThinking = true,
            normalVerified = false,
            thinkingVerified = false,
            verifiedAt = "",
            thinkingVerifiedAt = "",
        ),
    )
}

internal fun emptyAiModel(provider: String = AiProviderMode.CUSTOM): AiModelConfig {
    return AiModelConfig(
        id = UUID.randomUUID().toString(),
        name = "",
        displayName = "",
        provider = provider,
        creditCost = 0,
        supportsThinking = false,
        normalVerified = false,
        thinkingVerified = false,
        verifiedAt = "",
        thinkingVerifiedAt = "",
    )
}

internal fun topicTemplates(): List<TopicTemplate> {
    return listOf(
        TopicTemplate(
            category = "轻松生活",
            title = "最近的小确幸",
            suitable = "咖啡、散步、吃饭时，气氛比较平稳",
            opener = "我最近发现一个挺小但会让人心情变好的事，你会有这种日常小确幸吗？",
            followUp = "如果她接了，可以顺着问：你是更容易被吃的、风景，还是某个人的细节治愈？",
            fallback = "如果她兴趣不高，就换成现场观察：这家店的音乐还挺会挑的。",
            risk = "不要追问隐私，也不要把话题变成情绪审问。",
        ),
        TopicTemplate(
            category = "旅行见闻",
            title = "想再去一次的地方",
            suitable = "两个人已经能轻松聊生活选择",
            opener = "有没有一个地方你去过之后，会觉得以后还想再去一次？",
            followUp = "可以接：是因为风景，还是那段时间的状态比较特别？",
            fallback = "如果她说没有，就转成：那有没有一个你一直想去但还没去的地方？",
            risk = "不要立刻强行约旅行，旅行话题先停在兴趣层面。",
        ),
        TopicTemplate(
            category = "最近兴趣",
            title = "最近被什么吸引",
            suitable = "聊天刚断，需要找一个不冒犯的入口",
            opener = "你最近有没有突然对什么东西感兴趣，哪怕只是很小的东西？",
            followUp = "接她的答案问一个具体细节：这个吸引你的点是好玩、放松，还是有成就感？",
            fallback = "她没想出来时，可以先分享自己的一个很轻的例子。",
            risk = "不要立刻评价她的兴趣高级或幼稚。",
        ),
        TopicTemplate(
            category = "吃喝探店",
            title = "口味雷区",
            suitable = "吃饭中或选下一站时",
            opener = "我发现选吃的比想象中能看出一个人性格。你有什么绝对不想踩的口味雷区吗？",
            followUp = "顺着问：那你会因为一家店的哪一点愿意再去第二次？",
            fallback = "如果她答得少，转成二选一：甜口还是咸口更容易让你心情好？",
            risk = "不要嘲笑饮食偏好，不要逼她解释过敏或健康原因。",
        ),
        TopicTemplate(
            category = "工作边界",
            title = "下班后的切换",
            suitable = "对方愿意聊工作，但不想被追问细节",
            opener = "你下班后一般靠什么把自己从工作状态里切出来？",
            followUp = "可以问：这种方式更像放空，还是给自己充电？",
            fallback = "她不想聊工作时，接：那我们换个轻松的，最近休息日最想干嘛？",
            risk = "不要打听公司隐私、收入和具体同事冲突。",
        ),
        TopicTemplate(
            category = "童年回忆",
            title = "小时候的离谱坚持",
            suitable = "气氛轻松，已经有一点玩笑空间",
            opener = "你小时候有没有坚持过一个现在想起来有点离谱的事？",
            followUp = "她讲完后接一个感受：这听起来像你小时候就挺有主意的。",
            fallback = "她不想讲童年，就转成：那现在有没有什么别人不理解但你很坚持的小习惯？",
            risk = "不要追问家庭创伤或尴尬细节。",
        ),
        TopicTemplate(
            category = "未来计划",
            title = "理想周末",
            suitable = "想了解生活方式，不想显得查户口",
            opener = "如果下个周末完全不用考虑工作，你比较想把它过成什么样？",
            followUp = "可以顺着问：你是更需要恢复体力，还是更想出去吸收点新东西？",
            fallback = "她说随便时，给轻选择：宅一天、短途、探店，你会先排除哪个？",
            risk = "不要把未来计划直接推到关系承诺。",
        ),
        TopicTemplate(
            category = "暧昧轻推进",
            title = "低压力好感表达",
            suitable = "气氛自然、对方有回应，不适合强推进",
            opener = "跟你聊天还挺舒服的，我刚刚有一瞬间不太想让这个话题结束。",
            followUp = "如果她笑或接话，可以轻轻补一句：不过我不急，我们慢慢来就好。",
            fallback = "如果她回避，就自然退回现场话题：这边风有点舒服，我们往前走一点？",
            risk = "不要要求她立刻表态，不要把轻表达升级成压力。",
        ),
    )
}

