package dev.backbench.android

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.russhwolf.settings.SharedPreferencesSettings
import dev.backbench.core.model.ClientPlatform
import dev.backbench.ui.student.StudentRoot

/** The Android student app: a thin host for the shared Compose UI. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            StudentRoot(
                settings = { SharedPreferencesSettings(getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)) },
                platform = ClientPlatform.Android,
            )
        }
    }

    private companion object {
        const val PREFERENCES = "backbench"
    }
}
