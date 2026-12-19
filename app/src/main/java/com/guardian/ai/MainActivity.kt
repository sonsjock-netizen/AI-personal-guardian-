package com.guardian.ai

import android.os.Bundle
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.speech.tts.TextToSpeech
import android.speech.RecognizerIntent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.appcompat.app.AppCompatActivity
import com.guardian.ai.databinding.ActivityMainBinding
import java.util.Locale

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var binding: ActivityMainBinding
    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        tts = TextToSpeech(this, this)

        updatePhoneHealth()
        updateInternetStatus()

        binding.voiceButton.setOnClickListener {
            startVoiceRecognition()
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.UK
            binding.statusText.text = "Guardian is ready. Tap to speak."
            speak("Hello. I am your personal Guardian.")
        }
    }

    private fun speak(message: String) {
        tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "guardian_speech")
    }

    private fun startVoiceRecognition() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE,
                Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Talk to Guardian")
        }

        try {
            startActivityForResult(intent, 100)
        } catch (e: Exception) {
            binding.statusText.text = "Voice recognition is unavailable."
        }
    }

    @Deprecated("Deprecated in Android API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == 100 && resultCode == RESULT_OK) {
            val result = data?.getStringArrayListExtra(
                RecognizerIntent.EXTRA_RESULTS
            )
            val question = result?.firstOrNull() ?: return

            binding.statusText.text = "You said: $question"
            speak("I heard you say $question")
        }
    }

    private fun updatePhoneHealth() {
        val batteryIntent = registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )

        val level = batteryIntent?.getIntExtra(
            BatteryManager.EXTRA_LEVEL, -1
        ) ?: -1

        val scale = batteryIntent?.getIntExtra(
            BatteryManager.EXTRA_SCALE, 100
        ) ?: 100

        val percentage = if (level >= 0 && scale > 0) {
            level * 100 / scale
        } else {
            -1
        }

        binding.phoneHealthText.text =
            if (percentage >= 0) "Battery level: $percentage%"
            else "Battery information unavailable."
    }

    private fun updateInternetStatus() {
        val manager = getSystemService(Context.CONNECTIVITY_SERVICE)
                as ConnectivityManager

        val network = manager.activeNetwork
        val capabilities = manager.getNetworkCapabilities(network)

        val connection = when {
            capabilities == null -> "No active internet connection"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ->
                "Connected through Wi-Fi"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ->
                "Connected through mobile data"
            else -> "Connected to a network"
        }

        binding.internetText.text = connection
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
