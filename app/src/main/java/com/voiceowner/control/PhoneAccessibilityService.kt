package com.voiceowner.control

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import android.accessibilityservice.GestureDescription

/**
 * Accessibility bridge for hands-free navigation.
 * Commands are accepted only during a short owner-verification session.
 * Wake-word detection does not create that session.
 */
class PhoneAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Screen text and UI events are deliberately not collected or stored.
    }

    override fun onInterrupt() = Unit

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action != ACTION_CONTROL) return START_NOT_STICKY
        if (!isOwnerSessionValid()) {
            saveStatus("Команда отклонена: сначала требуется проверка голоса владельца")
            return START_NOT_STICKY
        }

        val command = intent.getStringExtra(EXTRA_COMMAND).orEmpty()
        val ok = when (command) {
            CMD_BACK -> performGlobalAction(GLOBAL_ACTION_BACK)
            CMD_HOME -> performGlobalAction(GLOBAL_ACTION_HOME)
            CMD_RECENTS -> performGlobalAction(GLOBAL_ACTION_RECENTS)
            CMD_NOTIFICATIONS -> performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
            CMD_QUICK_SETTINGS -> performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS)
            CMD_SCROLL_UP -> swipe(verticalUp = true)
            CMD_SCROLL_DOWN -> swipe(verticalUp = false)
            else -> {
                saveStatus("Неизвестная команда управления: $command")
                false
            }
        }
        if (ok) saveStatus("Выполнена команда: $command")
        else if (command.isNotBlank()) saveStatus("Не удалось выполнить команду: $command")
        return START_NOT_STICKY
    }

    private fun swipe(verticalUp: Boolean): Boolean {
        val metrics = resources.displayMetrics
        val x = metrics.widthPixels * 0.5f
        val startY = if (verticalUp) metrics.heightPixels * 0.72f else metrics.heightPixels * 0.28f
        val endY = if (verticalUp) metrics.heightPixels * 0.28f else metrics.heightPixels * 0.72f
        val path = Path().apply {
            moveTo(x, startY)
            lineTo(x, endY)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 350))
            .build()
        return dispatchGesture(gesture, null, null)
    }

    private fun isOwnerSessionValid(): Boolean {
        val until = getSharedPreferences(PREFS, MODE_PRIVATE)
            .getLong(KEY_OWNER_VERIFIED_UNTIL, 0L)
        return until > System.currentTimeMillis()
    }

    private fun saveStatus(value: String) {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(KEY_STATUS, value).apply()
    }

    companion object {
        const val ACTION_CONTROL = "com.voiceowner.control.ACTION_CONTROL"
        const val EXTRA_COMMAND = "command"
        const val CMD_BACK = "назад"
        const val CMD_HOME = "домой"
        const val CMD_RECENTS = "последние приложения"
        const val CMD_NOTIFICATIONS = "уведомления"
        const val CMD_QUICK_SETTINGS = "быстрые настройки"
        const val CMD_SCROLL_UP = "прокрутить вверх"
        const val CMD_SCROLL_DOWN = "прокрутить вниз"
        const val PREFS = "voice_owner"
        const val KEY_OWNER_VERIFIED_UNTIL = "owner_verified_until"
        const val KEY_STATUS = "status"
    }
}
