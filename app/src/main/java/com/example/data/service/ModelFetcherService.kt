package com.example.data.service

import android.util.Log
import com.example.data.db.ModelInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class ModelFetcherService {

    companion object {
        private const val TAG = "ModelFetcherService"
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun fetchModelsFromBaseUrl(
        baseUrl: String,
        apiKey: String = "",
        provider: String = ""
    ): List<ModelInfo> = withContext(Dispatchers.IO) {
        val cleanUrl = baseUrl.trim().trimEnd('/')
        if (cleanUrl.isBlank()) return@withContext emptyList()

        val candidateUrls = buildCandidateUrls(cleanUrl, apiKey, provider)
        Log.d(TAG, "Fetching models for $baseUrl. Candidate URLs: $candidateUrls")

        for (candidate in candidateUrls) {
            try {
                val requestBuilder = Request.Builder().url(candidate)
                if (apiKey.isNotBlank()) {
                    requestBuilder.header("Authorization", "Bearer $apiKey")
                    requestBuilder.header("x-api-key", apiKey)
                }

                val response = client.newCall(requestBuilder.build()).execute()
                val bodyStr = response.body?.string()

                if (response.isSuccessful && !bodyStr.isNullOrBlank()) {
                    val parsed = parseModelListJson(bodyStr, baseUrl)
                    if (parsed.isNotEmpty()) {
                        Log.d(TAG, "Successfully fetched ${parsed.size} models from $candidate")
                        return@withContext parsed
                    }
                } else {
                    Log.w(TAG, "Candidate $candidate returned code ${response.code}: $bodyStr")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Error trying candidate $candidate: ${e.message}")
            }
        }

        emptyList()
    }

    private fun buildCandidateUrls(cleanUrl: String, apiKey: String, provider: String): List<String> {
        val list = mutableListOf<String>()

        if (provider.equals("google", ignoreCase = true) || cleanUrl.contains("googleapis")) {
            val keyParam = if (apiKey.isNotBlank()) "?key=$apiKey" else ""
            list.add("$cleanUrl/models$keyParam")
            list.add("$cleanUrl/v1beta/models$keyParam")
        }

        if (provider.equals("ollama", ignoreCase = true) || cleanUrl.contains("11434")) {
            val root = if (cleanUrl.endsWith("/v1")) cleanUrl.removeSuffix("/v1") else cleanUrl
            list.add("$root/api/tags")
        }

        if (cleanUrl.endsWith("/models")) {
            list.add(cleanUrl)
        } else {
            list.add("$cleanUrl/models")
            list.add("$cleanUrl/v1/models")
            list.add("$cleanUrl/api/v1/models")
            if (cleanUrl.endsWith("/v1")) {
                val parent = cleanUrl.removeSuffix("/v1").trimEnd('/')
                list.add("$parent/v1/models")
                list.add("$parent/models")
            }
        }

        return list.distinct()
    }

    fun parseModelListJson(jsonStr: String, targetBaseUrl: String): List<ModelInfo> {
        val result = mutableListOf<ModelInfo>()
        try {
            val rootObj = try { JSONObject(jsonStr) } catch (e: Exception) { null }
            val rootArray = try { JSONArray(jsonStr) } catch (e: Exception) { null }

            val itemsArray: JSONArray? = when {
                rootObj != null && rootObj.has("data") -> rootObj.optJSONArray("data")
                rootObj != null && rootObj.has("models") -> rootObj.optJSONArray("models")
                rootArray != null -> rootArray
                else -> null
            }

            if (itemsArray == null) return emptyList()

            for (i in 0 until itemsArray.length()) {
                val item = itemsArray.optJSONObject(i) ?: continue
                val modelInfo = parseSingleModelItem(item, targetBaseUrl) ?: continue
                result.add(modelInfo)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse model list JSON: ${e.message}", e)
        }
        return result
    }

    private fun parseSingleModelItem(obj: JSONObject, targetBaseUrl: String): ModelInfo? {
        val rawId = obj.optString("api_name")
            .ifEmpty { obj.optString("id") }
            .ifEmpty { obj.optString("name") }
            .ifEmpty { obj.optString("model") }

        if (rawId.isBlank()) return null

        val cleanModelId = if (rawId.startsWith("models/")) rawId.removePrefix("models/") else rawId
        val name = obj.optString("name").ifEmpty { obj.optString("displayName").ifEmpty { cleanModelId } }
        
        var company = obj.optString("company")
        if (company.isBlank()) company = obj.optString("owned_by")
        if (company.isBlank()) {
            val detailsObj = obj.optJSONObject("details")
            if (detailsObj != null) company = detailsObj.optString("family")
        }
        if (company.isBlank() && cleanModelId.contains("/")) {
            company = cleanModelId.substringBefore("/").replace("~", "").replaceFirstChar { it.uppercase() }
        }

        val description = obj.optString("description").ifEmpty { null }

        var contextWindow = obj.optLong("context_window", 0L)
        if (contextWindow <= 0) contextWindow = obj.optLong("context_length", 0L)
        if (contextWindow <= 0) contextWindow = obj.optLong("inputTokenLimit", 0L)
        
        val topProvider = obj.optJSONObject("top_provider")
        if (contextWindow <= 0 && topProvider != null) {
            contextWindow = topProvider.optLong("context_length", 0L)
        }

        var maxTokens = obj.optLong("max_tokens", 0L)
        if (maxTokens <= 0) maxTokens = obj.optLong("outputTokenLimit", 0L)
        if (maxTokens <= 0) maxTokens = obj.optLong("max_completion_tokens", 0L)
        if (maxTokens <= 0 && topProvider != null) {
            maxTokens = topProvider.optLong("max_completion_tokens", 0L)
        }

        var promptPrice: String? = null
        var completionPrice: String? = null
        var cachePrice: String? = null

        val pricingObj = obj.optJSONObject("pricing")
        if (pricingObj != null) {
            promptPrice = pricingObj.opt("prompt")?.toString()
            completionPrice = pricingObj.opt("completion")?.toString()
            cachePrice = pricingObj.opt("cache")?.toString()
                ?: pricingObj.opt("input_cache_read")?.toString()
        }

        var supportsPromptCache = obj.optBoolean("supports_prompt_cache", false)
        if (!supportsPromptCache && !cachePrice.isNullOrBlank() && cachePrice != "0" && cachePrice != "null") {
            supportsPromptCache = true
        }

        var inputModalities = "text"
        var outputModalities = "text"

        val archObj = obj.optJSONObject("architecture")
        if (archObj != null) {
            val inputStr = archObj.optString("input")
            if (inputStr.isNotBlank()) {
                inputModalities = inputStr
            } else {
                val inputArr = archObj.optJSONArray("input_modalities")
                if (inputArr != null && inputArr.length() > 0) {
                    val list = mutableListOf<String>()
                    for (i in 0 until inputArr.length()) list.add(inputArr.optString(i))
                    inputModalities = list.joinToString("+")
                }
            }

            val outputStr = archObj.optString("output")
            if (outputStr.isNotBlank()) {
                outputModalities = outputStr
            } else {
                val outputArr = archObj.optJSONArray("output_modalities")
                if (outputArr != null && outputArr.length() > 0) {
                    val list = mutableListOf<String>()
                    for (i in 0 until outputArr.length()) list.add(outputArr.optString(i))
                    outputModalities = list.joinToString("+")
                }
            }

            val modality = archObj.optString("modality")
            if (modality.contains("->")) {
                val parts = modality.split("->")
                if (parts.size >= 2) {
                    if (inputModalities == "text") inputModalities = parts[0].trim()
                    if (outputModalities == "text") outputModalities = parts[1].trim()
                }
            }
        }

        var supportedApisStr: String? = null
        val supportApisArr = obj.optJSONArray("support_apis")
        if (supportApisArr != null && supportApisArr.length() > 0) {
            val apis = mutableListOf<String>()
            for (i in 0 until supportApisArr.length()) apis.add(supportApisArr.optString(i))
            supportedApisStr = apis.joinToString(", ")
        } else {
            val paramsArr = obj.optJSONArray("supported_parameters")
            if (paramsArr != null && paramsArr.length() > 0) {
                supportedApisStr = "OpenAI compatible parameters"
            }
        }

        return ModelInfo(
            id = "$targetBaseUrl::$cleanModelId",
            modelId = cleanModelId,
            baseUrl = targetBaseUrl,
            name = name,
            company = company.ifBlank { null },
            description = description,
            contextWindow = contextWindow,
            maxTokens = maxTokens,
            supportsPromptCache = supportsPromptCache,
            inputModalities = inputModalities,
            outputModalities = outputModalities,
            promptPrice = promptPrice,
            completionPrice = completionPrice,
            cachePrice = cachePrice,
            supportedApis = supportedApisStr,
            updatedAt = System.currentTimeMillis()
        )
    }
}
