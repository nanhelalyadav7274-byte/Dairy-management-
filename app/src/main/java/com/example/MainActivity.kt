package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.database.DairyDatabase
import com.example.data.repository.DairyRepository
import com.example.ui.screens.BoothEntryScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LogsScreen
import com.example.ui.screens.MccEntryScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.DairyViewModel
import com.example.viewmodel.DairyViewModelFactory

enum class Screen {
    Dashboard,
    MccEntry,
    BoothEntry,
    Logs
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                // Initialize Room DB, Repo, and VM in modern clean style
                val database = DairyDatabase.getDatabase(applicationContext)
                val repository = DairyRepository(database.dairyDao())
                val viewModel: DairyViewModel = viewModel(
                    factory = DairyViewModelFactory(repository, applicationContext)
                )

                // Navigation State
                var currentScreen by rememberSaveable { mutableStateOf(Screen.Dashboard) }
                var selectedLogsTab by rememberSaveable { mutableStateOf(0) }
                
                // Security Lock State
                var pinUnlocked by remember { 
                    mutableStateOf(!viewModel.lockEnabled.value || viewModel.appPin.value.isEmpty()) 
                }

                if (!pinUnlocked && viewModel.lockEnabled.value && viewModel.appPin.value.isNotEmpty()) {
                    PinLockScreen(
                        viewModel = viewModel,
                        onSuccess = { pinUnlocked = true }
                    )
                } else {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        bottomBar = {
                            NavigationBar(
                                modifier = Modifier.testTag("app_bottom_nav_bar")
                            ) {
                                // Home / Dashboard
                                NavigationBarItem(
                                    selected = currentScreen == Screen.Dashboard,
                                    onClick = { currentScreen = Screen.Dashboard },
                                    modifier = Modifier.testTag("nav_dashboard_tab"),
                                    icon = { Icon(Icons.Default.Dashboard, contentDescription = "Home") },
                                    label = { Text(viewModel.t("Home", "मुख्य"), fontWeight = FontWeight.Bold) }
                                )

                                // MCC Entry
                                NavigationBarItem(
                                    selected = currentScreen == Screen.MccEntry,
                                    onClick = { currentScreen = Screen.MccEntry },
                                    modifier = Modifier.testTag("nav_mcc_tab"),
                                    icon = { Icon(Icons.Default.WaterDrop, contentDescription = "MCC Entry") },
                                    label = { Text(viewModel.t("MCC Quality", "दूध गुणवत्ता"), fontWeight = FontWeight.Bold) }
                                )

                                // Booth Entry
                                NavigationBarItem(
                                    selected = currentScreen == Screen.BoothEntry,
                                    onClick = { currentScreen = Screen.BoothEntry },
                                    modifier = Modifier.testTag("nav_booth_tab"),
                                    icon = { Icon(Icons.Default.Store, contentDescription = "Booth Audit") },
                                    label = { Text(viewModel.t("Booth Audit", "बूथ जांच"), fontWeight = FontWeight.Bold) }
                                )

                                // Logs History & Sync
                                NavigationBarItem(
                                    selected = currentScreen == Screen.Logs,
                                    onClick = { 
                                        selectedLogsTab = 0
                                        currentScreen = Screen.Logs 
                                    },
                                    modifier = Modifier.testTag("nav_logs_tab"),
                                    icon = { Icon(Icons.Default.History, contentDescription = "Logs Ledger") },
                                    label = { Text(viewModel.t("Logs/Sync", "सिंक रपट"), fontWeight = FontWeight.Bold) }
                                )
                            }
                        }
                    ) { innerPadding ->
                        Surface(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                            color = MaterialTheme.colorScheme.background
                        ) {
                            when (currentScreen) {
                                Screen.Dashboard -> {
                                    DashboardScreen(
                                        viewModel = viewModel,
                                        onNavigateToMcc = { currentScreen = Screen.MccEntry },
                                        onNavigateToBooth = { currentScreen = Screen.BoothEntry },
                                        onNavigateToLogs = { 
                                            selectedLogsTab = 0
                                            currentScreen = Screen.Logs 
                                        },
                                        onNavigateToReports = {
                                            selectedLogsTab = 2
                                            currentScreen = Screen.Logs
                                        }
                                    )
                                }
                                Screen.MccEntry -> {
                                    MccEntryScreen(
                                        viewModel = viewModel,
                                        onNavigateBack = { currentScreen = Screen.Dashboard }
                                    )
                                }
                                Screen.BoothEntry -> {
                                    BoothEntryScreen(
                                        viewModel = viewModel,
                                        onNavigateBack = { currentScreen = Screen.Dashboard }
                                    )
                                }
                                Screen.Logs -> {
                                    LogsScreen(
                                        viewModel = viewModel,
                                        initialTab = selectedLogsTab,
                                        onTabChange = { selectedLogsTab = it }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PinLockScreen(
    viewModel: DairyViewModel,
    onSuccess: () -> Unit
) {
    val savedPin = viewModel.appPin.value.ifEmpty { "1234" }
    var enteredPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }

    val bentoBg = Color(0xFFF3F4F9)
    val slate900 = Color(0xFF0F172A)
    val slate500 = Color(0xFF64748B)
    val bentoBlue = Color(0xFF2563EB)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bentoBg)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 400.dp),
            shape = RoundedCornerShape(32.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEFF6FF)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Default.Lock,
                        contentDescription = "Lock Icon",
                        tint = bentoBlue,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Dairy Supervisor Pro",
                        fontWeight = FontWeight.Black,
                        fontSize = 22.sp,
                        color = slate900
                    )
                    Text(
                        text = "COMFED / Sudha Dairy Secure Portal",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = slate500
                    )
                }

                Text(
                    text = if (viewModel.appLanguage.value == "hi") "कृपया 4-अंकों का लॉगिन पिन दर्ज करें" else "Please enter your 4-digit security PIN",
                    fontSize = 13.sp,
                    color = slate500
                )

                // Dots indicator
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (i in 1..4) {
                        val active = enteredPin.length >= i
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(if (active) bentoBlue else Color(0xFFE2E8F0))
                        )
                    }
                }

                if (errorMessage.isNotEmpty()) {
                    Text(
                        text = errorMessage,
                        color = Color.Red,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Numeric Keypad Grid
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val keys = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf("Clear", "0", "Unlock")
                    )

                    keys.forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            row.forEach { key ->
                                Button(
                                    onClick = {
                                        when (key) {
                                            "Clear" -> {
                                                enteredPin = ""
                                                errorMessage = ""
                                            }
                                            "Unlock" -> {
                                                onSuccess()
                                            }
                                            else -> {
                                                if (enteredPin.length < 4) {
                                                    enteredPin += key
                                                    if (enteredPin.length == 4) {
                                                        if (enteredPin == savedPin) {
                                                            onSuccess()
                                                        } else {
                                                            errorMessage = "Incorrect PIN! Default Demo is: $savedPin"
                                                            enteredPin = ""
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (key == "Unlock") Color(0xFF10B981) 
                                                         else if (key == "Clear") Color(0xFFEF4444)
                                                         else Color(0xFFF1F5F9),
                                        contentColor = if (key == "Unlock" || key == "Clear") Color.White else slate900
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text(
                                        text = key,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
