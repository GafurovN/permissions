package uz.ttpu.permissionslab

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

private const val CAMERA_BLOCKED = "camera_blocked"
private const val NOTIFICATION_CHANNEL = "permission_lab_test"

@Composable
internal fun CameraScreen(activity: ComponentActivity) {
    val permission = Manifest.permission.CAMERA
    val preferences = remember(activity) {
        activity.getSharedPreferences("permission_lab", Context.MODE_PRIVATE)
    }
    var granted by remember { mutableStateOf(activity.hasPermission(permission)) }
    var showRationale by remember {
        mutableStateOf(activity.shouldShowRequestPermissionRationale(permission))
    }
    var blocked by remember { mutableStateOf(preferences.getBoolean(CAMERA_BLOCKED, false)) }
    var settingsUnavailable by remember { mutableStateOf(false) }
    var retryingAfterDenial by rememberSaveable { mutableStateOf(false) }

    fun updateBlocked(value: Boolean) {
        blocked = value
        preferences.edit().putBoolean(CAMERA_BLOCKED, value).apply()
    }

    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        val hadRationale = retryingAfterDenial
        retryingAfterDenial = false
        granted = activity.hasPermission(permission)
        showRationale = activity.shouldShowRequestPermissionRationale(permission)
        if (granted || showRationale) {
            updateBlocked(false)
        } else if (hadRationale) {
            updateBlocked(true)
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        granted = activity.hasPermission(permission)
        showRationale = activity.shouldShowRequestPermissionRationale(permission)
        if (blocked && (granted || showRationale)) updateBlocked(false)
    }

    when {
        granted -> Text("Camera permission granted.")
        showRationale -> {
            Text("Camera permission was denied. Allow it to complete this exercise.")
            Button(onClick = {
                retryingAfterDenial = true
                request.launch(permission)
            }) { Text("Request again") }
        }
        blocked -> {
            Text("Camera permission is off. You can grant it in App settings.")
            Button(onClick = {
                settingsUnavailable = !activity.openAppSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            }) { Text("Open Settings") }
        }
        else -> {
            Text("Camera permission has not been granted.")
            Button(onClick = { request.launch(permission) }) { Text("Request camera permission") }
        }
    }
    if (settingsUnavailable) Text("App settings are unavailable on this device.")
}

@Composable
internal fun OverlayScreen() {
    val context = LocalContext.current
    var canDraw by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var settingsUnavailable by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        canDraw = Settings.canDrawOverlays(context)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Overlay permission", modifier = Modifier.weight(1f))
        Switch(
            checked = canDraw,
            onCheckedChange = {
                settingsUnavailable = !context.openAppSettings(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
            },
            modifier = Modifier.semantics { contentDescription = "Overlay permission" }
        )
    }
    Text(if (canDraw) "Allowed" else "Off")
    Text("Use the switch to manage this permission in Android Settings.")
    if (settingsUnavailable) Text("Overlay settings are unavailable on this device.")
}

private enum class LocationAccess(val label: String) {
    Precise("precise"), Approximate("approximate"), None("none")
}

@Composable
internal fun LocationScreen() {
    val context = LocalContext.current
    val fine = Manifest.permission.ACCESS_FINE_LOCATION
    val coarse = Manifest.permission.ACCESS_COARSE_LOCATION
    fun readAccess() = locationAccess(context.hasPermission(fine), context.hasPermission(coarse))

    var access by remember { mutableStateOf(readAccess()) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        access = if (grants.isEmpty()) readAccess() else locationAccess(grants[fine] == true, grants[coarse] == true)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { access = readAccess() }

    Text("Location access: ${access.label}")
    Button(onClick = { request.launch(arrayOf(fine, coarse)) }) {
        Text("Request location permission")
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Text("Choose “Only this time” to observe how a temporary grant expires.")
    }
}

private fun locationAccess(fine: Boolean, coarse: Boolean) = when {
    fine -> LocationAccess.Precise
    coarse -> LocationAccess.Approximate
    else -> LocationAccess.None
}

@Composable
internal fun NotificationsScreen() {
    val context = LocalContext.current
    val requiresPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val permission = Manifest.permission.POST_NOTIFICATIONS
    var result by remember { mutableStateOf<String?>(null) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        result = if (granted) context.sendTestNotification() else "Notification permission denied."
    }
    Text(if (requiresPermission) "Android may ask for notification permission." else "This Android version uses system notification settings.")
    Button(onClick = {
        if (requiresPermission && !context.hasPermission(permission)) {
            request.launch(permission)
        } else {
            result = context.sendTestNotification()
        }
    }) {
        Text("Send test notification")
    }
    result?.let { Text(it) }
}

private fun Context.sendTestNotification(): String {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        !hasPermission(Manifest.permission.POST_NOTIFICATIONS)
    ) {
        return "Notification permission denied."
    }

    val manager = getSystemService(NotificationManager::class.java)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        manager.createNotificationChannel(
            NotificationChannel(NOTIFICATION_CHANNEL, "Lab tests", NotificationManager.IMPORTANCE_DEFAULT)
        )
        if (manager.getNotificationChannel(NOTIFICATION_CHANNEL).importance == NotificationManager.IMPORTANCE_NONE) {
            return "The Lab tests channel is off in Settings."
        }
    }

    val notifications = NotificationManagerCompat.from(this)
    if (!notifications.areNotificationsEnabled()) return "Notifications are off in Settings."

    val notification = NotificationCompat.Builder(this, NOTIFICATION_CHANNEL)
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle("Permissions Lab")
        .setContentText("Your test notification arrived.")
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .setAutoCancel(true)
        .build()
    return try {
        notifications.notify(1, notification)
        "Test notification sent."
    } catch (_: SecurityException) {
        "Android blocked the test notification."
    }
}

private fun Context.hasPermission(permission: String) =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

private fun Context.openAppSettings(action: String): Boolean = try {
    startActivity(Intent(action, "package:$packageName".toUri()))
    true
} catch (_: ActivityNotFoundException) {
    false
}
