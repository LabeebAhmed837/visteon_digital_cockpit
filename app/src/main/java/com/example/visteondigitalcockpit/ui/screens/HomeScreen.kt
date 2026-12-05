
package com.example.visteondigitalcockpit.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.visteondigitalcockpit.viewmodel.CockpitViewModel

private val Navy = Color(0xFF081321)
private val CardColor = Color(0xFF122235)
private val Cyan = Color(0xFF00D9FF)
private val White = Color(0xFFF4F8FC)
private val Muted = Color(0xFF8DA3B8)
private val Green = Color(0xFF36D399)

@Composable
fun HomeScreen(
    cockpitViewModel: CockpitViewModel = viewModel()
) {
    val vehicle by cockpitViewModel.vehicleData.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Navy)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {

        // HEADER
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "VISTEON",
                    color = Cyan,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "DIGITAL COCKPIT",
                    color = Muted,
                    fontSize = 9.sp,
                    letterSpacing = 2.sp
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("●", color = Green, fontSize = 12.sp)
                Spacer(Modifier.width(6.dp))
                Text(
                    "SYSTEM ONLINE",
                    color = White,
                    fontSize = 10.sp
                )
                Spacer(Modifier.width(20.dp))
                Text(
                    "15:30",
                    color = White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // MAIN DASHBOARD
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            // BATTERY AND FUEL
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatusCard(
                    title = "BATTERY",
                    value = "${vehicle.battery}%",
                    subtitle = "Battery level",
                    progress = vehicle.battery / 100f,
                    modifier = Modifier.weight(1f)
                )

                StatusCard(
                    title = "FUEL LEVEL",
                    value = "${vehicle.fuel}%",
                    subtitle = "Fuel remaining",
                    progress = vehicle.fuel / 100f,
                    modifier = Modifier.weight(1f)
                )
            }

            // SPEEDOMETER
            Card(
                modifier = Modifier
                    .weight(1.4f)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = CardColor
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        "CURRENT SPEED",
                        color = Muted,
                        fontSize = 11.sp,
                        letterSpacing = 2.sp
                    )

                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            "${vehicle.speed}",
                            color = Cyan,
                            fontSize = 65.sp,
                            fontWeight = FontWeight.Light
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            "km/h",
                            color = White,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.7f)
                            .height(3.dp)
                            .background(Cyan, CircleShape)
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        if (vehicle.speed == 0) "PARKED" else "DRIVING",
                        color = Green,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )
                }
            }

            // VEHICLE INFORMATION
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InfoCard(
                    title = "DRIVING RANGE",
                    value = "${vehicle.range} km",
                    subtitle = "Estimated range",
                    modifier = Modifier.weight(1f)
                )

                InfoCard(
                    title = "CONNECTIVITY",
                    value = "Disconnected",
                    subtitle = "Bluetooth status",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StatusCard(
    title: String,
    value: String,
    subtitle: String,
    progress: Float,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = CardColor
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                title,
                color = Muted,
                fontSize = 10.sp,
                letterSpacing = 1.sp
            )

            Text(
                value,
                color = Cyan,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                subtitle,
                color = Muted,
                fontSize = 10.sp
            )

            Spacer(Modifier.height(7.dp))

            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = Cyan,
                trackColor = Navy
            )
        }
    }
}

@Composable
private fun InfoCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = CardColor
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                title,
                color = Muted,
                fontSize = 10.sp,
                letterSpacing = 1.sp
            )
            Spacer(Modifier.height(5.dp))
            Text(
                value,
                color = Cyan,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                subtitle,
                color = Muted,
                fontSize = 10.sp
            )
        }
    }
}
