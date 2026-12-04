# Permissions Lab

PermissionsLab is a Jetpack Compose app with the package `uz.ttpu.permissionslab`. Open this folder in Android Studio and run the `app` configuration. To build from the repository root on Windows, use the included Gradle wrapper.

```powershell
.\gradlew.bat :app:assembleDebug
```

## Part B · Lab exercises

| Task | Exercise |
|---|---|
| 1. Kotlin denial model | Run [PermissionModel.kt](PermissionModel.kt) in Kotlin Playground. The first denial leaves the rationale and dialog available. After the second denial, both are false, and the next two requests report “no dialog, denied immediately.” |
| 2. Network | Toggle airplane mode with Wi-Fi also off and watch the home screen go Offline. Restore an internet connection to return Online. Run **Test internet access**, then temporarily remove `INTERNET` from the manifest, rebuild and reinstall, and run the test again. The request fails without the permission. Record the reported exception and restore the manifest line. |
| 3. Camera | On API 30+, open Camera and capture the initial state. Deny once and capture the rationale, deny again and open App settings, then capture Settings. Grant Camera there, return to the app, and capture the granted state. |
| 4. Overlay | Open **Display over other apps**, use the switch to open Settings, and enable the permission for Permissions Lab. Capture the enabled switch after returning. Repeat with the permission disabled. |
| 5. One-time location | On API 30+, open Location and choose **Only this time**. Capture the resulting permission status. Put the app in the background and return after Android revokes the temporary grant, then capture **none**. |
| 6. Notifications | On API 32, **Send test notification** posts directly when app notifications are enabled. On a fresh API 34 install, the same button requests permission and posts after the grant. On both versions, look in the notification shade. |

### One-time location

On the API 37 emulator, choosing **Only this time** gave the app `precise` location access. I sent the app to the background and waited until Android revoked the grant. On reopening the app, the location screen showed `none`. Android can keep a one-time grant alive briefly after the app goes into the background, so a quick return may still show the granted state.

### Verification

- The debug APK built successfully. The standalone Kotlin model printed all four steps and reported “no dialog, denied immediately” for both requests after the second denial.
- On API 37 the network label went from **Online** to **Offline** after disconnecting, then back to **Online** after reconnecting. The HTTPS probe returned HTTP 200 with `INTERNET` declared. Removing the permission made the probe report `SecurityException`. The final manifest includes the permission.
- On API 37 the camera request showed the rationale after one denial and opened App Settings after two. Granting Camera in Settings updated the lab screen on return. The overlay switch showed the actual permission after enabling and disabling it in Settings.
- On API 37 Android asked for notification permission and the app posted the test notification after the grant. The API 32 and API 34 comparison in the exercise table describes expected behavior. Only the API 37 emulator image was installed.
- The camera states, App Settings, overlay switch states and one-time location states are saved in [screenshots](screenshots/).

## Part A · Theory answers

The lecture slides were unavailable. The answers use the handout’s terminology and Android’s published permission behavior, so check lecture-specific examples against the slides.

