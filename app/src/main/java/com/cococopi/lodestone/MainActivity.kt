package com.cococopi.lodestone

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.cococopi.lodestone.ui.LodestoneApp
import com.cococopi.lodestone.ui.theme.LodestoneTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LodestoneTheme {
                LodestoneApp()
            }
        }
    }
}
