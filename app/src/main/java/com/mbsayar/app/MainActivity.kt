package com.mbsayar.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Surface
import com.mbsayar.app.ui.MbSayarNavHost
import com.mbsayar.app.ui.MbSayarTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as MbSayarApplication).container
        setContent {
            MbSayarTheme {
                Surface(color = androidx.compose.material3.MaterialTheme.colorScheme.background) {
                    MbSayarNavHost(container)
                }
            }
        }
    }
}
