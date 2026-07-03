package com.example.viewmodel

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.util.Log
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.entity.BoothInspection
import com.example.data.entity.MccCollection
import com.example.data.repository.DairyRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class ReportPeriod {
    Today,
    Yesterday,
    Last7Days,
    ThisMonth,
    LastMonth,
    WholeYear,
    Custom
}

class DairyViewModel(private val repository: DairyRepository, val context: Context) : ViewModel() {

    private val sharedPrefs = context.getSharedPreferences("dairy_prefs", Context.MODE_PRIVATE)

    var autoContactNumber = mutableStateOf(sharedPrefs.getString("auto_contact_number", "") ?: "")
        private set

    var autoContactName = mutableStateOf(sharedPrefs.getString("auto_contact_name", "") ?: "")
        private set

    // Localization Preference
    var appLanguage = mutableStateOf(sharedPrefs.getString("app_lang", "en") ?: "en")
        private set

    // Security preferences
    var appPin = mutableStateOf(sharedPrefs.getString("app_pin", "") ?: "")
        private set

    var lockEnabled = mutableStateOf(sharedPrefs.getBoolean("lock_enabled", false))
        private set

    // Rate Chart configs (default is Cow: base 4.0 Fat/8.5 SNF = Rs 42, Buffalo: base 6.0 Fat/9.0 SNF = Rs 54)
    var cowBaseFat = mutableStateOf(sharedPrefs.getFloat("cow_base_fat", 4.0f))
    var cowBaseSnf = mutableStateOf(sharedPrefs.getFloat("cow_base_snf", 8.5f))
    var cowBaseRate = mutableStateOf(sharedPrefs.getFloat("cow_base_rate", 42.0f))
    var cowFatPremium = mutableStateOf(sharedPrefs.getFloat("cow_fat_premium", 0.10f))
    var cowSnfPremium = mutableStateOf(sharedPrefs.getFloat("cow_snf_premium", 0.15f))

    var buffaloBaseFat = mutableStateOf(sharedPrefs.getFloat("buffalo_base_fat", 6.0f))
    var buffaloBaseSnf = mutableStateOf(sharedPrefs.getFloat("buffalo_base_snf", 9.0f))
    var buffaloBaseRate = mutableStateOf(sharedPrefs.getFloat("buffalo_base_rate", 54.0f))
    var buffaloFatPremium = mutableStateOf(sharedPrefs.getFloat("buffalo_fat_premium", 0.12f))
    var buffaloSnfPremium = mutableStateOf(sharedPrefs.getFloat("buffalo_snf_premium", 0.18f))

    // PDF processing state
    var isUploadingPdf = mutableStateOf(false)
    var uploadStatus = mutableStateOf("")

    fun saveAutoContactNumber(number: String) {
        sharedPrefs.edit().putString("auto_contact_number", number).apply()
        autoContactNumber.value = number
    }

    fun saveAutoContactName(name: String) {
        sharedPrefs.edit().putString("auto_contact_name", name).apply()
        autoContactName.value = name
    }

    fun setAppLanguage(lang: String) {
        sharedPrefs.edit().putString("app_lang", lang).apply()
        appLanguage.value = lang
    }

    fun setAppPin(pin: String) {
        sharedPrefs.edit().putString("app_pin", pin).apply()
        appPin.value = pin
    }

    fun setLockEnabled(enabled: Boolean) {
        sharedPrefs.edit().putBoolean("lock_enabled", enabled).apply()
        lockEnabled.value = enabled
    }

    fun saveCowRateChart(baseFat: Float, baseSnf: Float, baseRate: Float, fatPrem: Float, snfPrem: Float) {
        sharedPrefs.edit()
            .putFloat("cow_base_fat", baseFat)
            .putFloat("cow_base_snf", baseSnf)
            .putFloat("cow_base_rate", baseRate)
            .putFloat("cow_fat_premium", fatPrem)
            .putFloat("cow_snf_premium", snfPrem)
            .apply()
        cowBaseFat.value = baseFat
        cowBaseSnf.value = baseSnf
        cowBaseRate.value = baseRate
        cowFatPremium.value = fatPrem
        cowSnfPremium.value = snfPrem
    }

    fun saveBuffaloRateChart(baseFat: Float, baseSnf: Float, baseRate: Float, fatPrem: Float, snfPrem: Float) {
        sharedPrefs.edit()
            .putFloat("buffalo_base_fat", baseFat)
            .putFloat("buffalo_base_snf", baseSnf)
            .putFloat("buffalo_base_rate", baseRate)
            .putFloat("buffalo_fat_premium", fatPrem)
            .putFloat("buffalo_snf_premium", snfPrem)
            .apply()
        buffaloBaseFat.value = baseFat
        buffaloBaseSnf.value = baseSnf
        buffaloBaseRate.value = baseRate
        buffaloFatPremium.value = fatPrem
        buffaloSnfPremium.value = snfPrem
    }

