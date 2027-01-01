package com.jarvis.ai

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private lateinit var statusText: TextView
    private lateinit var conversationText: TextView
    private lateinit var commandInput: EditText
    private var ttsReady = false

    private val background = Color.rgb(8, 15, 27)
    private val panel = Color.rgb(17, 29, 47)
    private val cyan = Color.rgb(60, 210, 235)
    private val white = Color.rgb(235, 245, 250)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = background
        window.navigationBarColor = background
        textToSpeech = TextToSpeech(this, this)
        buildInterface()
        setupSpeechRecognition()
    }

    private fun buildInterface() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 30, 22, 22)
            setBackgroundColor(this@MainActivity.background)
        }

        val heading = TextView(this).apply {
            text = "J.A.R.V.I.S"
            textSize = 30f
            setTextColor(cyan)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        root.addView(heading, match(WRAP))

        val subtitle = TextView(this).apply {
            text = "PERSONAL AI ASSISTANT  •  SYSTEM ONLINE"
            textSize = 10f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 24)
        }
        root.addView(subtitle, match(WRAP))

        val orb = TextView(this).apply {
            text = "◉"
            textSize = 76f
            setTextColor(cyan)
            gravity = Gravity.CENTER
            background = rounded(panel, 100)
            setPadding(24, 16, 24, 16)
        }
        val orbHolder = LinearLayout(this).apply { gravity = Gravity.CENTER }
        orbHolder.addView(orb)
        root.addView(orbHolder, match(WRAP))

        statusText = TextView(this).apply {
            text = "Ready when you are, Sir."
            textSize = 15f
            setTextColor(white)
            gravity = Gravity.CENTER
            setPadding(0, 18, 0, 18)
        }
        root.addView(statusText, match(WRAP))

        val micButton = Button(this).apply {
            text = "TAP TO SPEAK"
            setTextColor(Color.BLACK)
            setBackgroundColor(cyan)
            setOnClickListener { startListening() }
        }
        root.addView(micButton, match(WRAP))

        commandInput = EditText(this).apply {
            hint = "Or type a command..."
            setHintTextColor(Color.LTGRAY)
            setTextColor(white)
            textSize = 15f
            setSingleLine(true)
            setPadding(14, 12, 14, 12)
            background = rounded(panel, 12)
        }
        val inputParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 18 }
        root.addView(commandInput, inputParams)

        val runButton = Button(this).apply {
            text = "RUN COMMAND"
            setOnClickListener {
                val command = commandInput.text.toString().trim()
                if (command.isNotEmpty()) {
                    commandInput.text.clear()
                    handleCommand(command)
                }
            }
        }
        root.addView(runButton, match(WRAP))

        val logTitle = TextView(this).apply {
            text = "ACTIVITY LOG"
            textSize = 11f
            setTextColor(cyan)
            setPadding(0, 20, 0, 8)
        }
        root.addView(logTitle, match(WRAP))

        conversationText = TextView(this).apply {
            text = "JARVIS: Systems initialized.\n"
            textSize = 13f
            setTextColor(white)
            setPadding(14, 14, 14, 14)
            background = rounded(panel, 12)
        }
        val scroll = ScrollView(this).apply { addView(conversationText) }
        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        setContentView(root)
    }

    private fun setupSpeechRecognition() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            statusText.text = "Speech recognition is not available on this device."
            return
        }
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { statusText.text = "Listening..." }
            override fun onBeginningOfSpeech() { statusText.text = "I'm listening, Sir." }
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { statusText.text = "Processing..." }
            override fun onError(error: Int) {
                statusText.text = "I couldn't catch that. Please try again."
            }
            override fun onResults(results: Bundle?) {
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (spoken.isNullOrBlank()) statusText.text = "I didn't hear a command."
                else handleCommand(spoken)
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
    }

    private fun startListening() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQUEST_AUDIO)
            return
        }
        val recognizer = speechRecognizer ?: run {
            statusText.text = "Speech recognition is unavailable."
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to JARVIS")
        }
        try {
            recognizer.startListening(intent)
            statusText.text = "Starting microphone..."
        } catch (_: Exception) {
            statusText.text = "Couldn't start the microphone. Please try again."
        }
    }

    private fun handleCommand(raw: String) {
        val command = raw.trim()
        val lower = command.lowercase(Locale.ROOT)
        addLog("YOU: " + command)
        when {
            lower == "hello" || lower == "hi" || lower.contains("hey jarvis") ->
                respond("Hello, Sir. How can I help?")
            lower.contains("what time") || lower == "time" -> {
                val time = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
                respond("The time is " + time + ", Sir.")
            }
            lower.contains("what date") || lower.contains("today's date") || lower == "date" -> {
                val date = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date())
                respond("Today is " + date + ", Sir.")
            }
            lower.startsWith("open ") -> openRequestedApp(lower.removePrefix("open ").trim())
            lower.startsWith("search ") || lower.startsWith("google ") -> {
                val query = command.substringAfter(' ').trim()
                if (query.isNotBlank()) {
                    respond("Searching the web for " + query + ".")
                    openUrl("https://www.google.com/search?q=" + Uri.encode(query))
                } else respond("What should I search for, Sir?")
            }
            lower == "help" || lower.contains("what can you do") ->
                respond("I can open Chrome, YouTube, Settings and Calculator, search the web, and tell you the time or date. More AI features will be added in future versions.")
            else -> respond("I heard: " + command + ". I can handle app, web search, time and date commands so far. My full AI connection has not been added yet.")
        }
    }

    private fun openRequestedApp(name: String) {
        when {
            name.contains("chrome") || name.contains("browser") -> {
                val launch = packageManager.getLaunchIntentForPackage("com.android.chrome")
                if (launch != null) {
                    respond("Opening Chrome, Sir.")
                    startActivity(launch)
                } else {
                    respond("Chrome isn't available. Opening the web instead.")
                    openUrl("https://www.google.com")
                }
            }
            name.contains("youtube") -> launchPackage("com.google.android.youtube", "YouTube")
            name.contains("calculator") -> launchPackage("com.google.android.calculator", "Calculator")
            name.contains("setting") -> {
                respond("Opening Settings, Sir.")
                startActivity(Intent(android.provider.Settings.ACTION_SETTINGS))
            }
            else -> respond("I don't know how to open " + name + " yet. Try Chrome, YouTube, Settings or Calculator.")
        }
    }

    private fun launchPackage(packageName: String, label: String) {
        val launch = packageManager.getLaunchIntentForPackage(packageName)
        if (launch == null) respond(label + " isn't available on this device.")
        else {
            respond("Opening " + label + ", Sir.")
            startActivity(launch)
        }
    }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            respond("I couldn't open the browser.")
        }
    }

    private fun respond(message: String) {
        statusText.text = message
        addLog("JARVIS: " + message)
        if (ttsReady) textToSpeech?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "jarvis-response")
    }

    private fun addLog(line: String) {
        conversationText.append(line + "\n\n")
    }

    override fun onInit(status: Int) {
        ttsReady = status == TextToSpeech.SUCCESS
        if (ttsReady) textToSpeech?.language = Locale.getDefault()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_AUDIO) {
            if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) startListening()
            else statusText.text = "Microphone permission is needed for voice commands."
        }
    }

    override fun onDestroy() {
        speechRecognizer?.destroy()
        speechRecognizer = null
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        super.onDestroy()
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius.toFloat()
    }

    private fun match(height: Int) = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT, height
    )

    companion object {
        private const val REQUEST_AUDIO = 100
        private const val WRAP = LinearLayout.LayoutParams.WRAP_CONTENT
    }
}
