package com.leadcloser.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.leadcloser.app.ui.LeadCloserApp
import com.leadcloser.app.ui.LeadCloserTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NotificationHelper.ensureChannel(this)
        setContent {
            LeadCloserTheme {
                LeadCloserApp()
            }
        }
    }
}
