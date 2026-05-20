package com.datenocold

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class LocalStore(context: Context) {
    private val prefs = context.getSharedPreferences("datenocold.v2", Context.MODE_PRIVATE)
    private val timeFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA)

    fun now(): String = timeFormat.format(Date())

    fun user(): AppUser {
        val userId = userId()
        val migratedFromDirectAi = !prefs.contains("serverBaseUrl") &&
            (prefs.contains("backendBaseUrl") || prefs.contains("backendApiKey"))
        val providerMode = if (migratedFromDirectAi) {
            AiProviderMode.CUSTOM
        } else {
            prefs.getString("aiProviderMode", AiProviderMode.OFFICIAL) ?: AiProviderMode.OFFICIAL
        }.let { if (it == AiProviderMode.CUSTOM) AiProviderMode.CUSTOM else AiProviderMode.OFFICIAL }
        val storedModels = if (prefs.contains("aiModels")) aiModelsFromPrefs() else legacyAiModels()
        val models = if (!migratedFromDirectAi) {
            mergeOfficialModels(storedModels)
        } else {
            mergeOfficialModels(storedModels.map {
                it.copy(
                    provider = AiProviderMode.CUSTOM,
                    normalVerified = false,
                    thinkingVerified = false,
                    verifiedAt = "",
                    thinkingVerifiedAt = "",
                )
            })
        }
        val selectedId = selectedModelId(models, providerMode)
        val selectedModel = models.firstOrNull { it.id == selectedId }
        val thinkingEnabled = prefs.getBoolean("thinkingEnabled", false) &&
            selectedModel?.supportsThinking == true &&
            selectedModel.thinkingVerified
        val selectedVerified = selectedModel?.let {
            it.normalVerified && (!thinkingEnabled || (it.supportsThinking && it.thinkingVerified))
        } ?: false
        val selectedVerifiedAt = when {
            selectedModel == null -> ""
            thinkingEnabled -> selectedModel.thinkingVerifiedAt
            else -> selectedModel.verifiedAt
        }

        return AppUser(
            userId = userId,
            nickname = prefs.getString("nickname", "用户") ?: "用户",
            datingStyle = prefs.getString("datingStyle", "真诚直接型") ?: "真诚直接型",
            city = prefs.getString("city", "") ?: "",
            preferredTone = prefs.getString("preferredTone", "自然、不油腻、有边界感") ?: "自然、不油腻、有边界感",
            aiProviderMode = providerMode,
            serverBaseUrl = prefs.getString("serverBaseUrl", AppConfig.DEFAULT_SERVER_BASE_URL) ?: AppConfig.DEFAULT_SERVER_BASE_URL,
            customBaseUrl = prefs.getString("customBaseUrl", prefs.getString("backendBaseUrl", "") ?: "") ?: "",
            customApiKey = prefs.getString("customApiKey", prefs.getString("backendApiKey", "") ?: "") ?: "",
            aiModels = models,
            selectedAiModelId = selectedId,
            thinkingEnabled = thinkingEnabled,
            aiVerified = selectedVerified,
            aiVerifiedAt = selectedVerifiedAt,
        )
    }

    fun saveUser(user: AppUser) {
        val oldBaseUrl = prefs.getString("serverBaseUrl", AppConfig.DEFAULT_SERVER_BASE_URL) ?: AppConfig.DEFAULT_SERVER_BASE_URL
        val oldCustomBaseUrl = prefs.getString("customBaseUrl", "") ?: ""
        val oldCustomApiKey = prefs.getString("customApiKey", "") ?: ""
        val oldModels = if (prefs.contains("aiModels")) aiModelsFromPrefs() else legacyAiModels()
        val oldModelsById = oldModels.associateBy { it.id }

        val newBaseUrl = user.serverBaseUrl.trim().trimEnd('/').ifBlank { AppConfig.DEFAULT_SERVER_BASE_URL }
        val newCustomBaseUrl = user.customBaseUrl.trim().trimEnd('/')
        val newCustomApiKey = user.customApiKey.trim()
        val serverChanged = oldBaseUrl.trim().trimEnd('/') != newBaseUrl
        val customCredentialsChanged = oldCustomBaseUrl.trim().trimEnd('/') != newCustomBaseUrl || oldCustomApiKey != newCustomApiKey
        val seenIds = mutableSetOf<String>()
        val normalizedModels = mergeOfficialModels(user.aiModels)
            .mapNotNull { draft ->
                val id = draft.id.ifBlank { UUID.randomUUID().toString() }
                val name = draft.name.trim()
                if (name.isBlank() || !seenIds.add(id)) {
                    null
                } else {
                    val old = oldModelsById[id]
                    val provider = if (draft.provider == AiProviderMode.CUSTOM) AiProviderMode.CUSTOM else AiProviderMode.OFFICIAL
                    val modelChanged = old == null ||
                        old.name != name ||
                        old.supportsThinking != draft.supportsThinking ||
                        old.provider != provider
                    val clearVerification = modelChanged ||
                        (provider == AiProviderMode.OFFICIAL && serverChanged) ||
                        (provider == AiProviderMode.CUSTOM && customCredentialsChanged)
                    draft.copy(
                        id = id,
                        name = name,
                        displayName = draft.displayName.ifBlank { name },
                        provider = provider,
                        normalVerified = if (clearVerification) false else draft.normalVerified,
                        thinkingVerified = if (clearVerification) false else draft.thinkingVerified,
                        verifiedAt = if (clearVerification) "" else draft.verifiedAt,
                        thinkingVerifiedAt = if (clearVerification) "" else draft.thinkingVerifiedAt,
                    )
                }
            }

        val normalizedMode = if (user.aiProviderMode == AiProviderMode.CUSTOM) AiProviderMode.CUSTOM else AiProviderMode.OFFICIAL
        val activeModels = normalizedModels.filter { it.provider == normalizedMode }
        val selectedId = user.selectedAiModelId.takeIf { id ->
            activeModels.any { it.id == id && it.normalVerified }
        } ?: activeModels.firstOrNull { it.normalVerified }?.id
            ?: activeModels.firstOrNull()?.id
            ?: ""
        val selectedModel = normalizedModels.firstOrNull { it.id == selectedId }
        val keepThinkingEnabled = user.thinkingEnabled &&
            selectedModel?.normalVerified == true &&
            selectedModel.supportsThinking &&
            selectedModel.thinkingVerified
        val verifiedAt = if (keepThinkingEnabled) {
            selectedModel?.thinkingVerifiedAt.orEmpty()
        } else {
            selectedModel?.verifiedAt.orEmpty()
        }

        prefs.edit()
            .putString("userId", user.userId.ifBlank { userId() })
            .putString("nickname", user.nickname.trim().ifBlank { "用户" })
            .putString("datingStyle", user.datingStyle.trim().ifBlank { "真诚直接型" })
            .putString("city", user.city.trim())
            .putString("preferredTone", user.preferredTone.trim().ifBlank { "自然、不油腻、有边界感" })
            .putString("aiProviderMode", normalizedMode)
            .putString("serverBaseUrl", newBaseUrl)
            .putString("customBaseUrl", newCustomBaseUrl)
            .putString("customApiKey", newCustomApiKey)
            .remove("backendBaseUrl")
            .remove("backendApiKey")
            .putString("aiModels", JSONArray(normalizedModels.map { it.toJson() }).toString())
            .putString("selectedAiModelId", selectedId)
            .putBoolean("thinkingEnabled", keepThinkingEnabled)
            .putBoolean("aiVerified", selectedModel?.normalVerified == true)
            .putString("aiVerifiedAt", verifiedAt)
            .apply()
    }

    fun saveOfficialModels(officialModels: List<AiModelConfig>) {
        if (officialModels.isEmpty()) return
        val current = user()
        val existingById = current.aiModels.associateBy { it.id }
        val normalizedOfficial = officialModels
            .filter { it.id.isNotBlank() && it.name.isNotBlank() }
            .distinctBy { it.id }
            .map { remote ->
                val existing = existingById[remote.id]
                val sameModel = existing != null &&
                    existing.name == remote.name &&
                    existing.supportsThinking == remote.supportsThinking
                remote.copy(
                    provider = AiProviderMode.OFFICIAL,
                    normalVerified = if (sameModel) existing.normalVerified else false,
                    thinkingVerified = if (sameModel) existing.thinkingVerified else false,
                    verifiedAt = if (sameModel) existing.verifiedAt else "",
                    thinkingVerifiedAt = if (sameModel) existing.thinkingVerifiedAt else "",
                )
            }
        val custom = current.aiModels.filter { it.provider == AiProviderMode.CUSTOM }
        saveUser(current.copy(aiModels = normalizedOfficial + custom))
    }

    fun markAiModelVerified(modelId: String, thinking: Boolean) {
        val current = user()
        val time = now()
        val models = current.aiModels.map { model ->
            if (model.id != modelId) {
                model
            } else if (thinking) {
                model.copy(
                    normalVerified = true,
                    thinkingVerified = true,
                    verifiedAt = model.verifiedAt.ifBlank { time },
                    thinkingVerifiedAt = time,
                )
            } else {
                model.copy(normalVerified = true, verifiedAt = time)
            }
        }
        saveUser(current.copy(aiModels = models, selectedAiModelId = current.selectedAiModelId.ifBlank { modelId }))
    }

    fun ensureSeedData() {
        if (people().isEmpty()) {
            savePerson(
                PersonProfile(
                    id = UUID.randomUUID().toString(),
                    alias = "默认对象",
                    relationshipStage = "暧昧中",
                    personalityTags = "慢热、理性",
                    likes = "咖啡、散步、轻松聊天",
                    dislikes = "太吵、太晚、被追问",
                    talkedTopics = "工作节奏、喜欢的饮品",
                    nextTopics = "最近想去但还没去的地方",
                    notes = "优先安排公开、好离开的地点，保持低压力。",
                    updatedAt = now(),
                )
            )
        }
    }

    fun people(): List<PersonProfile> = readArray("people").map { PersonProfile.fromJson(it) }

    fun personByAlias(alias: String): PersonProfile? = people().firstOrNull { it.alias == alias }

    fun savePerson(person: PersonProfile) {
        val list = people().filterNot { it.id == person.id }.toMutableList()
        list.add(0, person.copy(updatedAt = now()))
        writeArray("people", list.map { it.toJson() }, 100)
    }

    fun deletePerson(id: String) {
        writeArray("people", people().filterNot { it.id == id }.map { it.toJson() }, 100)
    }

    fun deleteItem(key: String, id: String) {
        writeArray(key, readArray(key).filterNot { it.optString("id") == id }, 200)
    }

    fun addGeneration(advice: Advice): JSONObject {
        val item = advice.toJson()
            .put("id", UUID.randomUUID().toString())
            .put("createdAt", now())
            .put("isFavorite", false)
        prepend("generations", item, 200)
        return item
    }

    fun generations(type: String? = null, keyword: String = ""): List<JSONObject> {
        return readArray("generations").filter {
            (type == null || it.optString("type") == type) &&
                (keyword.isBlank() || it.toString().contains(keyword, ignoreCase = true))
        }
    }

    fun favorites(keyword: String = ""): List<JSONObject> {
        return readArray("favorites").filter {
            keyword.isBlank() || it.toString().contains(keyword, ignoreCase = true)
        }
    }

    fun addFavorite(title: String, content: String, type: String) {
        prepend(
            "favorites",
            JSONObject()
                .put("id", UUID.randomUUID().toString())
                .put("title", title)
                .put("content", content)
                .put("type", type)
                .put("createdAt", now()),
            200,
        )
    }

    fun addDateRecord(
        personAlias: String,
        location: String,
        resultSummary: String,
        nextAction: String,
        personId: String = "",
    ) {
        prepend(
            "dateRecords",
            JSONObject()
                .put("id", UUID.randomUUID().toString())
                .put("personId", personId)
                .put("personAlias", personAlias)
                .put("location", location)
                .put("resultSummary", resultSummary)
                .put("nextAction", nextAction)
                .put("createdAt", now()),
            200,
        )
    }

    fun dateRecords(keyword: String = ""): List<JSONObject> {
        return readArray("dateRecords").filter {
            keyword.isBlank() || it.toString().contains(keyword, ignoreCase = true)
        }
    }

    fun clearAllUserData() {
        prefs.edit()
            .remove("people")
            .remove("generations")
            .remove("favorites")
            .remove("dateRecords")
            .apply()
        ensureSeedData()
    }

    private fun userId(): String {
        val existing = prefs.getString("userId", "") ?: ""
        if (existing.isNotBlank()) {
            return existing
        }
        val created = UUID.randomUUID().toString()
        prefs.edit().putString("userId", created).apply()
        return created
    }

    private fun selectedModelId(models: List<AiModelConfig>, providerMode: String): String {
        val saved = prefs.getString("selectedAiModelId", "") ?: ""
        val activeModels = models.filter { it.provider == providerMode }
        return saved.takeIf { id -> activeModels.any { it.id == id } }
            ?: activeModels.firstOrNull { it.normalVerified }?.id
            ?: activeModels.firstOrNull()?.id
            ?: ""
    }

    private fun aiModelsFromPrefs(): List<AiModelConfig> {
        return readArray("aiModels")
            .map { AiModelConfig.fromJson(it) }
            .filter { it.id.isNotBlank() && it.name.isNotBlank() }
    }

    private fun mergeOfficialModels(models: List<AiModelConfig>): List<AiModelConfig> {
        val existingById = models.associateBy { it.id }
        val officialSource = models.filter { it.provider != AiProviderMode.CUSTOM }.ifEmpty { officialAiModels() }
        val official = officialSource.distinctBy { it.id }.map { official ->
            val existing = existingById[official.id]
            if (existing == null) {
                official.copy(provider = AiProviderMode.OFFICIAL)
            } else {
                official.copy(
                    provider = AiProviderMode.OFFICIAL,
                    normalVerified = existing.normalVerified,
                    thinkingVerified = existing.thinkingVerified,
                    verifiedAt = existing.verifiedAt,
                    thinkingVerifiedAt = existing.thinkingVerifiedAt,
                )
            }
        }
        val custom = models.filter { it.provider == AiProviderMode.CUSTOM }
        return official + custom
    }

    private fun legacyAiModels(): List<AiModelConfig> {
        val hasLegacyModel = prefs.contains("aiModelName") ||
            prefs.contains("aiReasoningMode") ||
            prefs.contains("backendVerified") ||
            prefs.contains("aiVerified")
        if (!hasLegacyModel) return emptyList()

        val modelName = prefs.getString("aiModelName", "")?.trim().orEmpty().ifBlank { "deepseek-chat" }
        val oldMode = prefs.getString("aiReasoningMode", "auto") ?: "auto"
        val oldVerified = prefs.getBoolean("aiVerified", false)
        val oldVerifiedAt = prefs.getString("aiVerifiedAt", "") ?: ""
        val supportsThinking = modelName.contains("deepseek", ignoreCase = true) || oldMode == "thinking"
        return listOf(
            AiModelConfig(
                id = "default-model",
                name = modelName,
                displayName = modelName,
                provider = AiProviderMode.CUSTOM,
                creditCost = 0,
                supportsThinking = supportsThinking,
                normalVerified = oldVerified && oldMode != "thinking",
                thinkingVerified = oldVerified && oldMode == "thinking",
                verifiedAt = if (oldVerified && oldMode != "thinking") oldVerifiedAt else "",
                thinkingVerifiedAt = if (oldVerified && oldMode == "thinking") oldVerifiedAt else "",
            )
        )
    }

    private fun prepend(key: String, item: JSONObject, limit: Int) {
        val next = mutableListOf(item)
        next.addAll(readArray(key).take(limit - 1))
        writeArray(key, next, limit)
    }

    private fun readArray(key: String): List<JSONObject> {
        val arr = JSONArray(prefs.getString(key, "[]") ?: "[]")
        val list = mutableListOf<JSONObject>()
        repeat(arr.length()) { index ->
            arr.optJSONObject(index)?.let { list += it }
        }
        return list
    }

    private fun writeArray(key: String, values: List<JSONObject>, limit: Int) {
        val arr = JSONArray()
        values.take(limit).forEach { arr.put(it) }
        prefs.edit().putString(key, arr.toString()).apply()
    }
}
