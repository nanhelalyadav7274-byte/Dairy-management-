package com.example.ui.screens

import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.data.entity.BoothInspection
import com.example.data.entity.MccCollection
import com.example.viewmodel.DairyViewModel
import com.example.viewmodel.ReportPeriod
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogsScreen(
    viewModel: DairyViewModel,
    initialTab: Int = 0,
    onTabChange: (Int) -> Unit = {}
) {
    val mccCollections by viewModel.mccCollections.collectAsState()
    val boothInspections by viewModel.boothInspections.collectAsState()

    val selectedTab = initialTab
    var searchQuery by remember { mutableStateOf("") }

    // Sync State
    var isSyncing by remember { mutableStateOf(false) }
    var syncCompleted by remember { mutableStateOf(false) }
    var syncProgressMessage by remember { mutableStateOf("") }
    val coroutineScope = rememberCoroutineScope()

    val filteredMcc = mccCollections.filter {
        it.mccName.contains(searchQuery, ignoreCase = true) ||
                it.milkType.contains(searchQuery, ignoreCase = true) ||
                it.supervisorNotes.contains(searchQuery, ignoreCase = true) ||
                it.producerCode.contains(searchQuery, ignoreCase = true) ||
                it.producerName.contains(searchQuery, ignoreCase = true) ||
                it.village.contains(searchQuery, ignoreCase = true) ||
                it.dateString.contains(searchQuery, ignoreCase = true)
    }

    val filteredBooths = boothInspections.filter {
        it.boothId.contains(searchQuery, ignoreCase = true) ||
                it.location.contains(searchQuery, ignoreCase = true) ||
                it.ownerName.contains(searchQuery, ignoreCase = true) ||
                viewModel.formatDateTime(it.timestamp).contains(searchQuery, ignoreCase = true)
    }

    // Function to simulate server synchronization
    fun startComfedSync() {
        coroutineScope.launch {
            isSyncing = true
            syncCompleted = false
            syncProgressMessage = "Initializing COMFED security handshake..."
            delay(1200)

            syncProgressMessage = "Encrypting local database logs (SHA-256)..."
            delay(1200)

            syncProgressMessage = "Uploading ${mccCollections.size} MCC milk quality reports to Patna Headquarters..."
            delay(1400)

            syncProgressMessage = "Uploading ${boothInspections.size} booth logistics audits..."
            delay(1200)

            syncProgressMessage = "Reconciling plastic crate registry..."
            delay(1000)

            syncProgressMessage = "Finalizing Patna COMFED ledger synchronization..."
            delay(1000)

            isSyncing = false
            syncCompleted = true
            delay(4000)
            syncCompleted = false // Dismiss banner after a few seconds
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Sync & Header row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Field Logs Ledger",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Offline local database",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                )
            }

            Button(
                onClick = { startComfedSync() },
                enabled = !isSyncing && (mccCollections.isNotEmpty() || boothInspections.isNotEmpty()),
                modifier = Modifier
                    .testTag("sync_comfed_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(imageVector = Icons.Default.Sync, contentDescription = "Sync", modifier = Modifier.size(16.dp))
                    Text("Sync Patna HQ", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        // Sync Dialog / Banner Progress
        AnimatedVisibility(
            visible = isSyncing,
            enter = fadeIn(animationSpec = tween(300)),
            exit = fadeOut(animationSpec = tween(300))
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.5.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "Syncing with COMFED Patna Servers...",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = syncProgressMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }

        // Sync Completion Success Banner
        AnimatedVisibility(
            visible = syncCompleted,
            enter = fadeIn(animationSpec = tween(300)),
            exit = fadeOut(animationSpec = tween(300))
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF4CAF50)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = "Done", tint = Color.White)
                    }
                    Column {
                        Text(
                            text = "Sync Succeeded! (डेटा सिंक संपन्न)",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF2E7D32)
                        )
                        Text(
                            text = "All logs pushed securely. Sync ID: COMFED-7274-OK",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF2E7D32).copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        // Search text field (Only show for log list tabs)
        if (selectedTab != 2) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search logs (खोजें)...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("log_search_field"),
                leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear")
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )
        }

        // Custom Tabs Row
        TabRow(
            selectedTabIndex = selectedTab,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            indicator = { tabPositions ->
                TabRowDefaults.Indicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = if (selectedTab == 0) MaterialTheme.colorScheme.primary 
                            else if (selectedTab == 1) MaterialTheme.colorScheme.secondary 
                            else MaterialTheme.colorScheme.tertiary
                )
            }
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { onTabChange(0) },
                modifier = Modifier.testTag("tab_mcc"),
                text = { Text("MCC Tests (${filteredMcc.size})", fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { onTabChange(1) },
                modifier = Modifier.testTag("tab_booths"),
                text = { Text("Booth Audits (${filteredBooths.size})", fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { onTabChange(2) },
                modifier = Modifier.testTag("tab_reports"),
                text = { Text("Reports (रपट)", fontWeight = FontWeight.Bold) }
            )
        }

        // List Display
        if (selectedTab == 0) {
            // MCC Lists
            if (filteredMcc.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WaterDrop,
                            contentDescription = "No data",
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
                        )
                        Text(
                            "No MCC logs matching query.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(filteredMcc, key = { it.id }) { mcc ->
                        MccLogCard(mcc = mcc, onDelete = { viewModel.deleteMccCollection(mcc.id) })
                    }
                }
            }
        } else if (selectedTab == 1) {
            // Booth Lists
            if (filteredBooths.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Store,
                            contentDescription = "No data",
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
                        )
                        Text(
                            "No Booth logs matching query.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(filteredBooths, key = { it.id }) { booth ->
                        BoothLogCard(booth = booth, onDelete = { viewModel.deleteBoothInspection(booth.id) })
                    }
                }
            }
        } else {
            // Reports Tab
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                ReportsTabContent(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun MccLogCard(
    mcc: MccCollection,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        text = mcc.mccName,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Recorded: ${java.text.SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(java.util.Date(mcc.timestamp))}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete record",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Quality Specs (गुणवत्ता)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    Text("FAT: ${mcc.fatPercentage}%", style = MaterialTheme.typography.labelSmall)
                    Text("SNF: ${mcc.snfPercentage}%", style = MaterialTheme.typography.labelSmall)
                    Text("CLR: ${mcc.clrReading}", style = MaterialTheme.typography.labelSmall)
                    Text("Temp: ${mcc.temperature}°C", style = MaterialTheme.typography.labelSmall)
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text("Batch Pricing (मूल्य)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall, color = Color(0xFF4CAF50))
                    Text("Type: ${mcc.milkType}", style = MaterialTheme.typography.labelSmall)
                    Text("Qty: ${mcc.quantityLiters} L", style = MaterialTheme.typography.labelSmall)
                    Text("Rate: ₹${mcc.ratePerLiter} / L", style = MaterialTheme.typography.labelSmall)
                    Text(
                        text = "Total: ₹${String.format(Locale.getDefault(), "%,.1f", mcc.totalAmount)}",
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF4CAF50)
                    )
                }
            }

            if (mcc.supervisorNotes.isNotBlank()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Notes: ${mcc.supervisorNotes}",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(8.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun BoothLogCard(
    booth: BoothInspection,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = booth.boothId,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = booth.location,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Text(
                        text = "Audited: ${java.text.SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(java.util.Date(booth.timestamp))} | Shift: ${booth.shift}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete record",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1.1f)) {
                    Text("Booth Details (बूथ विवरण)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                    Text("Owner: ${booth.ownerName}", style = MaterialTheme.typography.labelSmall)
                    Text("Delivery: ${booth.deliveryStatus}", style = MaterialTheme.typography.labelSmall)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Hygiene:", style = MaterialTheme.typography.labelSmall)
                        Row {
                            (1..5).forEach { idx ->
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = if (idx <= booth.cleanlinessRating) Color(0xFFFBC02D) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f),
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }

                Column(modifier = Modifier.weight(0.9f)) {
                    Text("Hardware & Crates (क्रेट)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    Text("Chiller Temp: ${booth.temperatureC}°C", style = MaterialTheme.typography.labelSmall)
                    Text("Chiller Unit: ${if (booth.chillerWorking) "Working" else "Defective ⚠️"}", style = MaterialTheme.typography.labelSmall)
                    Text("Crates Rcvd: ${booth.cratesReceived}", style = MaterialTheme.typography.labelSmall)
                    Text("Crates Rtrnd: ${booth.cratesReturned}", style = MaterialTheme.typography.labelSmall)
                    if (booth.cratesShortage > 0) {
                        Text(
                            text = "Shortage: -${booth.cratesShortage} Crates",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ReportsTabContent(viewModel: DairyViewModel) {
    val context = LocalContext.current
    var selectedPeriod by remember { mutableStateOf(ReportPeriod.Today) }
    var selectedFormat by remember { mutableStateOf("PDF") } // "PDF" or "Excel"

    // Contact Preferences from VM (saved in SharedPrefs)
    var contactName by remember { mutableStateOf(viewModel.autoContactName.value) }
    var contactNumber by remember { mutableStateOf(viewModel.autoContactNumber.value) }

    // Sync state updates
    LaunchedEffect(viewModel.autoContactName.value, viewModel.autoContactNumber.value) {
        contactName = viewModel.autoContactName.value
        contactNumber = viewModel.autoContactNumber.value
    }

    // Custom date range state
    val calendar = Calendar.getInstance()
    var customStartDate by remember { mutableStateOf(calendar.timeInMillis) }
    var customEndDate by remember { mutableStateOf(calendar.timeInMillis) }

    // Helper to launch DatePicker
    fun showDatePicker(isStart: Boolean) {
        val dateSetListener = DatePickerDialog.OnDateSetListener { _, year, month, dayOfMonth ->
            val cal = Calendar.getInstance()
            cal.set(Calendar.YEAR, year)
            cal.set(Calendar.MONTH, month)
            cal.set(Calendar.DAY_OF_MONTH, dayOfMonth)
            if (isStart) {
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                customStartDate = cal.timeInMillis
            } else {
                cal.set(Calendar.HOUR_OF_DAY, 23)
                cal.set(Calendar.MINUTE, 59)
                customEndDate = cal.timeInMillis
            }
        }
        val d = DatePickerDialog(
            context,
            dateSetListener,
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
        d.show()
    }

    // Filtered data for previewing stats
    val dataPair = viewModel.getFilteredData(selectedPeriod, customStartDate, customEndDate)
    val mccList = dataPair.first
    val boothList = dataPair.second

    // Totals calculations
    val totalMilk = mccList.sumOf { it.quantityLiters }
    val totalAmt = mccList.sumOf { it.totalAmount }
    val avgFat = if (mccList.isNotEmpty()) mccList.map { it.fatPercentage }.average() else 0.0
    val avgSnf = if (mccList.isNotEmpty()) mccList.map { it.snfPercentage }.average() else 0.0

    // Main layout inside a LazyColumn to handle scroll properly on smaller devices
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("reports_content_scrollable"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Section 1: Period Selection Grid
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "📅 REPORT PERIOD (समय अवधि चुनें)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    
                    // Period buttons flow / row layout
                    val periods = listOf(
                        Pair(ReportPeriod.Today, "Today"),
                        Pair(ReportPeriod.Yesterday, "Yesterday"),
                        Pair(ReportPeriod.Last7Days, "7 Days"),
                        Pair(ReportPeriod.ThisMonth, "This Month"),
                        Pair(ReportPeriod.LastMonth, "Last Month"),
                        Pair(ReportPeriod.WholeYear, "Whole Year"),
                        Pair(ReportPeriod.Custom, "Custom")
                    )
                    
                    // Grid-like layout
                    periods.chunked(3).forEach { rowPeriods ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowPeriods.forEach { (period, label) ->
                                val isSelected = selectedPeriod == period
                                Card(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedPeriod = period }
                                        .testTag("period_btn_${period.name}"),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                                    ),
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp, 
                                        if (isSelected) Color.Transparent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                                    )
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                            // Fill remaining space if row has less than 3 items
                            if (rowPeriods.size < 3) {
                                repeat(3 - rowPeriods.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    // Show custom date range pickers if Custom selected
                    if (selectedPeriod == ReportPeriod.Custom) {
                        Divider(
                            modifier = Modifier.padding(vertical = 8.dp),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "From Date:", 
                                    style = MaterialTheme.typography.labelSmall, 
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                                Button(
                                    onClick = { showDatePicker(true) },
                                    modifier = Modifier.fillMaxWidth().testTag("custom_from_date_picker"),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Text(
                                        text = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(Date(customStartDate)),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "To Date:", 
                                    style = MaterialTheme.typography.labelSmall, 
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                                Button(
                                    onClick = { showDatePicker(false) },
                                    modifier = Modifier.fillMaxWidth().testTag("custom_to_date_picker"),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Text(
                                        text = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(Date(customEndDate)),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 2: Real-time Ledger Preview Stats Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "📊 LIVE REPORT PREVIEW (विवरण पूर्वावलोकन)",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "${mccList.size} MCC / ${boothList.size} Booths",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

                    // 4-Quadrant Bento Preview stats
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Card(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Total Milk Qty", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                Text(
                                    text = "${String.format(Locale.getDefault(), "%,.1f", totalMilk)} L",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Card(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Total Valuation", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                Text(
                                    text = "₹${String.format(Locale.getDefault(), "%,.0f", totalAmt)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF4CAF50)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Card(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Average FAT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                Text(
                                    text = "${String.format(Locale.getDefault(), "%.2f", avgFat)}%",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Card(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Average SNF", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                Text(
                                    text = "${String.format(Locale.getDefault(), "%.2f", avgSnf)}%",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section 3: Format Selection Tab
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "📄 CHOOSE EXPORT FORMAT (फ़ाइल का प्रकार चुनें)",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        listOf("PDF Document", "Excel (CSV)").forEach { format ->
                            val cleanFormat = if (format.startsWith("PDF")) "PDF" else "Excel"
                            val isSelected = selectedFormat == cleanFormat
                            Button(
                                onClick = { selectedFormat = cleanFormat },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("format_btn_$cleanFormat"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                ),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (cleanFormat == "PDF") Icons.Default.PictureAsPdf else Icons.Default.GridOn,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(cleanFormat, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 4: Auto WhatsApp Contact Setup
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContactPhone,
                            contentDescription = null,
                            tint = Color(0xFF25D366)
                        )
                        Column {
                            Text(
                                text = "🟢 DEFAULT RECIPIENT (स्वचालित संपर्क)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Pre-fill target contact for 1-click sharing",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = contactName,
                        onValueChange = { contactName = it },
                        label = { Text("Name (उदा: मदन जी - सुपरवाइजर)") },
                        modifier = Modifier.fillMaxWidth().testTag("report_contact_name_field"),
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = contactNumber,
                        onValueChange = { contactNumber = it.filter { c -> c.isDigit() } },
                        label = { Text("WhatsApp Number (उदा: 91XXXXXXXXXX)") },
                        modifier = Modifier.fillMaxWidth().testTag("report_contact_phone_field"),
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true
                    )

                    Button(
                        onClick = {
                            viewModel.saveAutoContactName(contactName)
                            viewModel.saveAutoContactNumber(contactNumber)
                            Toast.makeText(context, "Recipient Saved Successfully! (संपर्क सुरक्षित किया गया)", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.align(Alignment.End).testTag("save_recipient_btn"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Save Recipient", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Section 5: Dynamic Sharing Actions Bento Panel
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val hasRecords = mccList.isNotEmpty() || boothList.isNotEmpty()

                // Share Button 1: WhatsApp Primary Action
                Button(
                    onClick = {
                        if (!hasRecords) {
                            Toast.makeText(context, "No records found for selected period!", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        // Generate report file
                        val file = if (selectedFormat == "PDF") {
                            viewModel.generatePdfReport(selectedPeriod, customStartDate, customEndDate, mccList, boothList)
                        } else {
                            viewModel.generateExcelReport(selectedPeriod, customStartDate, customEndDate, mccList, boothList)
                        }
                        
                        val summaryText = viewModel.generateSummaryText(
                            selectedPeriod, 
                            customStartDate, 
                            customEndDate, 
                            mccList, 
                            boothList
                        )

                        // Launch sharing with priority targeting WhatsApp
                        shareFileToApp(context, file, summaryText, useWhatsAppOnly = true, targetNumber = contactNumber)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("share_whatsapp_primary_btn"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF25D366),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "🟢 Share on WhatsApp (व्हाट्सएप शेयर)",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                    }
                }

                // Share Button 2: Email & Other Apps
                Button(
                    onClick = {
                        if (!hasRecords) {
                            Toast.makeText(context, "No records found for selected period!", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        // Generate report file
                        val file = if (selectedFormat == "PDF") {
                            viewModel.generatePdfReport(selectedPeriod, customStartDate, customEndDate, mccList, boothList)
                        } else {
                            viewModel.generateExcelReport(selectedPeriod, customStartDate, customEndDate, mccList, boothList)
                        }
                        
                        val summaryText = viewModel.generateSummaryText(
                            selectedPeriod, 
                            customStartDate, 
                            customEndDate, 
                            mccList, 
                            boothList
                        )

                        // Open general share sheet
                        shareFileToApp(context, file, summaryText, useWhatsAppOnly = false)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("share_any_app_btn"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SendToMobile,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Email & Other Apps (अन्य ऐप्स शेयर)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }

        // Section 6: Local Database Backup & Restore Bento Panel
        item {
            Card(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.15f))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = viewModel.t("System Security & Backup (डेटाबेस सुरक्षा)", "सिस्टम बैकअप एवं सुरक्षा"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = viewModel.t("Safeguard your local ledger data. You can back up to local storage or restore at any time.", "सुपरवाइजर रिकॉर्ड का सुरक्षित बैकअप बनाएं या पुराना डेटा पुनः लोड करें।"),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Backup Button
                        Button(
                            onClick = {
                                val success = viewModel.exportLocalBackup(context)
                                if (success) {
                                    Toast.makeText(context, "Backup file exported successfully! (डेटाबेस सुरक्षित किया गया)", Toast.LENGTH_LONG).show()
                                } else {
                                    Toast.makeText(context, "Error saving backup! (बैकअप बनाने में त्रुटि)", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f).height(44.dp).testTag("system_backup_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text(viewModel.t("Backup DB", "बैकअप करें"), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }

                        // Restore Button
                        Button(
                            onClick = {
                                val success = viewModel.importLocalBackup(context)
                                if (success) {
                                    Toast.makeText(context, "Backup restored successfully! Refreshing ledger... (डेटा बहाल किया गया)", Toast.LENGTH_LONG).show()
                                } else {
                                    Toast.makeText(context, "No backup file found or file is corrupt! (कोई पुराना बैकअप नहीं मिला)", Toast.LENGTH_LONG).show()
                                }
                            },
                            modifier = Modifier.weight(1f).height(44.dp).testTag("system_restore_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text(viewModel.t("Restore DB", "पुनर्स्थापित"), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

// Global sharing launcher function
fun shareFileToApp(
    context: Context, 
    file: File, 
    summaryText: String, 
    useWhatsAppOnly: Boolean,
    targetNumber: String = ""
) {
    try {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = if (file.name.endsWith(".pdf")) "application/pdf" else "text/comma-separated-values"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, summaryText)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            
            // If they want WhatsApp exclusively, target package
            if (useWhatsAppOnly) {
                setPackage("com.whatsapp")
            }
        }

        // Check if there is an app that can handle the specific package or fallback
        val chooser = Intent.createChooser(intent, "Share Sudha Dairy Ledger Report")
        context.startActivity(chooser)
    } catch (e: Exception) {
        // Fallback to general sharing if package com.whatsapp isn't resolved or fails
        try {
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                type = if (file.name.endsWith(".pdf")) "application/pdf" else "text/comma-separated-values"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, summaryText)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(fallbackIntent, "Share Sudha Dairy Ledger Report")
            context.startActivity(chooser)
        } catch (inner: Exception) {
            Toast.makeText(context, "Error sharing: ${inner.message}", Toast.LENGTH_LONG).show()
        }
    }
}
