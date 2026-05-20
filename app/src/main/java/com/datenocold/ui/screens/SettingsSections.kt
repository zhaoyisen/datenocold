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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AiSettingsSection(
    user: AppUser,
    busy: Boolean,
    onSaveUser: (AppUser, String) -> Unit,
    onVerifyModel: (AppUser, String, Boolean) -> Unit,
    onSyncOfficialModels: () -> Unit,
) {
    var providerMode by remember(user.aiProviderMode) { mutableStateOf(user.aiProviderMode) }
    var customBaseUrl by remember(user.customBaseUrl) { mutableStateOf(user.customBaseUrl) }
    var customApiKey by remember(user.customApiKey) { mutableStateOf(user.customApiKey) }
    var models by remember(user.aiModels) {
        mutableStateOf(user.aiModels.ifEmpty { officialAiModels() + emptyAiModel(AiProviderMode.CUSTOM) })
    }
    var selectedId by remember(user.selectedAiModelId, user.aiModels) {
        mutableStateOf(user.selectedAiModelId)
    }
    var thinkingEnabled by remember(user.thinkingEnabled, user.selectedAiModelId) {
        mutableStateOf(user.thinkingEnabled)
    }

    val activeModels = models.filter { it.provider == providerMode }
    val verifiedModels = activeModels.filter { it.normalVerified }
    val selectedModel = activeModels.firstOrNull { it.id == selectedId }
    val canUseThinking = selectedModel?.supportsThinking == true && selectedModel.thinkingVerified

    LaunchedEffect(providerMode) {
        if (models.none { it.provider == providerMode }) {
            models = if (providerMode == AiProviderMode.CUSTOM) {
                models + emptyAiModel(AiProviderMode.CUSTOM)
            } else {
                officialAiModels() + models
            }
        }
        val active = models.filter { it.provider == providerMode }
        if (active.none { it.id == selectedId }) {
            selectedId = active.firstOrNull { it.normalVerified }?.id ?: active.firstOrNull()?.id.orEmpty()
            thinkingEnabled = false
        }
    }

    LaunchedEffect(selectedId, selectedModel?.supportsThinking, selectedModel?.thinkingVerified) {
        if (!canUseThinking && thinkingEnabled) {
            thinkingEnabled = false
        }
    }

    fun draftUser(): AppUser {
        val activeThinking = thinkingEnabled && canUseThinking
        val activeSelected = selectedId.takeIf { id -> verifiedModels.any { it.id == id } }
            ?: verifiedModels.firstOrNull()?.id
            ?: selectedId
        return user.copy(
            aiProviderMode = providerMode,
            customBaseUrl = customBaseUrl,
            customApiKey = customApiKey,
            aiModels = models,
            selectedAiModelId = activeSelected,
            thinkingEnabled = activeThinking,
        )
    }

    FormCard(title = "AI 使用方式", icon = Icons.Rounded.Key) {
        Text(
            text = "官方模型消耗积分，由服务端统一托管。也可以使用自己的 OpenAI 兼容 API，不消耗平台积分。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            FilterChip(
                selected = providerMode != AiProviderMode.CUSTOM,
                onClick = { providerMode = AiProviderMode.OFFICIAL },
                label = { Text("官方模型") },
                leadingIcon = if (providerMode != AiProviderMode.CUSTOM) {
                    { Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp)) }
                } else {
                    null
                },
            )
            FilterChip(
                selected = providerMode == AiProviderMode.CUSTOM,
                onClick = { providerMode = AiProviderMode.CUSTOM },
                label = { Text("自定义 API") },
                leadingIcon = if (providerMode == AiProviderMode.CUSTOM) {
                    { Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp)) }
                } else {
                    null
                },
            )
        }

        HorizontalDivider()

        if (providerMode == AiProviderMode.CUSTOM) {
            SectionTitle(title = "自定义三方 API", subtitle = "由你自己承担三方模型费用，Key 只保存在本机。")
            AppTextField(value = customBaseUrl, onValueChange = { customBaseUrl = it }, label = "Base URL，例如 https://api.example.com/v1")
            AppTextField(
                value = customApiKey,
                onValueChange = { customApiKey = it },
                label = "API Key",
                visualTransformation = PasswordVisualTransformation(),
            )

            val customModels = activeModels.ifEmpty { listOf(emptyAiModel(AiProviderMode.CUSTOM)) }
            customModels.forEachIndexed { index, model ->
                ModelEditorCard(
                    index = index,
                    model = model,
                    busy = busy,
                    canDelete = customModels.size > 1,
                    onChange = { updated ->
                        models = models.map {
                            if (it.id == model.id) {
                                updated.copy(provider = AiProviderMode.CUSTOM, creditCost = 0)
                            } else {
                                it
                            }
                        }
                    },
                    onDelete = {
                        val nextCustom = customModels.filterNot { it.id == model.id }.ifEmpty { listOf(emptyAiModel(AiProviderMode.CUSTOM)) }
                        models = models.filterNot { it.provider == AiProviderMode.CUSTOM } + nextCustom
                        if (selectedId == model.id) {
                            selectedId = nextCustom.firstOrNull { it.normalVerified }?.id ?: nextCustom.firstOrNull()?.id.orEmpty()
                        }
                    },
                    onVerifyNormal = { onVerifyModel(draftUser(), model.id, false) },
                    onVerifyThinking = { onVerifyModel(draftUser(), model.id, true) },
                )
            }

            OutlinedButton(
                onClick = { models = models + emptyAiModel(AiProviderMode.CUSTOM) },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("添加自定义模型")
            }
        } else {
            SectionTitle(title = "官方模型", subtitle = "这些模型由服务端内置，生成成功后扣除积分。")
            OutlinedButton(
                onClick = onSyncOfficialModels,
                enabled = !busy,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("同步服务端模型")
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ) {
                Text(
                    text = "积分不足时可以购买积分，或切换到自定义 API 使用自己的模型额度。",
                    modifier = Modifier.padding(14.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            activeModels.forEach { model ->
                OfficialModelCard(
                    model = model,
                    busy = busy,
                    onVerifyNormal = { onVerifyModel(draftUser(), model.id, false) },
                    onVerifyThinking = { onVerifyModel(draftUser(), model.id, true) },
                )
            }
        }

        HorizontalDivider()
        SectionTitle(title = "全局使用模型", subtitle = "这里只能选择通过普通模式校验的模型。")
        VerifiedModelSelector(
            verifiedModels = verifiedModels,
            selectedId = selectedId,
            onSelected = {
                selectedId = it
                val next = models.firstOrNull { model -> model.id == it }
                if (next?.supportsThinking != true || !next.thinkingVerified) {
                    thinkingEnabled = false
                }
            },
        )

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("开启思考模式", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = when {
                            selectedModel == null -> "请先选择通过校验的模型"
                            !selectedModel.supportsThinking -> "当前模型不支持，已强制关闭"
                            !selectedModel.thinkingVerified -> "需要先通过思考模式校验"
                            else -> "将使用模型的思考能力生成更稳妥的建议"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = thinkingEnabled && canUseThinking,
                    onCheckedChange = { if (canUseThinking) thinkingEnabled = it },
                    enabled = canUseThinking,
                )
            }
        }

        PrimaryActionButton(
            text = "保存 AI 设置",
            icon = Icons.Rounded.Save,
            enabled = !busy,
            onClick = { onSaveUser(draftUser(), "AI 设置已保存") },
        )
    }
}

