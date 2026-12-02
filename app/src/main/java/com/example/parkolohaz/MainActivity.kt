package com.example.parkolohaz

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkolohaz.data.ParkingDatabaseHelper
import com.example.parkolohaz.data.ParkingItem
import com.example.parkolohaz.data.ParkingPreferences
import com.example.parkolohaz.ui.theme.ParkolohazTheme
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.ceil

class MainActivity : ComponentActivity() {
    private lateinit var dbHelper: ParkingDatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        dbHelper = ParkingDatabaseHelper(this)

        setContent {
            ParkolohazTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    MainScreen(
                        dbHelper = dbHelper,
                        modifier = Modifier.padding(innerPadding),
                        onCheckout = { item, departureTime, fee, durationText ->
                            val intent = Intent(this, ReceiptActivity::class.java).apply {
                                putExtra("EXTRA_PLATE", item.plate)
                                putExtra("EXTRA_ARRIVAL", item.arrivalTime)
                                putExtra("EXTRA_DEPARTURE", departureTime)
                                putExtra("EXTRA_DURATION", durationText)
                                putExtra("EXTRA_FEE", fee)
                            }
                            startActivity(intent)
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    dbHelper: ParkingDatabaseHelper,
    modifier: Modifier = Modifier,
    onCheckout: (ParkingItem, Long, Int, String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var selectedTab by remember { mutableStateOf(0) }
    var activeCars by remember { mutableStateOf(dbHelper.getParkedCars()) }
    var historyCars by remember { mutableStateOf(dbHelper.getHistoryCars()) }

    var plateInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    var showSettingsDialog by remember { mutableStateOf(false) }
    var currentHourlyRate by remember { mutableStateOf(ParkingPreferences.getHourlyRate(context)) }
    var rateInput by remember { mutableStateOf(currentHourlyRate.toString()) }
    var rateError by remember { mutableStateOf<String?>(null) }

    fun refreshData() {
        activeCars = dbHelper.getParkedCars()
        historyCars = dbHelper.getHistoryCars()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Parkolóház") },
                actions = {
                    IconButton(onClick = {
                        rateInput = currentHourlyRate.toString()
                        rateError = null
                        showSettingsDialog = true
                    }) {
                        Icon(Icons.Default.Settings, contentDescription = "Beállítások")
                    }
                }
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Aktív parkolások (${activeCars.size}/10)") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Előzmények (${historyCars.size})") }
                )
            }

            when (selectedTab) {
                0 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Arrival Section
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            elevation = CardDefaults.cardElevation(2.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(16.dp)
                                    .fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Új autó beléptetése", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                OutlinedTextField(
                                    value = plateInput,
                                    onValueChange = {
                                        plateInput = it
                                        errorMessage = null
                                    },
                                    label = { Text("Autó rendszáma") },
                                    singleLine = true,
                                    isError = errorMessage != null,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (errorMessage != null) {
                                    Text(
                                        text = errorMessage!!,
                                        color = MaterialTheme.colorScheme.error,
                                        fontSize = 12.sp
                                    )
                                }
                                Button(
                                    onClick = {
                                        if (activeCars.size >= 10) {
                                            errorMessage = "Teltház! A parkolóház elérte a maximális 10 férőhelyet."
                                            return@Button
                                        }
                                        val trimmedPlate = plateInput.trim()
                                        if (trimmedPlate.isEmpty()) {
                                            errorMessage = "A rendszám nem lehet üres!"
                                            return@Button
                                        }
                                        if (dbHelper.isCarParked(trimmedPlate)) {
                                            errorMessage = "Ezzel a rendszámmal már parkol autó!"
                                            return@Button
                                        }
                                        dbHelper.insertParking(trimmedPlate, System.currentTimeMillis())
                                        plateInput = ""
                                        errorMessage = null
                                        searchQuery = ""
                                        refreshData()
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = activeCars.size < 10
                                ) {
                                    Text(if (activeCars.size >= 10) "Teltház (10/10)" else "Behajtás")
                                }
                            }
                        }

                        // Search Section
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text("Keresés rendszám alapján...") },
                            singleLine = true,
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = "Keresés")
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Default.Clear, contentDescription = "Törlés")
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Parkoló autók: ${activeCars.size} / 10",
                                fontWeight = FontWeight.Medium,
                                fontSize = 16.sp
                            )
                            if (searchQuery.isNotBlank()) {
                                val filteredCount = activeCars.count { it.plate.contains(searchQuery.trim(), ignoreCase = true) }
                                Text(
                                    text = "Találat: $filteredCount",
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        val filteredActiveCars = activeCars.filter {
                            it.plate.contains(searchQuery.trim(), ignoreCase = true)
                        }

                        if (filteredActiveCars.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    if (activeCars.isEmpty()) "Nincs jelenleg parkoló autó." else "Nincs találat a keresésre.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(filteredActiveCars, key = { it.id }) { item ->
                                    ActiveCarItemCard(
                                        item = item,
                                        onDeparture = {
                                            val departureTime = System.currentTimeMillis()
                                            val rate = ParkingPreferences.getHourlyRate(context)
                                            val (fee, durationText) = calculateFee(item.arrivalTime, departureTime, rate)
                                            dbHelper.updateDepartureAndFee(item.id, departureTime, fee)
                                            refreshData()
                                            onCheckout(item, departureTime, fee, durationText)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                1 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Korábbi parkolások előzményei",
                            fontWeight = FontWeight.Medium,
                            fontSize = 16.sp
                        )

                        val totalRevenue = historyCars.sumOf { it.fee ?: 0 }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(16.dp)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Összes bevétel:", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text(
                                    text = "$totalRevenue Ft",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        if (historyCars.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Nincsenek előzmények.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(historyCars, key = { it.id }) { item ->
                                    HistoryCarItemCard(
                                        item = item,
                                        onDelete = {
                                            dbHelper.deleteHistoryItem(item.id)
                                            refreshData()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = { Text("Parkolási díj beállítása") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Add meg az új óradíjat (Ft/óra):")
                    OutlinedTextField(
                        value = rateInput,
                        onValueChange = {
                            rateInput = it
                            rateError = null
                        },
                        label = { Text("Óradíj (Ft)") },
                        singleLine = true,
                        isError = rateError != null
                    )
                    if (rateError != null) {
                        Text(
                            text = rateError!!,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val rate = rateInput.trim().toIntOrNull()
                        if (rate == null || rate <= 0) {
                            rateError = "Kérjük, csak pozitív egész számot adj meg!"
                        } else {
                            ParkingPreferences.setHourlyRate(context, rate)
                            currentHourlyRate = rate
                            showSettingsDialog = false
                        }
                    }
                ) {
                    Text("Mentés")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSettingsDialog = false }) {
                    Text("Mégse")
                }
            }
        )
    }
}

@Composable
fun ActiveCarItemCard(item: ParkingItem, onDeparture: () -> Unit) {
    val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    val arrivalStr = timeFormat.format(Date(item.arrivalTime))

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = item.plate,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Érkezés: $arrivalStr",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(onClick = onDeparture) {
                Text("Távozás")
            }
        }
    }
}

@Composable
fun HistoryCarItemCard(item: ParkingItem, onDelete: () -> Unit) {
    val dateFormat = SimpleDateFormat("yyyy.MM.dd. HH:mm", Locale.getDefault())
    val arrivalStr = dateFormat.format(Date(item.arrivalTime))
    val departureStr = item.departureTime?.let { dateFormat.format(Date(it)) } ?: "-"
    val feeStr = item.fee?.let { "$it Ft" } ?: "-"

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.plate,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Érkezett: $arrivalStr",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Távozott: $departureStr",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Fizetve: $feeStr",
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Törlés",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

fun calculateFee(arrivalTime: Long, departureTime: Long, hourlyRate: Int): Pair<Int, String> {
    val durationMs = departureTime - arrivalTime
    val durationMinutes = ceil(durationMs / 60000.0).toLong().coerceAtLeast(1L)
    val hours = ((durationMinutes + 59) / 60).toInt().coerceAtLeast(1)
    val fee = hours * hourlyRate

    val hoursPart = durationMinutes / 60
    val minsPart = durationMinutes % 60
    val durationText = if (hoursPart > 0) {
        "$hoursPart óra $minsPart perc"
    } else {
        "$minsPart perc"
    }
    return Pair(fee, durationText)
}
