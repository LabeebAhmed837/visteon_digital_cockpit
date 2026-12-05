
package com.example.visteondigitalcockpit.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun CallsScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF081321))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "PHONE CALLS",
            color = Color(0xFF00D9FF),
            fontSize = 24.sp
        )

        Spacer(Modifier.height(20.dp))

        Text(
            "No active calls",
            color = Color.White,
            fontSize = 20.sp
        )

        Text(
            "Connect your phone to manage calls.",
            color = Color(0xFF8DA3B8),
            fontSize = 14.sp
        )
    }
}