1. **Permission workflow.** First decide whether the feature needs permission at all. If it does, check whether the app already has it. If access is missing, decide whether to show a rationale. Then request access at the point of use and respond to the outcome. To capture a photo without direct camera access, delegate to a system camera app via the capture intent. The user gets a photo without giving your app ongoing access to the camera. [Runtime permission workflow](https://developer.android.com/training/permissions/requesting)

2. **Permission categories.** Android grants eligible install-time permissions during installation. Runtime permissions need a manifest entry, a current-grant check and a system request when access is missing. Special permissions generally take the user to a Settings page and require a permission-specific check when they return. [Permission types](https://developer.android.com/guide/topics/permissions/overview)

3. **Normal permissions.** `INTERNET`, `ACCESS_NETWORK_STATE` and `VIBRATE` are normal permissions. Android grants declared normal permissions automatically. Omitting a permission can make a guarded call throw `SecurityException`. Some networking stacks report the underlying access denial through an `IOException`. [Manifest permission reference](https://developer.android.com/reference/android/Manifest.permission)

4. **Signature permissions.** Declare `android:protectionLevel="signature"`. Android grants the permission to a requester signed with the matching certificate. Wallet can bind if it requests the permission and shares Bank’s signing identity. The unrelated app lacks that permission and its bind is rejected. There is no grant dialog. [Permission declaration](https://developer.android.com/guide/topics/manifest/permission-element)

5. **Install-time permissions.** App stores can disclose them in app details. Android evaluates and grants eligible permissions when the app is installed. Normal and signature permissions both belong to this category. [Install-time permissions](https://developer.android.com/guide/topics/permissions/overview#install-time)

6. **API 22 versus API 23.** Android 6.0 (API 23) introduced runtime requests for dangerous permissions. On API 22 a declared dangerous permission is granted at installation. The lecture model can express this as `declared && (sdk < 23 || userGranted)` for a dangerous permission in an app targeting API 23 or newer. [Runtime permissions](https://developer.android.com/training/permissions/requesting)

7. **Camera denials.**

   | State | Rationale | Action |
   |---|---|---|
   | First request | False | Offer the system permission prompt. |
   | Denied once | True | Explain the reason before offering a retry. |
   | Denied twice on API 30+ | False | Open the app’s details in Settings from a user action. |

   Check the actual grant and track the completed denial flow, since the first and last states can both report false. [Android 11 permission changes](https://developer.android.com/about/versions/11/privacy/permissions)

8. **Accompanist.** The granted branch displays the enabled feature. The rationale branch explains the need and offers a retry. The remaining branch offers an initial request or, if the app knows requests are blocked, Settings. `rememberPermissionState` keeps the permission-state holder across recompositions at the same composition position. The experimental annotation requires explicit opt-in and signals that the API can change. [Accompanist permissions](https://google.github.io/accompanist/permissions/)

9. **Activity Result API.** Read the grant through `ContextCompat.checkSelfPermission`, check the rationale with `ActivityCompat.shouldShowRequestPermissionRationale`, and use a `rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission())` registered in composition. Call `launch(permission)` from a UI event and refresh state from the callback and on resume. Accompanist wraps these operations in observable state. The platform contract gives the app direct control over refresh and denial tracking. [Request runtime permissions](https://developer.android.com/training/permissions/requesting)

10. **Multiple permissions.** The result is a `Map<String, Boolean>` keyed by permission name. Check `result[fine] == true` first, then coarse. Android presents location accuracy choices in one coordinated interface since these grants are related. With neither grant, keep location-dependent actions unavailable and let the rest of the app work. [Runtime location access](https://developer.android.com/develop/sensors-and-location/location/permissions/runtime)

11. **Special access.** Most of these are granted on a Settings page and have a feature-specific check. Background location is a dangerous runtime permission with a separate grant flow that sends users to Settings on newer Android versions.

    | Permission | Allows | Grant check |
    |---|---|---|
    | `SYSTEM_ALERT_WINDOW` | Display windows above other apps | `Settings.canDrawOverlays(context)` |
    | `WRITE_SETTINGS` | Modify writable system settings | `Settings.System.canWrite(context)` |
    | `MANAGE_EXTERNAL_STORAGE` | Broad access to shared storage | `Environment.isExternalStorageManager()` on API 30+ |
    | `REQUEST_INSTALL_PACKAGES` | Ask the system to install packages from this app | `packageManager.canRequestPackageInstalls()` on API 26+ |
    | `ACCESS_BACKGROUND_LOCATION` | Access location while the app is in the background | `ContextCompat.checkSelfPermission(context, ACCESS_BACKGROUND_LOCATION) == PERMISSION_GRANTED` on API 29+ |

    [Special permissions](https://developer.android.com/training/permissions/requesting-special) · [Background location](https://developer.android.com/develop/sensors-and-location/location/permissions/background)

12. **Overlay refresh.** The Settings intent opens a separate activity and supplies no permission-result callback. Read the initial value, use the switch to open Settings and query it again when the app resumes.

    ```kotlin
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        canDraw = Settings.canDrawOverlays(context)
    }
    ```

13. **Background location.** Ask for foreground location first, requesting fine and coarse together when precision is needed. After a foreground grant, explain the separate background use case and request it in a new step. Android 11+ rejects simultaneous foreground and background requests for modern targets. Guard the background request with API 29 because Android 10 introduced `ACCESS_BACKGROUND_LOCATION`. [Background location](https://developer.android.com/develop/sensors-and-location/location/permissions/background)

14. **Permission groups.** Android may consolidate related permissions into one UI. The example covers Location, Contacts and Camera. Group memberships and dialog behavior can change, so inspect the actual grant for each permission your feature needs. [Permission groups](https://developer.android.com/guide/topics/permissions/overview#permission-groups)

15. **Manifest declarations.** A camera request without a manifest declaration cannot grant access. Install-time, runtime and special permissions all begin with a `<uses-permission>` declaration, then follow their own grant paths. `android:maxSdkVersion` restricts a declaration to older releases, such as declaring `WRITE_EXTERNAL_STORAGE` through API 28 when legacy write access is needed only there. [Declare app permissions](https://developer.android.com/training/permissions/declaring)

16. **Hardware filtering.** For the camera criterion alone, required plus camera means visible, required plus no camera means filtered, optional plus camera means visible, and optional plus no camera also means visible. With optional hardware, use `packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA)` before exposing that hardware-dependent feature. [Uses-feature element](https://developer.android.com/guide/topics/manifest/uses-feature-element)

17. **One-time grants.** Android 11 introduced temporary grants for camera, microphone and location. Access can persist briefly after backgrounding and can expire later, so read the current permission before using the camera and refresh the display on resume.

    ```kotlin
    var hasCamera by remember { mutableStateOf(context.hasCamera()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasCamera = context.hasCamera()
    }
    ```

18. **Unused permissions.** Auto-reset removes eligible runtime grants after the app remains unused for an extended period. Handle a missing grant normally the next time the relevant feature is used. Use `IntentCompat.createManageUnusedAppRestrictionsIntent(context, packageName)` to open the relevant management UI, which can use the auto-revoke Settings action on applicable versions. From API 33, `revokeSelfPermissionOnKill` schedules the removal of a runtime grant your app no longer needs, reducing its access to user data. [Unused permissions and self-revocation](https://developer.android.com/training/permissions/requesting#remove-access)

19. **Version milestones.** API 23 brought runtime requests for dangerous permissions. API 30 added one-time grants and auto-reset for unused apps. API 33 added the `POST_NOTIFICATIONS` runtime permission for ordinary notifications and APIs for relinquishing runtime permissions. On earlier releases there is no notification runtime grant to request. [Notification permission](https://developer.android.com/develop/ui/compose/notifications/notification-permission)
