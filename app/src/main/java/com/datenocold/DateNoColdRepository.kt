package com.datenocold

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

class DateNoColdRepository(context: Context) {
    private val store = LocalStore(context.applicationContext)

    init {
        store.ensureSeedData()
    }

    fun user(): AppUser = store.user()

    fun saveUser(user: AppUser) = store.saveUser(user)

    fun saveOfficialModels(models: List<AiModelConfig>) = store.saveOfficialModels(models)

    fun markAiModelVerified(modelId: String, thinking: Boolean) = store.markAiModelVerified(modelId, thinking)

    fun people(): List<PersonProfile> = store.people()

    fun savePerson(person: PersonProfile) = store.savePerson(person)

    fun deletePerson(id: String) = store.deletePerson(id)

    fun generations(type: String? = null, keyword: String = ""): List<JSONObject> = store.generations(type, keyword)

    fun addGeneration(advice: Advice): JSONObject = store.addGeneration(advice)

    fun favorites(keyword: String = ""): List<JSONObject> = store.favorites(keyword)

    fun addFavorite(title: String, content: String, type: String) = store.addFavorite(title, content, type)

    fun dateRecords(keyword: String = ""): List<JSONObject> = store.dateRecords(keyword)

    fun deleteItem(key: String, id: String) = store.deleteItem(key, id)

    fun clearAllUserData() = store.clearAllUserData()

    fun now(): String = store.now()

    fun addDateRecord(
        personAlias: String,
        location: String,
        resultSummary: String,
        nextAction: String,
        personId: String = "",
    ) = store.addDateRecord(personAlias, location, resultSummary, nextAction, personId)

    suspend fun generateAdvice(user: AppUser, type: String, title: String, details: Map<String, String>): Advice {
        return withContext(Dispatchers.IO) {
            requestAdvice(user, type, title, details)
        }
    }

    suspend fun validateModel(user: AppUser, model: AiModelConfig, thinking: Boolean) {
        withContext(Dispatchers.IO) {
            validateAiModel(user, model, thinking)
        }
    }

    suspend fun syncOfficialModels(user: AppUser) {
        withContext(Dispatchers.IO) {
            saveOfficialModels(fetchOfficialModels(user))
        }
    }
}
