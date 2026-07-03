package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.viewmodel.DairyViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MccEntryScreen(
    viewModel: DairyViewModel,
    onNavigateBack: () -> Unit
) {
    // Form Inputs State
    var selectedMcc by rememberSaveable { mutableStateOf(viewModel.biharMccCenters[0]) }
    var dropdownExpanded by remember { mutableStateOf(false) }

    var producerCode by rememberSaveable { mutableStateOf("") }
    var producerName by rememberSaveable { mutableStateOf("") }
    var village by rememberSaveable { mutableStateOf("") }
    var customDateStr by rememberSaveable { mutableStateOf("") }

    var milkType by rememberSaveable { mutableStateOf("Cow") } // "Cow" or "Buffalo"
    var quantityInput by rememberSaveable { mutableStateOf("500") }
    var fatInput by rememberSaveable { mutableStateOf("4.0") }
    var clrInput by rememberSaveable { mutableStateOf("28.0") }
    var temperatureInput by rememberSaveable { mutableStateOf("4.0") }
    var supervisorNotes by rememberSaveable { mutableStateOf("") }

    // Dynamic Calculated Values based on inputs
    val quantity = quantityInput.toDoubleOrNull() ?: 0.0
    val fat = fatInput.toDoubleOrNull() ?: 0.0
    val clr = clrInput.toDoubleOrNull() ?: 0.0
    val temp = temperatureInput.toDoubleOrNull() ?: 0.0

    val calculatedSnf = viewModel.calculateSnf(clr, fat)
    val calculatedRate = viewModel.calculateRate(milkType, fat, calculatedSnf)
    val calculatedTotal = quantity * calculatedRate

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("New Milk Quality Test", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("mcc_back_button")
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
            // Heading Info
            item {
                Text(
                    text = "Milk Collection Center Entry (दूध संकलन केंद्र प्रविष्टि)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // MCC Dropdown Selection
            item {
                Column {
                    Text(
                        text = "Select Collection Center (केंद्र का चयन करें)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    Box {
                        OutlinedTextField(
                            value = selectedMcc,
                            onValueChange = {},
                            readOnly = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { dropdownExpanded = true }
                                .testTag("mcc_dropdown_field"),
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
                            viewModel.biharMccCenters.forEach { center ->
                                DropdownMenuItem(
                                    text = { Text(center) },
                                    onClick = {
                                        selectedMcc = center
                                        dropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Optional Producer Info Header
            item {
                Text(
                    text = "Producer & Location Info (उत्पादक एवं स्थान - optional)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            // Producer Code & Name
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = producerCode,
                        onValueChange = { producerCode = it },
                        label = { Text("Producer Code (उत्पादक कोड)") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("producer_code_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = producerName,
                        onValueChange = { producerName = it },
                        label = { Text("Producer Name (नाम)") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("producer_name_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            // Village & Date
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = village,
                        onValueChange = { village = it },
                        label = { Text("Village (गाँव)") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("village_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = customDateStr,
                        onValueChange = { customDateStr = it },
                        label = { Text("Date (e.g. DD-MM-YYYY)") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("date_input"),
                        shape = RoundedCornerShape(12.dp),
                        placeholder = { Text("e.g. 03-07-2026") }
                    )
                }
            }

            // Milk Type Toggle (Cow vs Buffalo)
            item {
                Column {
                    Text(
                        text = "Milk Type (दूध का प्रकार)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Cow selection
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { milkType = "Cow" }
                                .testTag("milk_type_cow"),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (milkType == "Cow") MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surface
                            ),
                            border = CardDefaults.outlinedCardBorder().copy(
                                width = if (milkType == "Cow") 2.dp else 1.dp
                            )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Cow Milk (गाय)",
                                    fontWeight = FontWeight.Bold,
                                    color = if (milkType == "Cow") MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        // Buffalo selection
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { milkType = "Buffalo" }
                                .testTag("milk_type_buffalo"),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (milkType == "Buffalo") MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surface
                            ),
                            border = CardDefaults.outlinedCardBorder().copy(
                                width = if (milkType == "Buffalo") 2.dp else 1.dp
                            )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Buffalo Milk (भैंस)",
                                    fontWeight = FontWeight.Bold,
                                    color = if (milkType == "Buffalo") MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Input fields row: Quantity and Temperature
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Qty Field
                    OutlinedTextField(
                        value = quantityInput,
                        onValueChange = { quantityInput = it },
                        label = { Text("Quantity (Liters)") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quantity_input_field"),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Temp Field
                    OutlinedTextField(
                        value = temperatureInput,
                        onValueChange = { temperatureInput = it },
                        label = { Text("Temp (°C)") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("temp_input_field"),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        trailingIcon = { Text("°C", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(end = 8.dp)) }
                    )
                }
            }

            // Lab parameters: FAT% and CLR (Lactometer Reading)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // FAT % Field
                    OutlinedTextField(
                        value = fatInput,
                        onValueChange = { fatInput = it },
                        label = { Text("FAT % (वसा)") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fat_input_field"),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        placeholder = { Text("e.g. 4.5") }
                    )

                    // CLR (Corrected Lactometer Reading)
                    OutlinedTextField(
                        value = clrInput,
                        onValueChange = { clrInput = it },
                        label = { Text("CLR (लैक्टोमीटर)") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("clr_input_field"),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        placeholder = { Text("e.g. 28") }
                    )
                }
            }

            // Live Automatic SNF & Rate Calculation Breakdown Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f))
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
                                imageVector = Icons.Default.Info,
                                contentDescription = "Calc details",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                "Live Quality Calculations (गणना विवरण)",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }

                        Divider(color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.15f))

                        // SNF formula breakdown
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Calculated SNF (एस.एन.एफ)", style = MaterialTheme.typography.bodySmall)
                                Text("Formula: (CLR/4) + (0.2*FAT) + 0.36", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.6f))
                            }
                            Text(
                                text = String.format(Locale.getDefault(), "%.2f%%", calculatedSnf),
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        // Rate/L breakdown
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Rate Per Liter (दर प्रति लीटर)", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = if (milkType == "Cow") "Cow Formula: (FAT * 4.4) + (SNF * 3.3)"
                                    else "Buffalo Formula: (FAT * 4.8) + (SNF * 3.6)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.6f)
                                )
                            }
                            Text(
                                text = String.format(Locale.getDefault(), "₹%.2f / L", calculatedRate),
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Divider(color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.15f))

                        // Total milk batch value
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Total Batch Value (कुल मूल्य)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = String.format(Locale.getDefault(), "₹%,.2f", calculatedTotal),
                                fontWeight = FontWeight.Black,
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color(0xFF4CAF50)
                            )
                        }
                    }
                }
            }

            // Supervisor Notes Field
            item {
                OutlinedTextField(
                    value = supervisorNotes,
                    onValueChange = { supervisorNotes = it },
                    label = { Text("Supervisor Quality Notes (विशेष टिप्पणी)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .testTag("mcc_notes_field"),
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    placeholder = { Text("e.g. Milk fat and SNF meet quality standards. No water dilution detected.") }
                )
            }

            // Save Entry Button
            item {
                Button(
                    onClick = {
                        if (quantity > 0.0 && fat > 0.0 && clr > 0.0) {
                            viewModel.addMccCollection(
                                mccName = selectedMcc,
                                milkType = milkType,
                                quantity = quantity,
                                fat = fat,
                                clr = clr,
                                temperature = temp,
                                notes = supervisorNotes,
                                producerCode = producerCode,
                                producerName = producerName,
                                village = village,
                                dateString = customDateStr
                            )
                            onNavigateBack()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("save_mcc_entry_button"),
                    shape = RoundedCornerShape(12.dp),
                    enabled = (quantity > 0.0 && fat > 0.0 && clr > 0.0),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(imageVector = Icons.Default.WaterDrop, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                    Text("Save Quality Test Entry", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }
    }
}
