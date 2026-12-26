package com.example.data.repository

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "HappyHomeAI"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class ScannedPartResult(
    val partName: String = "",
    val brand: String = "",
    val modelNumber: String = "",
    val partCode: String = "",
    val printedMrp: String = "",
    val applianceType: String = "AC",
    val specifications: String = ""
)

data class PartFinderSuggestion(
    val partName: String = "",
    val partCode: String = "",
    val reason: String = "",
    val searchQuery: String = "",
    val caution: String = ""
)

class AiRepository {

    private val technicianSystemInstruction = content {
        text(
            "You are a senior appliance service engineer inside HAPPY HOME helping field service technicians diagnose " +
                "AC, Refrigerator, Washing Machine, and Inverter PCB faults. " +
                "Respond clearly in the SAME language the user writes (fluent natural Telugu when asked in Telugu, " +
                "or English when asked in English). Always include: " +
                "1) Step-by-step troubleshooting, " +
                "2) Expected electrical/voltage/ohm readings, " +
                "3) Multimeter testing method, " +
                "4) Component function & likely fault, " +
                "5) Electrical safety warnings (discharge capacitors, isolate mains). Keep formatting clean and practical for mobile field use."
        )
    }

    private fun buildChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = technicianSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val scanPartSchema = Schema.obj(
        properties = mapOf(
            "partName" to Schema.string(description = "Name of the spare part visible on label or photo"),
            "brand" to Schema.string(description = "Manufacturer brand if visible, else empty string"),
            "modelNumber" to Schema.string(description = "Model number if printed, else empty string"),
            "partCode" to Schema.string(description = "Part code / SKU if printed, else empty string"),
            "printedMrp" to Schema.string(description = "Exact printed MRP digits only if clearly readable, otherwise empty string. NEVER invent or guess a price."),
            "applianceType" to Schema.enumeration(listOf("AC", "REFRIGERATOR", "WASHING_MACHINE", "PCB")),
            "specifications" to Schema.string(description = "Voltage, capacitance, dimensions, or visible ratings")
        )
    )

    private fun buildScanModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = scanPartSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val partFinderSchema = Schema.obj(
        properties = mapOf(
            "suggestions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "partName" to Schema.string(description = "Compatible spare part name"),
                        "partCode" to Schema.string(description = "Common part code if known, else empty"),
                        "reason" to Schema.string(description = "Why it matches the model or error code"),
                        "searchQuery" to Schema.string(description = "Best Google Image search query"),
                        "caution" to Schema.string(description = "Unverified compatibility warning to double-check before ordering")
                    )
                )
            ),
            "summary" to Schema.string(description = "Short technical guidance note")
        )
    )

    private fun buildPartFinderModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = partFinderSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryChat by lazy { buildChatModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackChat by lazy { buildChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }
    private val primaryScan by lazy { buildScanModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackScan by lazy { buildScanModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }
    private val primaryFinder by lazy { buildPartFinderModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackFinder by lazy { buildPartFinderModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun sendTechnicianMessage(
        history: List<Content>,
        userPrompt: String,
        image: Bitmap?,
        preferTelugu: Boolean,
        onStreamChunk: (String) -> Unit
    ): Result<String> {
        return try {
            val promptContent = content {
                image?.let { image(it) }
                val langHint = if (preferTelugu) "[Please reply in clear Telugu with English technical terms/units] " else ""
                text(langHint + userPrompt)
            }
            val fullText = runWithFallback(primaryChat, fallbackChat) { model ->
                val chat = model.startChat(history = history)
                val buffer = StringBuilder()
                chat.sendMessageStream(promptContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onStreamChunk(buffer.toString())
                    }
                }
                buffer.toString()
            }
            if (fullText.isBlank()) Result.failure(IllegalStateException("Empty AI response. Please try again."))
            else Result.success(fullText)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Chat timed out", e)
            Result.failure(Exception("AI request timed out. Please check network and retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Technician AI failed", e)
            Result.failure(e)
        }
    }

    suspend fun scanSparePartImage(bitmap: Bitmap): Result<ScannedPartResult> {
        return try {
            val prompt = content {
                image(bitmap)
                text(
                    "Extract spare part details from this label or photo. " +
                        "CRITICAL: If the printed MRP price is NOT clearly readable, return empty string \"\" for printedMrp. " +
                        "Never guess or invent prices."
                )
            }
            val jsonStr = runWithFallback(primaryScan, fallbackScan) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            val obj = JSONObject(jsonStr)
            Result.success(
                ScannedPartResult(
                    partName = obj.optString("partName", ""),
                    brand = obj.optString("brand", ""),
                    modelNumber = obj.optString("modelNumber", ""),
                    partCode = obj.optString("partCode", ""),
                    printedMrp = obj.optString("printedMrp", ""),
                    applianceType = obj.optString("applianceType", "AC"),
                    specifications = obj.optString("specifications", "")
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Scanner timed out", e)
            Result.failure(Exception("Scan timed out. Try a clearer photo or retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Spare part scan failed", e)
            Result.failure(e)
        }
    }

    suspend fun findCompatibleParts(
        appliance: String,
        brand: String,
        modelNumber: String,
        serialNumber: String,
        errorCode: String,
        image: Bitmap?
    ): Result<Pair<String, List<PartFinderSuggestion>>> {
        return try {
            val prompt = content {
                image?.let { image(it) }
                text(
                    "Suggest potentially compatible replacement spare parts for:\n" +
                        "Appliance: $appliance\nBrand: $brand\nModel: $modelNumber\n" +
                        "Serial: $serialNumber\nError Code: $errorCode\n" +
                        "Clearly mark every suggestion as unverified until physical compatibility is confirmed."
                )
            }
            val jsonStr = runWithFallback(primaryFinder, fallbackFinder) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            val obj = JSONObject(jsonStr)
            val summary = obj.optString("summary", "")
            val arr = obj.optJSONArray("suggestions")
            val list = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val item = arr.optJSONObject(i) ?: continue
                        add(
                            PartFinderSuggestion(
                                partName = item.optString("partName", ""),
                                partCode = item.optString("partCode", ""),
                                reason = item.optString("reason", ""),
                                searchQuery = item.optString("searchQuery", "$brand $modelNumber ${item.optString("partName", "")}"),
                                caution = item.optString("caution", "Unverified — confirm pinout & dimensions physically.")
                            )
                        )
                    }
                }
            }
            Result.success(summary to list)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Part finder timed out", e)
            Result.failure(Exception("Part Finder timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Part finder failed", e)
            Result.failure(e)
        }
    }
}
