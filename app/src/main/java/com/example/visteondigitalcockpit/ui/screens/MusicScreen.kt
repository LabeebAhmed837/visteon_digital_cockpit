
package com.example.visteondigitalcockpit.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun MusicScreen() {
    var isPlaying by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF081321))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "NOW PLAYING",
            color = Color(0xFF00D9FF),
            fontSize = 24.sp
        )

        Spacer(Modifier.height(24.dp))

        Text(
            "No music connected",
            color = Color.White,
            fontSize = 20.sp
        )

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = { isPlaying = !isPlaying }
        ) {
            Text(if (isPlaying) "Pause" else "Play")
        }
    }
}
