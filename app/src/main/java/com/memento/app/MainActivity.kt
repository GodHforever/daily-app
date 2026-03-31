package com.memento.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.memento.app.ui.theme.MementoTheme
import com.memento.app.ui.navigation.MementoNavHost
import timber.log.Timber

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Timber.d("MainActivity onCreate 开始")
        try {
            enableEdgeToEdge()
        } catch (e: Exception) {
            Timber.w(e, "enableEdgeToEdge 失败，忽略")
        }
        setContent {
            MementoTheme {
                MementoNavHost()
            }
        }
        Timber.d("MainActivity onCreate 完成")
    }
}
