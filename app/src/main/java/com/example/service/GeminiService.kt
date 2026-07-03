package com.example.service

import android.util.Log
import com.example.BuildConfig
import com.example.data.entity.MccCollection
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object GeminiService {
    private const val TAG = "GeminiService"
    
    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun parseMilkCollection(base64Data: String, mimeType: String): List<MccCollection> {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.e(TAG, "Gemini API key is missing or is the default placeholder.")
            throw IllegalStateException("API_KEY_MISSING")
        }

        // Using the recommended model for basic/multimodal text tasks
        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey"
        
        val systemInstruction = """
            You are a professional Sudha Dairy Supervisor Assistant. Analyze the uploaded milk collection report document (image or PDF).
            Extract all individual daily milk collection records.
            For each record, extract:
            - producerCode (String)
            - producerName (String)
            - village (String)
            - milkType (String, strictly either "Cow" or "Buffalo")
            - quantityLiters (Double)
            - fatPercentage (Double)
            - snfPercentage (Double)
            - clrReading (Double)
            - temperature (Double)
            - ratePerLiter (Double)
            - totalAmount (Double)
            - dateString (String, in format dd-MM-yyyy)

            Output MUST be a strict, raw JSON array of objects containing these exact keys:
            "producerCode", "producerName", "village", "milkType", "quantityLiters", "fatPercentage", "snfPercentage", "clrReading", "temperature", "ratePerLiter", "totalAmount", "dateString".
            
            Do NOT include markdown block characters like ```json. Output ONLY the raw JSON string array.
            If a value is missing, calculate or default: SNF is (clr/4) + (0.2*fat) + 0.36, temperature default is 4.0, dateString default is today "03-07-2026".
        """.trimIndent()

        // Build Gemini API payload
        val jsonPayload = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", "Extract all dairy collection records from this file. Return JSON array matching requested format.")
                        })
                        put(JSONObject().apply {
                            put("inlineData", JSONObject().apply {
                                put("mimeType", mimeType)
                                put("data", base64Data)
                            })
                        })
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("responseMimeType", "application/json")
                put("temperature", 0.1) // Low temperature for high extraction accuracy
            })
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().apply {
                    put(JSONObject().apply {
                        put("text", systemInstruction)
                    })
                })
            })
        }

        val mediaType = "application/json; charset=utf-8".toMediaType()
        val requestBody = jsonPayload.toString().toRequestBody(mediaType)
        
        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val errorBody = response.body?.string() ?: ""
                Log.e(TAG, "Gemini API Request failed: ${response.code} - $errorBody")
                throw Exception("Gemini API Error: ${response.code} - $errorBody")
            }

            val bodyString = response.body?.string() ?: throw Exception("Empty response body")
            Log.d(TAG, "Raw Response: $bodyString")
            
            val responseJson = JSONObject(bodyString)
            val candidates = responseJson.optJSONArray("candidates")
            val firstCandidate = candidates?.optJSONObject(0)
            val content = firstCandidate?.optJSONObject("content")
            val parts = content?.optJSONArray("parts")
            val firstPart = parts?.optJSONObject(0)
            val rawText = firstPart?.optString("text") ?: throw Exception("No text returned in Gemini response")

            Log.d(TAG, "Extracted raw text: $rawText")

            val collections = mutableListOf<MccCollection>()
            val jsonArray = JSONArray(rawText.trim())
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                
                // Parse and map to MccCollection entity safely
                val mccCol = MccCollection(
                    mccName = obj.optString("village", "Direct Farmer Collection").ifEmpty { "Direct Farmer Collection" },
                    milkType = obj.optString("milkType", "Cow").ifEmpty { "Cow" },
                    quantityLiters = obj.optDouble("quantityLiters", 0.0),
                    fatPercentage = obj.optDouble("fatPercentage", 0.0),
                    snfPercentage = obj.optDouble("snfPercentage", 0.0),
                    clrReading = obj.optDouble("clrReading", 0.0),
                    temperature = obj.optDouble("temperature", 4.0),
                    ratePerLiter = obj.optDouble("ratePerLiter", 0.0),
                    totalAmount = obj.optDouble("totalAmount", 0.0),
                    timestamp = System.currentTimeMillis(),
                    supervisorNotes = "AI Extracted",
                    producerCode = obj.optString("producerCode", ""),
                    producerName = obj.optString("producerName", ""),
                    village = obj.optString("village", ""),
                    dateString = obj.optString("dateString", "")
                )
                collections.add(mccCol)
            }
            return collections
        }
    }
}