    val mccCollections: StateFlow<List<MccCollection>> = repository.allMccCollections
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val boothInspections: StateFlow<List<BoothInspection>> = repository.allBoothInspections
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Pre-populated reference lists for Bihar Sudha Dairy context
    val biharMccCenters = listOf(
        "Patna Dairy MCC (Phulwarisharif)",
        "Barauni Dairy MCC (Begusarai)",
        "Muzaffarpur Dairy MCC",
        "Gaya Dairy MCC (Sherghati)",
        "Bhagalpur Dairy MCC",
        "Biharsharif Dairy MCC",
        "Samastipur MCC",
        "Darbhanga Dairy MCC",
        "Ara Dairy MCC"
    )

    val biharBoothLocations = listOf(
        "Booth #102 - Kankarbagh, Patna",
        "Booth #205 - Bailey Road, Patna",
        "Booth #311 - Mithanpura, Muzaffarpur",
        "Booth #404 - GB Road, Gaya",
        "Booth #152 - Zero Mile, Bhagalpur",
        "Booth #58 - Station Road, Barauni",
        "Booth #210 - Rajendra Nagar, Patna",
        "Booth #88 - Town Hall, Ara"
    )

    // Translation resource helper
    fun t(en: String, hi: String): String {
        return if (appLanguage.value == "hi") hi else en
    }

    // Standard formula: SNF = (CLR / 4) + (0.2 * FAT) + 0.36
    fun calculateSnf(clr: Double, fat: Double): Double {
        if (clr <= 0.0 || fat <= 0.0) return 0.0
        val snf = (clr / 4.0) + (0.2 * fat) + 0.36
        return Math.round(snf * 100.0) / 100.0
    }

    // Two-Axis Pricing formula based on customizable Rate Charts:
    fun calculateRate(milkType: String, fat: Double, snf: Double): Double {
        val isCow = milkType.lowercase() == "cow"
        val baseFat = if (isCow) cowBaseFat.value else buffaloBaseFat.value
        val baseSnf = if (isCow) cowBaseSnf.value else buffaloBaseSnf.value
        val baseRate = if (isCow) cowBaseRate.value else buffaloBaseRate.value
        val fatPrem = if (isCow) cowFatPremium.value else buffaloFatPremium.value
        val snfPrem = if (isCow) cowSnfPremium.value else buffaloSnfPremium.value

        val fatDiff = (fat - baseFat) * 10.0 // 0.1% intervals
        val snfDiff = (snf - baseSnf) * 10.0 // 0.1% intervals

        val rate = baseRate + (fatDiff * fatPrem) + (snfDiff * snfPrem)
        val minRate = if (isCow) 25.0 else 35.0
        return Math.max(minRate, Math.round(rate * 100.0) / 100.0)
    }

    fun addMccCollection(
        mccName: String,
        milkType: String,
        quantity: Double,
        fat: Double,
        clr: Double,
        temperature: Double,
        notes: String,
        producerCode: String = "",
        producerName: String = "",
        village: String = "",
        dateString: String = ""
    ) {
        viewModelScope.launch {
            val snf = calculateSnf(clr, fat)
            val rate = calculateRate(milkType, fat, snf)
            val total = quantity * rate
            val finalDateStr = dateString.ifEmpty { 
                SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(Date()) 
            }
            val collection = MccCollection(
                mccName = mccName,
                milkType = milkType,
                quantityLiters = quantity,
                fatPercentage = fat,
                snfPercentage = snf,
                clrReading = clr,
                temperature = temperature,
                ratePerLiter = rate,
                totalAmount = total,
                supervisorNotes = notes,
                producerCode = producerCode,
                producerName = producerName,
                village = village,
                dateString = finalDateStr
            )
            repository.insertMccCollection(collection)
        }
    }

