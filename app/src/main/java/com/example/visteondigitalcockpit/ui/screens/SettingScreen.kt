
package com.example.visteondigitalcockpit.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsScreen() {
    var bluetoothEnabled by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF081321))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(
            "SETTINGS",
            color = Color(0xFF00D9FF),
            fontSize = 24.sp
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "Bluetooth",
                color = Color.White,
                fontSize = 18.sp
            )

            Switch(
                checked = bluetoothEnabled,
                onCheckedChange = { bluetoothEnabled = it }
            )
        }

        Text(
            "Visteon Digital Cockpit v1.0",
            color = Color(0xFF8DA3B8),
            fontSize = 13.sp
        )
    }
}
