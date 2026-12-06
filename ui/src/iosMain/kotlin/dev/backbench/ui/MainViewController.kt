package dev.backbench.ui

import androidx.compose.ui.window.ComposeUIViewController
import com.russhwolf.settings.NSUserDefaultsSettings
import dev.backbench.core.model.ClientPlatform
import dev.backbench.ui.student.StudentRoot
import platform.Foundation.NSUserDefaults
import platform.UIKit.UIViewController

/** Entry point called from the Swift app: the whole iOS student app is this shared Compose UI. */
fun mainViewController(): UIViewController = ComposeUIViewController {
    StudentRoot(
        settings = { NSUserDefaultsSettings(NSUserDefaults.standardUserDefaults) },
        platform = ClientPlatform.Ios,
    )
}
