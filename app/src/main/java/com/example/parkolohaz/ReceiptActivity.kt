package com.example.parkolohaz

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkolohaz.ui.theme.ParkolohazTheme
import java.text.SimpleDateFormat
import java.util.*

class ReceiptActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val plate = intent.getStringExtra("EXTRA_PLATE") ?: "N/A"
        val arrivalTime = intent.getLongExtra("EXTRA_ARRIVAL", 0L)
        val departureTime = intent.getLongExtra("EXTRA_DEPARTURE", 0L)
        val durationText = intent.getStringExtra("EXTRA_DURATION") ?: "N/A"
        val fee = intent.getIntExtra("EXTRA_FEE", 0)

        setContent {
            ParkolohazTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    ReceiptScreen(
                        plate = plate,
                        arrivalTime = arrivalTime,
                        departureTime = departureTime,
                        durationText = durationText,
                        fee = fee,
                        onBack = { finish() },
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptScreen(
    plate: String,
    arrivalTime: Long,
    departureTime: Long,
    durationText: String,
    fee: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateFormat = SimpleDateFormat("yyyy.MM.dd. HH:mm:ss", Locale.getDefault())

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Parkolási Bizonylat") }
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "PARKOLÁSI JEGY",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                    HorizontalDivider()
                    ReceiptRow("Rendszám:", plate)
                    ReceiptRow("Érkezés:", dateFormat.format(Date(arrivalTime)))
                    ReceiptRow("Távozás:", dateFormat.format(Date(departureTime)))
                    ReceiptRow("Parkolási idő:", durationText)
                    HorizontalDivider()
                    ReceiptRow("Fizetendő összeg:", "$fee Ft", isBold = true)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onBack,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Vissza a parkolóhoz", fontSize = 16.sp)
            }
        }
    }
}

@Composable
fun ReceiptRow(label: String, value: String, isBold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
            fontSize = 16.sp
        )
        Text(
            text = value,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
            fontSize = 16.sp
        )
    }
}