@Composable
internal fun OfficialModelCard(
    model: AiModelConfig,
    busy: Boolean,
    onVerifyNormal: () -> Unit,
    onVerifyThinking: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = model.displayName.ifBlank { model.name },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${model.name} · ${model.creditCost} 积分/次",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                AssistChip(
                    onClick = {},
                    label = { Text(if (model.supportsThinking) "支持思考" else "普通模型") },
                    leadingIcon = {
                        Icon(
                            imageVector = if (model.supportsThinking) Icons.Rounded.FlashOn else Icons.Rounded.FactCheck,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                StatusPill(text = "普通", passed = model.normalVerified, time = model.verifiedAt)
                StatusPill(text = "思考", passed = model.thinkingVerified, time = model.thinkingVerifiedAt)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onVerifyNormal,
                    enabled = !busy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("校验普通")
                }
                OutlinedButton(
                    onClick = onVerifyThinking,
                    enabled = !busy && model.supportsThinking,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("校验思考")
                }
            }
        }
    }
}

@Composable
internal fun ModelEditorCard(
    index: Int,
    model: AiModelConfig,
    busy: Boolean,
    canDelete: Boolean,
    onChange: (AiModelConfig) -> Unit,
    onDelete: () -> Unit,
    onVerifyNormal: () -> Unit,
    onVerifyThinking: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("模型 ${index + 1}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                if (canDelete) {
                    TextButton(onClick = onDelete) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("删除")
                    }
                }
            }
            AppTextField(
                value = model.name,
                onValueChange = {
                    onChange(
                        model.copy(
                            name = it,
                            displayName = it,
                            normalVerified = false,
                            thinkingVerified = false,
                            verifiedAt = "",
                            thinkingVerifiedAt = "",
                        )
                    )
                },
                label = "模型名称，例如 gpt-4o-mini / deepseek-chat",
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("是否支持思考模式", style = MaterialTheme.typography.bodyMedium)
                    Text("开启后必须额外校验。DeepSeek 会自动在 chat/reasoner 之间切换。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = model.supportsThinking,
                    onCheckedChange = {
                        onChange(
                            model.copy(
                                supportsThinking = it,
                                normalVerified = false,
                                thinkingVerified = false,
                                verifiedAt = "",
                                thinkingVerifiedAt = "",
                            )
                        )
                    },
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                StatusPill(text = "普通", passed = model.normalVerified, time = model.verifiedAt)
                StatusPill(text = "思考", passed = model.thinkingVerified, time = model.thinkingVerifiedAt)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onVerifyNormal,
                    enabled = !busy && model.name.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("校验普通")
                }
                OutlinedButton(
                    onClick = onVerifyThinking,
                    enabled = !busy && model.name.isNotBlank() && model.supportsThinking,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("校验思考")
                }
            }
        }
    }
}

