package com.voiceowner.control

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import java.util.Locale

class WakeWordService : Service() {
    private var recognizer: SpeechRecognizer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var active = false
    private val wakePhrase = "треш 26"

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(7, notification("Ожидание кодовой фразы «Треш 26»"))
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            saveStatus("На устройстве нет доступного сервиса распознавания речи")
            stopSelf()
            return START_NOT_STICKY
        }
        active = true
        beginListening()
        return START_STICKY
    }

    private fun beginListening() {
        if (!active) return
        try {
            recognizer?.destroy()
            recognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: android.os.Bundle?) { saveStatus("Слушаю кодовую фразу «Треш 26»") }
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {}
                    override fun onError(error: Int) { scheduleRestart() }
                    override fun onResults(results: android.os.Bundle?) {
                        val phrases = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                        if (phrases.any { it.lowercase(Locale("ru", "RU")).contains(wakePhrase) }) {
                            saveStatus("Кодовая фраза обнаружена. Нужна отдельная проверка голоса владельца.")
                            updateNotification("Кодовая фраза обнаружена; команды заблокированы до проверки владельца")
                        }
                        scheduleRestart(350)
                    }
                    override fun onPartialResults(partialResults: android.os.Bundle?) {
                        val phrases = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                        if (phrases.any { it.lowercase(Locale("ru", "RU")).contains(wakePhrase) }) {
                            saveStatus("Услышана кодовая фраза. Ожидается завершение распознавания.")
                        }
                    }
                    override fun onEvent(eventType: Int, params: android.os.Bundle?) {}
                })
            }
            val request = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            recognizer?.startListening(request)
        } catch (_: Exception) {
            scheduleRestart(1500)
        }
    }

    private fun scheduleRestart(delay: Long = 900) {
        if (active) handler.postDelayed({ if (active) beginListening() }, delay)
    }

    private fun saveStatus(value: String) {
        getSharedPreferences("voice_owner", MODE_PRIVATE).edit().putString("status", value).apply()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel("voice_owner_service", "Voice Owner Control", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun notification(message: String): Notification {
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, "voice_owner_service") else Notification.Builder(this)
        return builder.setContentTitle("Voice Owner Control").setContentText(message)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now).setOngoing(true).build()
    }

    private fun updateNotification(message: String) {
        getSystemService(NotificationManager::class.java).notify(7, notification(message))
    }

    override fun onDestroy() {
        active = false
        handler.removeCallbacksAndMessages(null)
        recognizer?.destroy()
        recognizer = null
        saveStatus("Ожидание остановлено")
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
