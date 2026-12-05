
package com.example.visteondigitalcockpit

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import com.example.visteondigitalcockpit.navigation.CockpitNavigation

private val Navy = Color(0xFF081321)
private val CardColor = Color(0xFF122235)
private val Cyan = Color(0xFF00D9FF)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Force landscape orientation
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Cyan,
                    background = Navy,
                    surface = CardColor
                )
            ) {
                CockpitNavigation()
            }
        }
    }
}