@Composable
internal fun StatusPill(text: String, passed: Boolean, time: String) {
    AssistChip(
        onClick = {},
        label = {
            Text(
                text = if (passed) "$text 已通过${if (time.isNotBlank()) " · $time" else ""}" else "$text 未校验",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = if (passed) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        },
    )
}

@Composable
internal fun VerifiedModelSelector(
    verifiedModels: List<AiModelConfig>,
    selectedId: String,
    onSelected: (String) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val selected = verifiedModels.firstOrNull { it.id == selectedId }
    fun labelOf(model: AiModelConfig): String = model.displayName.ifBlank { model.name }
    Box {
        OutlinedButton(
            onClick = { if (verifiedModels.isNotEmpty()) expanded = true },
            enabled = verifiedModels.isNotEmpty(),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Text(
                text = selected?.let(::labelOf) ?: "没有通过校验的模型",
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(Icons.Rounded.ExpandMore, contentDescription = null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            verifiedModels.forEach { model ->
                DropdownMenuItem(
                    text = { Text(labelOf(model)) },
                    onClick = {
                        expanded = false
                        onSelected(model.id)
                    },
                )
            }
        }
    }
}

@Composable
internal fun ProfileSettingsSection(
    user: AppUser,
    onSaveUser: (AppUser, String) -> Unit,
) {
    var nickname by remember(user.nickname) { mutableStateOf(user.nickname) }
    var city by remember(user.city) { mutableStateOf(user.city) }
    var style by remember(user.datingStyle) { mutableStateOf(user.datingStyle) }
    var tone by remember(user.preferredTone) { mutableStateOf(user.preferredTone) }

    FormCard(title = "个人偏好", icon = Icons.Rounded.Person) {
        AppTextField(value = nickname, onValueChange = { nickname = it }, label = "昵称")
        AppTextField(value = city, onValueChange = { city = it }, label = "常用城市")
        AppTextField(value = style, onValueChange = { style = it }, label = "约会风格")
        AppTextField(value = tone, onValueChange = { tone = it }, label = "输出语气")
        PrimaryActionButton(
            text = "保存个人偏好",
            icon = Icons.Rounded.Save,
            enabled = true,
            onClick = {
                onSaveUser(
                    user.copy(nickname = nickname, city = city, datingStyle = style, preferredTone = tone),
                    "个人偏好已保存",
                )
            },
        )
    }
}

@Composable
internal fun PersonProfilesSection(
    repository: DateNoColdRepository,
    dataVersion: Int,
    onDataChanged: () -> Unit,
) {
    var editingId by rememberSaveable { mutableStateOf("") }
    var keyword by rememberSaveable { mutableStateOf("") }
    var alias by rememberSaveable { mutableStateOf("") }
    var stage by rememberSaveable { mutableStateOf("暧昧中") }
    var tags by rememberSaveable { mutableStateOf("慢热、理性") }
    var likes by rememberSaveable { mutableStateOf("") }
    var dislikes by rememberSaveable { mutableStateOf("") }
    var talked by rememberSaveable { mutableStateOf("") }
    var nextTopics by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    val allPeople = remember(dataVersion) { repository.people() }
    val people = remember(dataVersion, keyword) {
        allPeople.filter {
            keyword.isBlank() || listOf(
                it.alias,
                it.relationshipStage,
                it.personalityTags,
                it.likes,
                it.dislikes,
                it.talkedTopics,
                it.nextTopics,
                it.notes,
            ).joinToString(" ").contains(keyword, ignoreCase = true)
        }
    }

    fun clearForm() {
        editingId = ""
        alias = ""
        stage = "暧昧中"
        tags = "慢热、理性"
        likes = ""
        dislikes = ""
        talked = ""
        nextTopics = ""
        notes = ""
    }

    fun editPerson(person: PersonProfile) {
        editingId = person.id
        alias = person.alias
        stage = person.relationshipStage
        tags = person.personalityTags
        likes = person.likes
        dislikes = person.dislikes
        talked = person.talkedTopics
        nextTopics = person.nextTopics
        notes = person.notes
    }

    FormCard(title = "对方档案", icon = Icons.Rounded.Person) {
        AppTextField(value = keyword, onValueChange = { keyword = it }, label = "搜索档案")
        if (editingId.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("正在编辑：$alias", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = ::clearForm) {
                        Text("取消")
                    }
                }
            }
        }
        AppTextField(value = alias, onValueChange = { alias = it }, label = "备注名")
        AppTextField(value = stage, onValueChange = { stage = it }, label = "关系阶段")
        AppTextField(value = tags, onValueChange = { tags = it }, label = "性格标签")
        AppTextField(value = likes, onValueChange = { likes = it }, label = "喜欢")
        AppTextField(value = dislikes, onValueChange = { dislikes = it }, label = "不喜欢")
        AppTextField(value = talked, onValueChange = { talked = it }, label = "聊过的话题")
        AppTextField(value = nextTopics, onValueChange = { nextTopics = it }, label = "下次可聊")
        AppTextField(value = notes, onValueChange = { notes = it }, label = "备注", minLines = 2)
        PrimaryActionButton(
            text = if (editingId.isBlank()) "保存档案" else "更新档案",
            icon = Icons.Rounded.Save,
            enabled = alias.isNotBlank(),
            onClick = {
                repository.savePerson(
                    PersonProfile(
                        id = editingId.ifBlank { UUID.randomUUID().toString() },
                        alias = alias,
                        relationshipStage = stage,
                        personalityTags = tags,
                        likes = likes,
                        dislikes = dislikes,
                        talkedTopics = talked,
                        nextTopics = nextTopics,
                        notes = notes,
                        updatedAt = repository.now(),
                    )
                )
                clearForm()
                onDataChanged()
            },
        )
        people.take(12).forEach { person ->
            PersonProfileRow(person = person, onEdit = { editPerson(person) }, onDelete = {
                repository.deletePerson(person.id)
                if (editingId == person.id) clearForm()
                onDataChanged()
            })
        }
    }
}

@Composable
internal fun PersonProfileRow(person: PersonProfile, onEdit: () -> Unit, onDelete: () -> Unit) {
    var confirmingDelete by rememberSaveable { mutableStateOf(false) }
    if (confirmingDelete) {
        ConfirmDeleteDialog(
            title = "删除档案",
            message = "确认删除“${person.alias}”吗？本机历史记录不会被自动删除。",
            onConfirm = {
                confirmingDelete = false
                onDelete()
            },
            onDismiss = { confirmingDelete = false },
        )
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(person.alias, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text("${person.relationshipStage} · ${person.personalityTags}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (person.notes.isNotBlank()) {
                    Text(person.notes, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            IconButtonLike(icon = Icons.Rounded.Edit, label = "编辑", onClick = onEdit)
            TextButton(onClick = { confirmingDelete = true }) {
                Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("删除")
            }
        }
    }
}

@Composable
internal fun ContentLibrarySection(
    user: AppUser,
    repository: DateNoColdRepository,
    dataVersion: Int,
    busy: Boolean,
    onGenerate: (String, String, Map<String, String>) -> Unit,
    onDataChanged: () -> Unit,
) {
    val context = LocalContext.current
    var keyword by rememberSaveable { mutableStateOf("") }
    val history = remember(dataVersion, keyword) { repository.generations(keyword = keyword).take(12) }
    val favorites = remember(dataVersion, keyword) { repository.favorites(keyword).take(12) }
    val records = remember(dataVersion, keyword) { repository.dateRecords(keyword).take(12) }

    fun copyText(title: String, content: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(title, content))
        Toast.makeText(context, "已复制", Toast.LENGTH_SHORT).show()
    }

    FormCard(title = "历史与收藏", icon = Icons.Rounded.History) {
        AppTextField(value = keyword, onValueChange = { keyword = it }, label = "搜索关键词")
        SectionTitle("生成历史", "默认保存最近 200 条生成结果")
        history.forEach { item ->
            LibraryRow(
                title = item.optString("title", "生成结果"),
                subtitle = "${item.optString("type")} · ${item.optString("createdAt")}",
                content = item.toString(),
                onCopy = { copyText(item.optString("title"), item.toString()) },
                onRegenerate = {
                    onGenerate(
                        item.optString("type", "history_regenerate"),
                        item.optString("title", "重新生成"),
                        commonUserContext(user) + mapOf(
                            "历史输入摘要" to item.optString("inputSummary", item.toString().take(500)),
                            "重新生成要求" to "基于这条历史记录重新生成，表达和路径要有差异。",
                        ),
                    )
                },
                regenerateEnabled = !busy && isAiReady(user),
                onDelete = {
                    repository.deleteItem("generations", item.optString("id"))
                    onDataChanged()
                },
            )
        }
        SectionTitle("收藏内容", "常用方案、话题和消息")
        favorites.forEach { item ->
            LibraryRow(
                title = item.optString("title", "收藏"),
                subtitle = "${item.optString("type")} · ${item.optString("createdAt")}",
                content = item.optString("content"),
                onCopy = { copyText(item.optString("title"), item.optString("content")) },
                onRegenerate = null,
                onDelete = {
                    repository.deleteItem("favorites", item.optString("id"))
                    onDataChanged()
                },
            )
        }
        SectionTitle("约会记录", "用于后续复盘和长期记忆")
        records.forEach { item ->
            LibraryRow(
                title = item.optString("personAlias", "约会记录"),
                subtitle = "${item.optString("location")} · ${item.optString("createdAt")}",
                content = "${item.optString("resultSummary")}\n${item.optString("nextAction")}",
                onCopy = { copyText("约会记录", item.toString()) },
                onRegenerate = null,
                onDelete = {
                    repository.deleteItem("dateRecords", item.optString("id"))
                    onDataChanged()
                },
            )
        }
    }
}

@Composable
internal fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("删除")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        },
    )
}

