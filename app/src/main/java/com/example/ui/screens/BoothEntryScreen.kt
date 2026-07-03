package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.viewmodel.DairyViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoothEntryScreen(
    viewModel: DairyViewModel,
    onNavigateBack: () -> Unit
) {
    // Dropdown / Spot Picker
    val predefinedBoothSelections = viewModel.biharBoothLocations
    var selectedBoothLocation by rememberSaveable { mutableStateOf(predefinedBoothSelections[0]) }
    var dropdownExpanded by remember { mutableStateOf(false) }

    // Owner Name
    var ownerNameInput by rememberSaveable { mutableStateOf("Manoj Kumar") }

    // Shift
    var selectedShift by rememberSaveable { mutableStateOf("Morning") } // Morning / Evening

    // Star Cleanliness rating (1 to 5)
    var cleanlinessStars by rememberSaveable { mutableStateOf(4) }

    // Chiller Status
    var isChillerWorking by rememberSaveable { mutableStateOf(true) }
    var chillerTemperatureInput by rememberSaveable { mutableStateOf("3.5") }

    // Crates logistics
    var cratesReceivedInput by rememberSaveable { mutableStateOf("15") }
    var cratesReturnedInput by rememberSaveable { mutableStateOf("14") }

    // Delivery Status schedule
    var deliveryStatusSelection by rememberSaveable { mutableStateOf("On-Time") } // On-Time, Delayed, Severely Delayed

    // Calculations
    val cratesReceived = cratesReceivedInput.toIntOrNull() ?: 0
    val cratesReturned = cratesReturnedInput.toIntOrNull() ?: 0
    val crateShortage = (cratesReceived - cratesReturned).coerceAtLeast(0)
    val chillerTemp = chillerTemperatureInput.toDoubleOrNull() ?: 0.0

    // Parse out Booth ID (e.g. "Booth #102") from the location text
    val boothIdParsed = selectedBoothLocation.substringBefore(" -")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Audit Sudha Booth", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("booth_back_button")
                    ) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hindi / English Title
            item {
                Text(
                    text = "Sudha Milk Booth Quality Audit (बूथ निरिक्षण फॉर्म)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            // Booth picker dropdown
            item {
                Column {
                    Text(
                        text = "Select Sudha Booth (बूथ का चयन करें)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    Box {
                        OutlinedTextField(
                            value = selectedBoothLocation,
                            onValueChange = {},
                            readOnly = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { dropdownExpanded = true }
                                .testTag("booth_dropdown_field"),
                            trailingIcon = {
                                IconButton(onClick = { dropdownExpanded = true }) {
                                    Icon(imageVector = Icons.Default.KeyboardArrowDown, contentDescription = "Dropdown")
                                }
                            },
                            shape = RoundedCornerShape(12.dp)
                        )
                        DropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false },
                            modifier = Modifier.fillMaxWidth(0.9f)
                        ) {
                            predefinedBoothSelections.forEach { loc ->
                                DropdownMenuItem(
                                    text = { Text(loc) },
                                    onClick = {
                                        selectedBoothLocation = loc
                                        dropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Owner name & shift
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Owner Field
                    OutlinedTextField(
                        value = ownerNameInput,
                        onValueChange = { ownerNameInput = it },
                        label = { Text("Booth Owner Name") },
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("booth_owner_input"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Shift selection Box
                    Column(modifier = Modifier.weight(0.8f)) {
                        Text(
                            text = "Shift (पाली)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf("Morning", "Evening").forEach { shift ->
                                val isSelected = selectedShift == shift
                                Card(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedShift = shift }
                                        .height(44.dp)
                                        .testTag("booth_shift_${shift.lowercase()}"),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) MaterialTheme.colorScheme.secondaryContainer
                                        else MaterialTheme.colorScheme.surface
                                    ),
                                    border = CardDefaults.outlinedCardBorder().copy(
                                        width = if (isSelected) 2.dp else 1.dp
                                    )
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (shift == "Morning") "AM" else "PM",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Interactive 5-Star Cleanliness rating
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Hygiene & Cleanliness Rating (स्वच्छता रेटिंग)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.testTag("cleanliness_star_row")
                        ) {
                            (1..5).forEach { index ->
                                val isStarred = index <= cleanlinessStars
                                Icon(
                                    imageVector = if (isStarred) Icons.Default.Star else Icons.Default.StarBorder,
                                    contentDescription = "Star $index",
                                    tint = if (isStarred) Color(0xFFFBC02D) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clickable { cleanlinessStars = index }
                                )
                            }
                        }
                        Text(
                            text = when (cleanlinessStars) {
                                1 -> "Critically Dirty (असुरक्षित - बहुत गंदा)"
                                2 -> "Needs Improvement (सुधार की आवश्यकता है)"
                                3 -> "Acceptable Cleanliness (संतोषजनक)"
                                4 -> "Good & Sanitary (अच्छा और स्वच्छ)"
                                else -> "Excellent Hygiene (अति उत्तम और कीटाणुरहित)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (cleanlinessStars <= 2) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Chiller & Freezer Refrigeration Unit checks
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Refrigeration Unit Audit (चिल्लर / डीप फ्रीजर स्थिति)",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Thermostat,
                                    contentDescription = "Chiller Temp",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text("Deep Freezer Status", style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        text = if (isChillerWorking) "Compressor Operational" else "Defective / Off-line ⚠️",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isChillerWorking) Color(0xFF4CAF50) else MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Switch(
                                checked = isChillerWorking,
                                onCheckedChange = { isChillerWorking = it },
                                modifier = Modifier.testTag("chiller_switch")
                            )
                        }

                        OutlinedTextField(
                            value = chillerTemperatureInput,
                            onValueChange = { chillerTemperatureInput = it },
                            label = { Text("Recorded Milk Temp (°C)") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chiller_temp_input"),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(12.dp),
                            trailingIcon = { Text("°C", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(end = 8.dp)) },
                            placeholder = { Text("Target: below 4.0°C") }
                        )
                    }
                }
            }

            // Crate logistics and shortages (major business constraint!)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Plastic Crate Auditing (क्रेट मिलान)",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = cratesReceivedInput,
                                onValueChange = { cratesReceivedInput = it },
                                label = { Text("Crates Delivered") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("crates_received_input"),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(8.dp)
                            )

                            OutlinedTextField(
                                value = cratesReturnedInput,
                                onValueChange = { cratesReturnedInput = it },
                                label = { Text("Empty Returned") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("crates_returned_input"),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(8.dp)
                            )
                        }

                        // Shortage alert box
                        if (crateShortage > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = "Shortage alert",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Crate Discrepancy Found:",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                                ) {
                                    Text(
                                        text = "- $crateShortage Crates",
                                        fontWeight = FontWeight.Black,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "✅ All crates accounted for. No shortage.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF4CAF50),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Delivery schedule timings (On-Time, Delayed, Severely Delayed)
            item {
                Column {
                    Text(
                        text = "Delivery Vehicle Timing (गाड़ी आने का समय)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("On-Time", "Delayed", "Late ⚠️").forEach { stat ->
                            val isSelected = deliveryStatusSelection == stat
                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { deliveryStatusSelection = stat }
                                    .testTag("delivery_status_${stat.replace(" ", "").lowercase()}"),
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surface
                                ),
                                border = CardDefaults.outlinedCardBorder().copy(
                                    width = if (isSelected) 2.dp else 1.dp
                                )
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stat,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Save Audit Button
            item {
                Button(
                    onClick = {
                        if (boothIdParsed.isNotBlank() && cratesReceived >= 0) {
                            viewModel.addBoothInspection(
                                boothId = boothIdParsed,
                                location = selectedBoothLocation.substringAfter("- "),
                                ownerName = ownerNameInput,
                                shift = selectedShift,
                                cleanliness = cleanlinessStars,
                                chillerWorking = isChillerWorking,
                                temperature = chillerTemp,
                                cratesReceived = cratesReceived,
                                cratesReturned = cratesReturned,
                                deliveryStatus = deliveryStatusSelection
                            )
                            onNavigateBack()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("save_booth_entry_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Icon(imageVector = Icons.Default.Store, contentDescription = null, modifier = Modifier.padding(end = 8.dp), tint = MaterialTheme.colorScheme.onSecondary)
                    Text("Save Booth Audit Entry", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSecondary)
                }
            }
        }
    }
}