    fun importPdfOrImage(base64Data: String, mimeType: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            isUploadingPdf.value = true
            uploadStatus.value = "AI is parsing document (दस्तावेज़ पढ़ रहा है)..."
            try {
                val extracted = com.example.service.GeminiService.parseMilkCollection(base64Data, mimeType)
                if (extracted.isEmpty()) {
                    throw Exception("No milk collection records found in this document.")
                }
                extracted.forEach { collection ->
                    // Recalculate rate based on supervisor's active rate chart configs to ensure correctness!
                    val realSnf = if (collection.snfPercentage > 0.0) collection.snfPercentage else calculateSnf(collection.clrReading, collection.fatPercentage)
                    val realRate = calculateRate(collection.milkType, collection.fatPercentage, realSnf)
                    val realTotal = collection.quantityLiters * realRate
                    
                    val correctedCollection = collection.copy(
                        snfPercentage = realSnf,
                        ratePerLiter = realRate,
                        totalAmount = realTotal
                    )
                    repository.insertMccCollection(correctedCollection)
                }
                uploadStatus.value = "Imported ${extracted.size} records! (आयातित रिकॉर्ड: ${extracted.size})"
                onSuccess()
            } catch (e: Exception) {
                Log.e("DairyViewModel", "PDF import failed", e)
                val errMsg = when (e.message) {
                    "API_KEY_MISSING" -> "Gemini API Key missing! Set it in the Secrets panel."
                    else -> "Failed to parse: ${e.localizedMessage ?: "Unknown Error"}"
                }
                uploadStatus.value = "Error: $errMsg"
                onError(errMsg)
            } finally {
                isUploadingPdf.value = false
            }
        }
    }

    fun backupDatabase(onSuccess: (File) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val collections = mccCollections.value
                val inspections = boothInspections.value
                
                val backupJson = JSONObject().apply {
                    put("version", 2)
                    put("mcc", JSONArray().apply {
                        collections.forEach {
                            put(JSONObject().apply {
                                put("mccName", it.mccName)
                                put("milkType", it.milkType)
                                put("quantityLiters", it.quantityLiters)
                                put("fatPercentage", it.fatPercentage)
                                put("snfPercentage", it.snfPercentage)
                                put("clrReading", it.clrReading)
                                put("temperature", it.temperature)
                                put("ratePerLiter", it.ratePerLiter)
                                put("totalAmount", it.totalAmount)
                                put("timestamp", it.timestamp)
                                put("supervisorNotes", it.supervisorNotes)
                                put("producerCode", it.producerCode)
                                put("producerName", it.producerName)
                                put("village", it.village)
                                put("dateString", it.dateString)
                            })
                        }
                    })
                    put("booth", JSONArray().apply {
                        inspections.forEach {
                            put(JSONObject().apply {
                                put("boothId", it.boothId)
                                put("location", it.location)
                                put("ownerName", it.ownerName)
                                put("shift", it.shift)
                                put("cleanlinessRating", it.cleanlinessRating)
                                put("chillerWorking", it.chillerWorking)
                                put("temperatureC", it.temperatureC)
                                put("cratesReceived", it.cratesReceived)
                                put("cratesReturned", it.cratesReturned)
                                put("cratesShortage", it.cratesShortage)
                                put("deliveryStatus", it.deliveryStatus)
                                put("timestamp", it.timestamp)
                            })
                        }
                    })
                }
                
                val file = File(context.cacheDir, "Sudha_Dairy_Backup.json")
                file.writeText(backupJson.toString(2))
                onSuccess(file)
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "Backup failed")
            }
        }
    }

    fun restoreDatabase(jsonContent: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val root = JSONObject(jsonContent)
                val mccArray = root.optJSONArray("mcc")
                if (mccArray != null) {
                    for (i in 0 until mccArray.length()) {
                        val obj = mccArray.getJSONObject(i)
                        val mccCol = MccCollection(
                            mccName = obj.optString("mccName", ""),
                            milkType = obj.optString("milkType", "Cow"),
                            quantityLiters = obj.optDouble("quantityLiters", 0.0),
                            fatPercentage = obj.optDouble("fatPercentage", 0.0),
                            snfPercentage = obj.optDouble("snfPercentage", 0.0),
                            clrReading = obj.optDouble("clrReading", 0.0),
                            temperature = obj.optDouble("temperature", 4.0),
                            ratePerLiter = obj.optDouble("ratePerLiter", 0.0),
                            totalAmount = obj.optDouble("totalAmount", 0.0),
                            timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                            supervisorNotes = obj.optString("supervisorNotes", ""),
                            producerCode = obj.optString("producerCode", ""),
                            producerName = obj.optString("producerName", ""),
                            village = obj.optString("village", ""),
                            dateString = obj.optString("dateString", "")
                        )
                        repository.insertMccCollection(mccCol)
                    }
                }
                val boothArray = root.optJSONArray("booth")
                if (boothArray != null) {
                    for (i in 0 until boothArray.length()) {
                        val obj = boothArray.getJSONObject(i)
                        val booth = BoothInspection(
                            boothId = obj.optString("boothId", ""),
                            location = obj.optString("location", ""),
                            ownerName = obj.optString("ownerName", ""),
                            shift = obj.optString("shift", ""),
                            cleanlinessRating = obj.optInt("cleanlinessRating", 5),
                            chillerWorking = obj.optBoolean("chillerWorking", true),
                            temperatureC = obj.optDouble("temperatureC", 4.0),
                            cratesReceived = obj.optInt("cratesReceived", 0),
                            cratesReturned = obj.optInt("cratesReturned", 0),
                            cratesShortage = obj.optInt("cratesShortage", 0),
                            deliveryStatus = obj.optString("deliveryStatus", ""),
                            timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                        )
                        repository.insertBoothInspection(booth)
                    }
                }
                onSuccess()
            } catch (e: Exception) {
                onError("Invalid backup file: ${e.localizedMessage}")
            }
        }
    }

    fun exportLocalBackup(ctx: Context): Boolean {
        return try {
            val collections = mccCollections.value
            val inspections = boothInspections.value
            val backupJson = JSONObject().apply {
                put("version", 2)
                put("mcc", JSONArray().apply {
                    collections.forEach {
                        put(JSONObject().apply {
                            put("mccName", it.mccName)
                            put("milkType", it.milkType)
                            put("quantityLiters", it.quantityLiters)
                            put("fatPercentage", it.fatPercentage)
                            put("snfPercentage", it.snfPercentage)
                            put("clrReading", it.clrReading)
                            put("temperature", it.temperature)
                            put("ratePerLiter", it.ratePerLiter)
                            put("totalAmount", it.totalAmount)
                            put("timestamp", it.timestamp)
                            put("supervisorNotes", it.supervisorNotes)
                            put("producerCode", it.producerCode)
                            put("producerName", it.producerName)
                            put("village", it.village)
                            put("dateString", it.dateString)
                        })
                    }
                })
                put("booth", JSONArray().apply {
                    inspections.forEach {
                        put(JSONObject().apply {
                            put("boothId", it.boothId)
                            put("location", it.location)
                            put("ownerName", it.ownerName)
                            put("shift", it.shift)
                            put("cleanlinessRating", it.cleanlinessRating)
                            put("chillerWorking", it.chillerWorking)
                            put("temperatureC", it.temperatureC)
                            put("cratesReceived", it.cratesReceived)
                            put("cratesReturned", it.cratesReturned)
                            put("cratesShortage", it.cratesShortage)
                            put("deliveryStatus", it.deliveryStatus)
                            put("timestamp", it.timestamp)
                        })
                    }
                })
            }
            val file = File(ctx.filesDir, "Sudha_Dairy_Security_Backup.json")
            file.writeText(backupJson.toString(2))
            true
        } catch (e: Exception) {
            Log.e("DairyViewModel", "exportLocalBackup failed", e)
            false
        }
    }

    fun importLocalBackup(ctx: Context): Boolean {
        return try {
            val file = File(ctx.filesDir, "Sudha_Dairy_Security_Backup.json")
            if (!file.exists()) return false
            val jsonContent = file.readText()
            val root = JSONObject(jsonContent)
            val mccArray = root.optJSONArray("mcc")
            viewModelScope.launch {
                if (mccArray != null) {
                    for (i in 0 until mccArray.length()) {
                        val obj = mccArray.getJSONObject(i)
                        val mccCol = MccCollection(
                            mccName = obj.optString("mccName", ""),
                            milkType = obj.optString("milkType", "Cow"),
                            quantityLiters = obj.optDouble("quantityLiters", 0.0),
                            fatPercentage = obj.optDouble("fatPercentage", 0.0),
                            snfPercentage = obj.optDouble("snfPercentage", 0.0),
                            clrReading = obj.optDouble("clrReading", 0.0),
                            temperature = obj.optDouble("temperature", 4.0),
                            ratePerLiter = obj.optDouble("ratePerLiter", 0.0),
                            totalAmount = obj.optDouble("totalAmount", 0.0),
                            timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                            supervisorNotes = obj.optString("supervisorNotes", ""),
                            producerCode = obj.optString("producerCode", ""),
                            producerName = obj.optString("producerName", ""),
                            village = obj.optString("village", ""),
                            dateString = obj.optString("dateString", "")
                        )
                        repository.insertMccCollection(mccCol)
                    }
                }
                val boothArray = root.optJSONArray("booth")
                if (boothArray != null) {
                    for (i in 0 until boothArray.length()) {
                        val obj = boothArray.getJSONObject(i)
                        val booth = BoothInspection(
                            boothId = obj.optString("boothId", ""),
                            location = obj.optString("location", ""),
                            ownerName = obj.optString("ownerName", ""),
                            shift = obj.optString("shift", ""),
                            cleanlinessRating = obj.optInt("cleanlinessRating", 5),
                            chillerWorking = obj.optBoolean("chillerWorking", true),
                            temperatureC = obj.optDouble("temperatureC", 4.0),
                            cratesReceived = obj.optInt("cratesReceived", 0),
                            cratesReturned = obj.optInt("cratesReturned", 0),
                            cratesShortage = obj.optInt("cratesShortage", 0),
                            deliveryStatus = obj.optString("deliveryStatus", ""),
                            timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                        )
                        repository.insertBoothInspection(booth)
                    }
                }
            }
            true
        } catch (e: Exception) {
            Log.e("DairyViewModel", "importLocalBackup failed", e)
            false
        }
    }

    fun addBoothInspection(
        boothId: String,
        location: String,
        ownerName: String,
        shift: String,
        cleanliness: Int,
        chillerWorking: Boolean,
        temperature: Double,
        cratesReceived: Int,
        cratesReturned: Int,
        deliveryStatus: String
    ) {
        viewModelScope.launch {
            val shortage = (cratesReceived - cratesReturned).coerceAtLeast(0)
            val inspection = BoothInspection(
                boothId = boothId,
                location = location,
                ownerName = ownerName,
                shift = shift,
                cleanlinessRating = cleanliness,
                chillerWorking = chillerWorking,
                temperatureC = temperature,
                cratesReceived = cratesReceived,
                cratesReturned = cratesReturned,
                cratesShortage = shortage,
                deliveryStatus = deliveryStatus
            )
            repository.insertBoothInspection(inspection)
        }
    }

    fun deleteMccCollection(id: Int) {
        viewModelScope.launch {
            repository.deleteMccCollection(id)
        }
    }

    fun deleteBoothInspection(id: Int) {
        viewModelScope.launch {
            repository.deleteBoothInspection(id)
        }
    }

    // Helper to format timestamp
    fun formatDateTime(timestamp: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    // Get Filtered Collections and Inspections
    fun getFilteredData(
        period: ReportPeriod,
        customStart: Long? = null,
        customEnd: Long? = null
    ): Pair<List<MccCollection>, List<BoothInspection>> {
        val calendar = Calendar.getInstance()
        val now = System.currentTimeMillis()
        var startTimestamp = 0L
        var endTimestamp = now

        when (period) {
            ReportPeriod.Today -> {
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                startTimestamp = calendar.timeInMillis

                calendar.set(Calendar.HOUR_OF_DAY, 23)
                calendar.set(Calendar.MINUTE, 59)
                calendar.set(Calendar.SECOND, 59)
                calendar.set(Calendar.MILLISECOND, 999)
                endTimestamp = calendar.timeInMillis
            }
            ReportPeriod.Yesterday -> {
                calendar.add(Calendar.DAY_OF_YEAR, -1)
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                startTimestamp = calendar.timeInMillis

                calendar.set(Calendar.HOUR_OF_DAY, 23)
                calendar.set(Calendar.MINUTE, 59)
                calendar.set(Calendar.SECOND, 59)
                calendar.set(Calendar.MILLISECOND, 999)
                endTimestamp = calendar.timeInMillis
            }
            ReportPeriod.Last7Days -> {
                calendar.add(Calendar.DAY_OF_YEAR, -6)
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                startTimestamp = calendar.timeInMillis
                endTimestamp = now
            }
            ReportPeriod.ThisMonth -> {
                calendar.set(Calendar.DAY_OF_MONTH, 1)
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                startTimestamp = calendar.timeInMillis
                endTimestamp = now
            }
            ReportPeriod.LastMonth -> {
                calendar.add(Calendar.MONTH, -1)
                calendar.set(Calendar.DAY_OF_MONTH, 1)
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                startTimestamp = calendar.timeInMillis

                calendar.set(Calendar.DAY_OF_MONTH, calendar.getActualMaximum(Calendar.DAY_OF_MONTH))
                calendar.set(Calendar.HOUR_OF_DAY, 23)
                calendar.set(Calendar.MINUTE, 59)
                calendar.set(Calendar.SECOND, 59)
                calendar.set(Calendar.MILLISECOND, 999)
                endTimestamp = calendar.timeInMillis
            }
            ReportPeriod.WholeYear -> {
                calendar.set(Calendar.DAY_OF_YEAR, 1)
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                startTimestamp = calendar.timeInMillis

                calendar.set(Calendar.MONTH, Calendar.DECEMBER)
                calendar.set(Calendar.DAY_OF_MONTH, 31)
                calendar.set(Calendar.HOUR_OF_DAY, 23)
                calendar.set(Calendar.MINUTE, 59)
                calendar.set(Calendar.SECOND, 59)
                calendar.set(Calendar.MILLISECOND, 999)
                endTimestamp = calendar.timeInMillis
            }
            ReportPeriod.Custom -> {
                startTimestamp = customStart ?: 0L
                endTimestamp = customEnd ?: now
            }
        }

        val filteredMcc = mccCollections.value.filter { it.timestamp in startTimestamp..endTimestamp }
        val filteredBooth = boothInspections.value.filter { it.timestamp in startTimestamp..endTimestamp }
        return Pair(filteredMcc, filteredBooth)
    }

    // Generate Beautiful Summary Text for WhatsApp / Social
    fun generateSummaryText(
        period: ReportPeriod,
        customStart: Long? = null,
        customEnd: Long? = null,
        mccList: List<MccCollection>,
        boothList: List<BoothInspection>
    ): String {
        val totalMilk = mccList.sumOf { it.quantityLiters }
        val avgFat = if (mccList.isNotEmpty()) mccList.map { it.fatPercentage }.average() else 0.0
        val avgSnf = if (mccList.isNotEmpty()) mccList.map { it.snfPercentage }.average() else 0.0
        val totalAmount = mccList.sumOf { it.totalAmount }
        val totalBoothAudits = boothList.size

        val dateStr = when (period) {
            ReportPeriod.Today -> SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(Date())
            ReportPeriod.Yesterday -> {
                val cal = Calendar.getInstance()
                cal.add(Calendar.DAY_OF_YEAR, -1)
                SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(cal.time)
            }
            ReportPeriod.Last7Days -> "Last 7 Days (पिछले 7 दिन)"
            ReportPeriod.ThisMonth -> "This Month (इस महीने)"
            ReportPeriod.LastMonth -> "Last Month (पिछले महीने)"
            ReportPeriod.WholeYear -> "Whole Year (पूरे वर्ष)"
            ReportPeriod.Custom -> {
                val start = customStart?.let { SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(Date(it)) } ?: "Start"
                val end = customEnd?.let { SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(Date(it)) } ?: "End"
                "$start to $end"
            }
        }

        return """
            *Sudha Dairy Collection Report*
            Date/Period: $dateStr
            Total Records: ${mccList.size} MCC, $totalBoothAudits Booths
            Total Milk: ${String.format(Locale.getDefault(), "%,.1f", totalMilk)} Ltr
            Average FAT: ${String.format(Locale.getDefault(), "%.2f", avgFat)}
            Average SNF: ${String.format(Locale.getDefault(), "%.2f", avgSnf)}
            Total Amount: ₹${String.format(Locale.getDefault(), "%,.1f", totalAmount)}
            
            कृपया संलग्न PDF/Excel रिपोर्ट देखें।
        """.trimIndent()
    }

    // Generate a beautiful, standard PDF
    fun generatePdfReport(
        period: ReportPeriod,
        customStart: Long? = null,
        customEnd: Long? = null,
        mccList: List<MccCollection>,
        boothList: List<BoothInspection>
    ): File {
        val file = File(context.cacheDir, "Sudha_Dairy_Report_${System.currentTimeMillis()}.pdf")
        val pdfDocument = PdfDocument()

        // Page info: A4 is 595 x 842
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas
        val paint = Paint()

        // Document Title
        paint.textSize = 18f
        paint.isFakeBoldText = true
        paint.color = 0xFF0F172A.toInt() // slate 900
        canvas.drawText("SUDHA COOPERATIVE DAIRY LEDGER", 40f, 50f, paint)

        // Metadata Subtitles
        paint.textSize = 10f
        paint.isFakeBoldText = false
        paint.color = 0xFF64748B.toInt() // slate 500
        val periodStr = when (period) {
            ReportPeriod.Today -> "Today's Logs"
            ReportPeriod.Yesterday -> "Yesterday's Logs"
            ReportPeriod.Last7Days -> "Last 7 Days Logs"
            ReportPeriod.ThisMonth -> "This Month's Logs"
            ReportPeriod.LastMonth -> "Last Month's Logs"
            ReportPeriod.WholeYear -> "Whole Year Logs"
            ReportPeriod.Custom -> "Custom Date Range Logs"
        }
        canvas.drawText("Report Range: $periodStr", 40f, 75f, paint)
        canvas.drawText("Generated on: ${SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())}", 40f, 92f, paint)

        // Divider
        canvas.drawLine(40f, 110f, 555f, 110f, paint)

        // Summary Stats section
        paint.textSize = 12f
        paint.isFakeBoldText = true
        paint.color = 0xFF1E3A8A.toInt() // deep blue
        canvas.drawText("LEDGER SUMMARY", 40f, 130f, paint)

        paint.textSize = 10f
        paint.isFakeBoldText = false
        paint.color = 0xFF0F172A.toInt()
        val totalMilk = mccList.sumOf { it.quantityLiters }
        val totalValue = mccList.sumOf { it.totalAmount }
        val avgFat = if (mccList.isNotEmpty()) mccList.map { it.fatPercentage }.average() else 0.0
        val avgSnf = if (mccList.isNotEmpty()) mccList.map { it.snfPercentage }.average() else 0.0

        canvas.drawText("Total Milk Quantity: ${String.format(Locale.getDefault(), "%,.1f", totalMilk)} Ltrs", 40f, 150f, paint)
        canvas.drawText("Total Billing Amount: Rs ${String.format(Locale.getDefault(), "%,.1f", totalValue)}", 40f, 168f, paint)
        canvas.drawText("Composite FAT / SNF: ${String.format(Locale.getDefault(), "%.2f%%", avgFat)} / ${String.format(Locale.getDefault(), "%.2f%%", avgSnf)}", 40f, 186f, paint)
        canvas.drawText("Audited Booth Outlets: ${boothList.size}", 40f, 204f, paint)

        canvas.drawLine(40f, 220f, 555f, 220f, paint)

        // MCC Entries Table
        paint.textSize = 12f
        paint.isFakeBoldText = true
        paint.color = 0xFF1E3A8A.toInt()
        canvas.drawText("MCC MILK QUALITY COLLECTIONS", 40f, 240f, paint)

        paint.textSize = 9f
        paint.color = 0xFF0F172A.toInt()
        var yPos = 265f

        // Draw headers
        canvas.drawText("MCC Center Location", 40f, yPos, paint)
        canvas.drawText("Type", 220f, yPos, paint)
        canvas.drawText("Qty (L)", 270f, yPos, paint)
        canvas.drawText("FAT%", 320f, yPos, paint)
        canvas.drawText("SNF%", 370f, yPos, paint)
        canvas.drawText("Rate/L", 420f, yPos, paint)
        canvas.drawText("Total (Rs)", 480f, yPos, paint)

        canvas.drawLine(40f, yPos + 5, 555f, yPos + 5, paint)
        yPos += 20f

        paint.isFakeBoldText = false
        for (mcc in mccList.take(20)) {
            val name = if (mcc.mccName.length > 24) mcc.mccName.take(22) + ".." else mcc.mccName
            canvas.drawText(name, 40f, yPos, paint)
            canvas.drawText(mcc.milkType, 220f, yPos, paint)
            canvas.drawText(mcc.quantityLiters.toString(), 270f, yPos, paint)
            canvas.drawText(mcc.fatPercentage.toString(), 320f, yPos, paint)
            canvas.drawText(mcc.snfPercentage.toString(), 370f, yPos, paint)
            canvas.drawText(mcc.ratePerLiter.toString(), 420f, yPos, paint)
            canvas.drawText(String.format(Locale.getDefault(), "%,.0f", mcc.totalAmount), 480f, yPos, paint)
            yPos += 18f
            if (yPos > 810) break
        }

        pdfDocument.finishPage(page)

        // If booths exist, draw them on second page
        if (boothList.isNotEmpty()) {
            val pageInfo2 = PdfDocument.PageInfo.Builder(595, 842, 2).create()
            val page2 = pdfDocument.startPage(pageInfo2)
            val canvas2 = page2.canvas

            paint.textSize = 12f
            paint.isFakeBoldText = true
            paint.color = 0xFF1E3A8A.toInt()
            canvas2.drawText("BOOTH INSPECTIONS & LOGISTICS STATUS", 40f, 50f, paint)

            paint.textSize = 9f
            paint.color = 0xFF0F172A.toInt()
            var yPos2 = 75f

            // Headers
            canvas2.drawText("Booth ID & Route", 40f, yPos2, paint)
            canvas2.drawText("Rating", 220f, yPos2, paint)
            canvas2.drawText("Temp", 270f, yPos2, paint)
            canvas2.drawText("Chiller", 320f, yPos2, paint)
            canvas2.drawText("Crates In/Out", 380f, yPos2, paint)
            canvas2.drawText("Shortage", 480f, yPos2, paint)

            canvas2.drawLine(40f, yPos2 + 5, 555f, yPos2 + 5, paint)
            yPos2 += 20f

            paint.isFakeBoldText = false
            for (b in boothList.take(35)) {
                val loc = if (b.location.length > 20) b.location.take(18) + ".." else b.location
                canvas2.drawText("${b.boothId} ($loc)", 40f, yPos2, paint)
                canvas2.drawText("${b.cleanlinessRating}★", 220f, yPos2, paint)
                canvas2.drawText("${b.temperatureC}C", 270f, yPos2, paint)
                canvas2.drawText(if (b.chillerWorking) "OK" else "FAULT", 320f, yPos2, paint)
                canvas2.drawText("${b.cratesReceived} / ${b.cratesReturned}", 380f, yPos2, paint)
                canvas2.drawText("${b.cratesShortage}", 480f, yPos2, paint)
                yPos2 += 18f
                if (yPos2 > 810) break
            }
            pdfDocument.finishPage(page2)
        }

        FileOutputStream(file).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()
        return file
    }

    // Generate standard Excel CSV
    fun generateExcelReport(
        period: ReportPeriod,
        customStart: Long? = null,
        customEnd: Long? = null,
        mccList: List<MccCollection>,
        boothList: List<BoothInspection>
    ): File {
        val file = File(context.cacheDir, "Sudha_Dairy_Report_${System.currentTimeMillis()}.csv")
        file.printWriter().use { out ->
            out.println("SUDHA COOPERATIVE DAIRY LEDGER REPORT")
            val periodStr = when (period) {
                ReportPeriod.Today -> "Today"
                ReportPeriod.Yesterday -> "Yesterday"
                ReportPeriod.Last7Days -> "Last 7 Days"
                ReportPeriod.ThisMonth -> "This Month"
                ReportPeriod.LastMonth -> "Last Month"
                ReportPeriod.WholeYear -> "Whole Year"
                ReportPeriod.Custom -> "Custom Date Range"
            }
            out.println("Report Range,$periodStr")
            out.println("Exported on,${SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.getDefault()).format(Date())}")
            out.println()

            out.println("AGGREGATED PERFORMANCE STATS")
            val totalMilk = mccList.sumOf { it.quantityLiters }
            val totalValue = mccList.sumOf { it.totalAmount }
            val avgFat = if (mccList.isNotEmpty()) mccList.map { it.fatPercentage }.average() else 0.0
            val avgSnf = if (mccList.isNotEmpty()) mccList.map { it.snfPercentage }.average() else 0.0
            out.println("Total Milk Collection (Ltrs),$totalMilk")
            out.println("Total Valuation Amount (INR),$totalValue")
            out.println("Mean FAT % (Weighted),${String.format(Locale.getDefault(), "%.2f", avgFat)}")
            out.println("Mean SNF % (Weighted),${String.format(Locale.getDefault(), "%.2f", avgSnf)}")
            out.println("Audited Booth Outlets Count,${boothList.size}")
            out.println()

            out.println("SECTION 1: MCC TRUCK MILK DEPOSITS LOGS")
            out.println("ID,MCC Name,Timestamp,Milk Type,Quantity (L),FAT %,SNF %,CLR Reading,Temperature (C),Price Rate/L (Rs),Total Billing Amount (Rs),Supervisor Notes")
            for (mcc in mccList) {
                val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(mcc.timestamp))
                out.println("${mcc.id},\"${mcc.mccName}\",$dateStr,${mcc.milkType},${mcc.quantityLiters},${mcc.fatPercentage},${mcc.snfPercentage},${mcc.clrReading},${mcc.temperature},${mcc.ratePerLiter},${mcc.totalAmount},\"${mcc.supervisorNotes.replace("\"", "\"\"")}\"")
            }
            out.println()

            out.println("SECTION 2: BOOTH ROUTE AUDITS & LOGISTICS LOGS")
            out.println("ID,Booth ID,Location,Timestamp,Shift,Owner Name,Delivery Status,Cleanliness Rating,Temperature (C),Chiller Status,Crates Received,Crates Returned,Crates Shortage")
            for (b in boothList) {
                val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(b.timestamp))
                out.println("${b.id},${b.boothId},\"${b.location}\",$dateStr,${b.shift},\"${b.ownerName}\",${b.deliveryStatus},${b.cleanlinessRating},${b.temperatureC},${if (b.chillerWorking) "WORKING" else "FAULT"},${b.cratesReceived},${b.cratesReturned},${b.cratesShortage}")
            }
        }
        return file
    }
}

class DairyViewModelFactory(
    private val repository: DairyRepository,
    private val context: Context
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DairyViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return DairyViewModel(repository, context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