@Composable
internal fun LibraryRow(
    title: String,
    subtitle: String,
    content: String,
    onCopy: () -> Unit,
    onRegenerate: (() -> Unit)?,
    regenerateEnabled: Boolean = true,
    onDelete: () -> Unit,
) {
    var confirmingDelete by rememberSaveable { mutableStateOf(false) }
    if (confirmingDelete) {
        ConfirmDeleteDialog(
            title = "删除记录",
            message = "确认删除“$title”吗？此操作只影响本机数据。",
            onConfirm = {
                confirmingDelete = false
                onDelete()
            },
            onDismiss = { confirmingDelete = false },
        )
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButtonLike(icon = Icons.Rounded.ContentCopy, label = "复制", onClick = onCopy)
                onRegenerate?.let {
                    OutlinedButton(
                        onClick = it,
                        enabled = regenerateEnabled,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "重新生成", modifier = Modifier.size(18.dp))
                    }
                }
                TextButton(onClick = { confirmingDelete = true }) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
            Text(content, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun DataSection(
    repository: DateNoColdRepository,
    dataVersion: Int,
    onDataChanged: () -> Unit,
) {
    var confirmingClear by rememberSaveable { mutableStateOf(false) }
    val historyCount = remember(dataVersion) { repository.generations().size }
    val favoriteCount = remember(dataVersion) { repository.favorites().size }
    val peopleCount = remember(dataVersion) { repository.people().size }
    val recordCount = remember(dataVersion) { repository.dateRecords().size }
    if (confirmingClear) {
        ConfirmDeleteDialog(
            title = "清空本机数据",
            message = "确认清空档案、生成历史、收藏和约会记录吗？系统会重新创建默认对象档案。",
            onConfirm = {
                confirmingClear = false
                repository.clearAllUserData()
                onDataChanged()
            },
            onDismiss = { confirmingClear = false },
        )
    }
    FormCard(title = "隐私与数据", icon = Icons.Rounded.History) {
        Text("档案：$peopleCount · 生成：$historyCount · 收藏：$favoriteCount · 约会记录：$recordCount", style = MaterialTheme.typography.bodyMedium)
        Text(
            text = "数据保存在本机，不读取通讯录、短信或微信聊天记录。清理后会保留默认对象档案。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(
            onClick = { confirmingClear = true },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("清空本机数据")
        }
    }
}

