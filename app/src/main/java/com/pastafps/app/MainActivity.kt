package com.pastafps.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import com.pastafps.app.ui.root.PastaRoot
import com.pastafps.core.designsystem.theme.PastaFpsTheme

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as PastaFpsApplication).container
        setContent {
            PastaFpsTheme {
                PastaRoot(container = container)
            }
        }
    }
}
