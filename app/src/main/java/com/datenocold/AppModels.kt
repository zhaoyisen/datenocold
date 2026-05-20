package com.datenocold

import org.json.JSONArray
import org.json.JSONObject

object AiProviderMode {
    const val OFFICIAL = "official"
    const val CUSTOM = "custom"
}

data class Section(
    val title: String,
    val content: String,
    val tone: Tone = Tone.Normal,
)

enum class Tone {
    Normal,
    Primary,
    Warn,
    Good,
}

data class Advice(
    val type: String,
    val title: String,
    val inputSummary: String,
    val sections: List<Section>,
    val source: String = "AI 接口",
) {
    fun toPlainText(): String {
        return buildString {
            appendLine(title)
            appendLine("来源：$source")
            appendLine("输入：$inputSummary")
            sections.forEach {
                appendLine()
                appendLine("${it.title}：")
                appendLine(it.content)
            }
        }
    }

    fun toJson(): JSONObject {
        val array = JSONArray()
        sections.forEach {
            array.put(JSONObject().put("title", it.title).put("content", it.content).put("tone", it.tone.name))
        }
        return JSONObject()
            .put("type", type)
            .put("title", title)
            .put("inputSummary", inputSummary)
            .put("source", source)
            .put("sections", array)
    }

    companion object {
        fun fromJson(json: JSONObject): Advice {
            val sections = mutableListOf<Section>()
            val arr = json.optJSONArray("sections") ?: JSONArray()
            repeat(arr.length()) { index ->
                val item = arr.optJSONObject(index) ?: JSONObject()
                sections += Section(
                    item.optString("title"),
                    item.optString("content"),
                    runCatching { Tone.valueOf(item.optString("tone", Tone.Normal.name)) }.getOrDefault(Tone.Normal),
                )
            }
            return Advice(
                type = json.optString("type", "unknown"),
                title = json.optString("title", "生成结果"),
                inputSummary = json.optString("inputSummary"),
                sections = sections,
                source = json.optString("source", "AI 接口"),
            )
        }
    }
}

data class PersonProfile(
    val id: String,
    val alias: String,
    val relationshipStage: String,
    val personalityTags: String,
    val likes: String,
    val dislikes: String,
    val talkedTopics: String,
    val nextTopics: String,
    val notes: String,
    val updatedAt: String,
) {
    fun toJson(): JSONObject {
        return JSONObject()
            .put("id", id)
            .put("alias", alias)
            .put("relationshipStage", relationshipStage)
            .put("personalityTags", personalityTags)
            .put("likes", likes)
            .put("dislikes", dislikes)
            .put("talkedTopics", talkedTopics)
            .put("nextTopics", nextTopics)
            .put("notes", notes)
            .put("updatedAt", updatedAt)
    }

    companion object {
        fun fromJson(json: JSONObject): PersonProfile {
            return PersonProfile(
                id = json.optString("id"),
                alias = json.optString("alias", "默认对象"),
                relationshipStage = json.optString("relationshipStage", "不确定"),
                personalityTags = json.optString("personalityTags"),
                likes = json.optString("likes"),
                dislikes = json.optString("dislikes"),
                talkedTopics = json.optString("talkedTopics"),
                nextTopics = json.optString("nextTopics"),
                notes = json.optString("notes"),
                updatedAt = json.optString("updatedAt"),
            )
        }
    }
}

data class AiModelConfig(
    val id: String,
    val name: String,
    val displayName: String,
    val provider: String,
    val creditCost: Int,
    val supportsThinking: Boolean,
    val normalVerified: Boolean,
    val thinkingVerified: Boolean,
    val verifiedAt: String,
    val thinkingVerifiedAt: String,
) {
    fun toJson(): JSONObject {
        return JSONObject()
            .put("id", id)
            .put("name", name)
            .put("displayName", displayName)
            .put("provider", provider)
            .put("creditCost", creditCost)
            .put("supportsThinking", supportsThinking)
            .put("normalVerified", normalVerified)
            .put("thinkingVerified", thinkingVerified)
            .put("verifiedAt", verifiedAt)
            .put("thinkingVerifiedAt", thinkingVerifiedAt)
    }

    companion object {
        fun fromJson(json: JSONObject): AiModelConfig {
            return AiModelConfig(
                id = json.optString("id"),
                name = json.optString("name"),
                displayName = json.optString("displayName", json.optString("name")),
                provider = json.optString("provider", AiProviderMode.OFFICIAL),
                creditCost = json.optInt("creditCost", 0),
                supportsThinking = json.optBoolean("supportsThinking", false),
                normalVerified = json.optBoolean("normalVerified", false),
                thinkingVerified = json.optBoolean("thinkingVerified", false),
                verifiedAt = json.optString("verifiedAt"),
                thinkingVerifiedAt = json.optString("thinkingVerifiedAt"),
            )
        }
    }
}

data class AppUser(
    val userId: String,
    val nickname: String,
    val datingStyle: String,
    val city: String,
    val preferredTone: String,
    val aiProviderMode: String,
    val serverBaseUrl: String,
    val customBaseUrl: String,
    val customApiKey: String,
    val aiModels: List<AiModelConfig>,
    val selectedAiModelId: String,
    val thinkingEnabled: Boolean,
    val aiVerified: Boolean,
    val aiVerifiedAt: String,
)
