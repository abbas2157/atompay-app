package com.ecommerce.atompay

import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.view.WindowManager
import io.flutter.embedding.android.FlutterFragmentActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel

// FragmentActivity: required by local_auth (biometric prompt).
class MainActivity : FlutterFragmentActivity() {
    companion object {
        /** Must equal the manifest's default_notification_channel_id and the id the server sends. */
        private const val PUSH_CHANNEL_ID = "atompay_default"
    }

    /**
     * The app creates its own notification channel, so instalment reminders arrive at
     * HIGH importance with a heads-up banner.
     *
     * This app has no local-notifications plugin, so there was nowhere in Dart to do it
     * and the FCM SDK was left to invent a channel — fcm_fallback_notification_channel,
     * importance 3. A channel's importance cannot be raised after it exists, so it has
     * to be created before the first notification; doing it here is enough, because a
     * push can only be sent to a token, and a token only exists once the app has run.
     */
    private fun createPushChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(PUSH_CHANNEL_ID) != null) return
        manager.createNotificationChannel(
            NotificationChannel(
                PUSH_CHANNEL_ID,
                "Payments and account",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Instalments due, limit decisions and account updates."
            },
        )
    }

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)
        createPushChannel()
        // FLAG_SECURE on KYC screens: no screenshots, blank recents preview.
        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, "com.ecommerce.atompay/secure")
            .setMethodCallHandler { call, result ->
                when (call.method) {
                    "setSecure" -> {
                        if (call.arguments == true) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        }
                        result.success(null)
                    }
                    // Biometric lock on: blank recents thumbnail (Android 13+).
                    "setRecentsHidden" -> {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            setRecentsScreenshotEnabled(call.arguments != true)
                        }
                        result.success(null)
                    }
                    else -> result.notImplemented()
                }
            }
    }
}
