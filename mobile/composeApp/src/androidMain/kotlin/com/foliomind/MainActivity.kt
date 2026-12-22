package com.foliomind

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // RTL mirroring is driven by the selected locale (docs 29 §5). Default LTR here.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                App()
            }
        }
    }
}
