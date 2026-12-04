package uz.ttpu.permissionslab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            if (isSystemInDarkTheme()) {
                MaterialTheme(colorScheme = darkColorScheme()) { PermissionsLab(this) }
            } else {
                MaterialTheme { PermissionsLab(this) }
            }
        }
    }
}

private enum class Screen(val title: String) {
    Home("Permissions Lab"),
    Camera("Camera"),
    Overlay("Display over other apps"),
    Location("Location"),
    Notifications("Notifications")
}

@Composable
private fun PermissionsLab(activity: ComponentActivity) {
    var screen by rememberSaveable { mutableStateOf(Screen.Home) }
    BackHandler(enabled = screen != Screen.Home) { screen = Screen.Home }

    Scaffold { insets ->
        key(screen) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(insets)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (screen != Screen.Home) {
                    TextButton(onClick = { screen = Screen.Home }) { Text("Back to home") }
                }
                Text(screen.title, style = MaterialTheme.typography.headlineLarge)
                when (screen) {
                    Screen.Home -> {
                        NetworkStatus()
                        for (destination in Screen.entries.drop(1)) {
                            OutlinedButton(
                                onClick = { screen = destination },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(destination.title)
                            }
                        }
                    }
                    Screen.Camera -> CameraScreen(activity)
                    Screen.Overlay -> OverlayScreen()
                    Screen.Location -> LocationScreen()
                    Screen.Notifications -> NotificationsScreen()
                }
            }
        }
    }
}
