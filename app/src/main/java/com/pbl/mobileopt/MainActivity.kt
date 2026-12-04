package com.pbl.mobileopt

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.pbl.mobileopt.data.android.scheduler.CheckpointJobService
import com.pbl.mobileopt.navigation.AppNav
import com.pbl.mobileopt.ui.theme.MobileOptTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CheckpointJobService.scheduleSparseCheckpoint(this)
        enableEdgeToEdge()
        setContent {
            MobileOptTheme {
                AppNav()
            }
        }
    }
}
