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
    private var wakeWordDetected = false

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(7, notification("Ожидание кодовой фразы «Треш 26»"))
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            saveStatus("Ошибка: на устройстве нет доступного сервиса распознавания речи")
            stopSelf()
            return START_NOT_STICKY
        }
        active = true
        wakeWordDetected = false
        saveStatus("Служба запущена. Подключаю распознавание речи…")
        beginListening()
        return START_STICKY
    }

    private fun beginListening() {
        if (!active) return
        try {
            recognizer?.destroy()
            recognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: android.os.Bundle?) {
                        if (!wakeWordDetected) saveStatus("Микрофон слушает. Произнесите: «Треш 26»")
                    }
                    override fun onBeginningOfSpeech() {
                        if (!wakeWordDetected) saveStatus("Речь услышана, распознаю…")
                    }
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {
                        if (!wakeWordDetected) saveStatus("Речь закончилась. Проверяю распознанные слова…")
                    }
                    override fun onError(error: Int) {
                        if (!wakeWordDetected) saveStatus("Ошибка распознавания: ${errorDescription(error)}. Повторяю прослушивание…")
                        scheduleRestart(700)
                    }
                    override fun onResults(results: android.os.Bundle?) {
                        val phrases = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                        val match = phrases.firstOrNull { isWakePhrase(it) }
                        if (match != null) {
                            reportDetected(match)
                        } else if (!wakeWordDetected) {
                            val heard = phrases.firstOrNull()
                            saveStatus(if (heard.isNullOrBlank()) {
                                "Речь не распознана. Проверьте язык распознавания и разрешение микрофона."
                            } else {
                                "Распознано: «$heard». Кодовая фраза не совпала. Ожидаю снова…"
                            })
                        }
                        scheduleRestart(450)
                    }
                    override fun onPartialResults(partialResults: android.os.Bundle?) {
                        val phrases = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                        val match = phrases.firstOrNull { isWakePhrase(it) }
                        if (match != null) reportDetected(match)
                    }
                    override fun onEvent(eventType: Int, params: android.os.Bundle?) {}
                })
            }
            val request = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ru-RU")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)
            }
            recognizer?.startListening(request)
        } catch (e: Exception) {
            saveStatus("Не удалось запустить распознавание: ${e.message ?: "неизвестная ошибка"}")
            scheduleRestart(1500)
        }
    }

    private fun normalize(text: String): String {
        return text.lowercase(Locale("ru", "RU"))
            .replace('ё', 'е')
            .replace("трэш", "треш")
            .replace(Regex("[^а-яa-z0-9\\s]"), " ")
            .replace(Regex("\\bдвадцать\\s+шесть\\b"), "26")
            .replace(Regex("\\bдвадцатьшесть\\b"), "26")
            .replace(Regex("\\bдва\\s+шесть\\b"), "26")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun isWakePhrase(text: String): Boolean {
        return Regex("\\bтреш\\s*26\\b").containsMatchIn(normalize(text))
    }

    private fun reportDetected(recognized: String) {
        if (wakeWordDetected) return
        wakeWordDetected = true
        saveStatus("Кодовая фраза обнаружена: «$recognized». Проверка голоса владельца ещё не подключена; команды заблокированы.")
        updateNotification("Кодовая фраза услышана; команды пока заблокированы")
    }

    private fun errorDescription(error: Int): String = when (error) {
        SpeechRecognizer.ERROR_AUDIO -> "ошибка аудио"
        SpeechRecognizer.ERROR_CLIENT -> "ошибка клиента распознавания"
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "нет разрешения на микрофон"
        SpeechRecognizer.ERROR_NETWORK -> "ошибка сети"
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "тайм-аут сети"
        SpeechRecognizer.ERROR_NO_MATCH -> "не удалось разобрать речь"
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "распознаватель занят"
        SpeechRecognizer.ERROR_SERVER -> "ошибка сервера распознавания"
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "не услышана речь"
        else -> "код $error"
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
