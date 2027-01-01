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
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.inputmethod.EditorInfo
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
    private lateinit var conversationScroll: ScrollView
    private var ttsReady = false

    private val background = Color.rgb(8, 15, 27)
    private val panel = Color.rgb(17, 29, 47)
    private val cyan = Color.rgb(60, 210, 235)
    private val white = Color.rgb(235, 245, 250)
    private val prefs by lazy { getSharedPreferences("jarvis_local_memory", MODE_PRIVATE) }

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
            setPadding(22, 24, 22, 18)
            setBackgroundColor(background)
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
            text = "PERSONAL ASSISTANT  •  LOCAL PROTOTYPE"
            textSize = 10f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 7, 0, 20)
        }
        root.addView(subtitle, match(WRAP))

        val orb = TextView(this).apply {
            text = "◉"
            textSize = 68f
            setTextColor(cyan)
            gravity = Gravity.CENTER
            background = rounded(panel, 100)
            setPadding(22, 12, 22, 12)
        }
        root.addView(LinearLayout(this).apply {
            gravity = Gravity.CENTER
            addView(orb)
        }, match(WRAP))

        statusText = TextView(this).apply {
            text = "Ready when you are, Sir."
            textSize = 15f
            setTextColor(white)
            gravity = Gravity.CENTER
            setPadding(0, 15, 0, 15)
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
            singleLine = true
            imeOptions = EditorInfo.IME_ACTION_SEND
            setPadding(14, 12, 14, 12)
            background = rounded(panel, 12)
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_SEND) {
                    submitTypedCommand()
                    true
                } else false
            }
        }
        val inputParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 14 }
        root.addView(commandInput, inputParams)

        val runButton = Button(this).apply {
            text = "RUN COMMAND"
            setOnClickListener { submitTypedCommand() }
        }
        root.addView(runButton, match(WRAP))

        val logHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val logTitle = TextView(this).apply {
            text = "CONVERSATION MEMORY"
            textSize = 11f
            setTextColor(cyan)
            setPadding(0, 17, 0, 8)
        }
        logHeader.addView(logTitle, LinearLayout.LayoutParams(0, WRAP, 1f))
        val clearButton = Button(this).apply {
            text = "CLEAR"
            textSize = 10f
            setOnClickListener {
                prefs.edit().remove("history").apply()
                conversationText.text = "JARVIS: Local conversation history cleared.\\n"
                saveHistory()
                respond("Conversation history cleared, Sir.")
            }
        }
        logHeader.addView(clearButton, LinearLayout.LayoutParams(WRAP, WRAP))
        root.addView(logHeader, match(WRAP))

        conversationText = TextView(this).apply {
            text = prefs.getString("history", "JARVIS: Systems initialized.\\n\\n")
            textSize = 13f
            setTextColor(white)
            setPadding(14, 14, 14, 14)
            background = rounded(panel, 12)
        }
        conversationScroll = ScrollView(this).apply { addView(conversationText) }
        root.addView(conversationScroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        setContentView(root)
        conversationScroll.post { conversationScroll.fullScroll(ScrollView.FOCUS_DOWN) }
    }

    private fun submitTypedCommand() {
        val command = commandInput.text.toString().trim()
        if (command.isNotEmpty()) {
            commandInput.text.clear()
            handleCommand(command)
        }
    }

    private fun setupSpeechRecognition() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            statusText.text = "Speech recognition is unavailable. You can type commands."
            return
        }
        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { statusText.text = "Listening..." }
            override fun onBeginningOfSpeech() { statusText.text = "I'm listening, Sir." }
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { statusText.text = "Processing..." }
            override fun onError(error: Int) {
                statusText.text = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                        "I didn't catch that. Please try again or type your command."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                        "Microphone permission is required."
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                        "The microphone is busy. Please try again in a moment."
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        "Speech service connection problem. Check your internet."
                    else -> "Speech recognition stopped. Tap the microphone to retry."
                }
            }
            override fun onResults(results: Bundle?) {
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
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
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            statusText.text = "No speech recognition service is installed. You can type instead."
            return
        }
        if (speechRecognizer == null) setupSpeechRecognition()
        val recognizer = speechRecognizer ?: return
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, Locale.getDefault().toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to JARVIS")
        }
        try {
            recognizer.startListening(intent)
            statusText.text = "Starting microphone..."
        } catch (_: Exception) {
            statusText.text = "Couldn't start the microphone. Tap again to retry."
            setupSpeechRecognition()
        }
    }

    private fun handleCommand(raw: String) {
        val command = raw.trim()
        if (command.isBlank()) return
        val lower = command.lowercase(Locale.ROOT)
        addLog("YOU: $command")
        when {
            lower == "hello" || lower == "hi" || lower.contains("hey jarvis") ->
                respond("Hello, Sir. I'm ready.")
            lower.contains("what time") || lower == "time" ->
                respond("The time is " + SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date()) + ", Sir.")
            lower.contains("what date") || lower.contains("today's date") || lower == "date" ->
                respond("Today is " + SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date()) + ", Sir.")
            lower.startsWith("remember ") -> remember(command.substringAfter("remember ", "").trim())
            lower.contains("what do you remember") || lower.contains("show my memories") ->
                showMemories()
            lower == "clear memory" || lower == "forget my notes" ->
                clearMemories()
            lower.startsWith("open ") -> openRequestedApp(lower.removePrefix("open ").trim())
            lower.startsWith("search ") || lower.startsWith("google ") ->
                searchWeb(command.substringAfter(' ').trim())
            lower == "help" || lower.contains("what can you do") -> showHelp()
            else -> respond("I heard: $command. I can help with app launching, web searches, time, date and saved notes. An online AI brain is not connected yet.")
        }
    }

    private fun remember(note: String) {
        if (note.isBlank()) {
            respond("What would you like me to remember, Sir?")
            return
        }
        val old = prefs.getString("notes", "").orEmpty()
        val updated = (old.lines().filter { it.isNotBlank() } + note).takeLast(30)
        prefs.edit().putString("notes", updated.joinToString("\\n")).apply()
        respond("I'll keep that note on this device, Sir.")
    }

    private fun showMemories() {
        val notes = prefs.getString("notes", "").orEmpty()
        if (notes.isBlank()) respond("I don't have any saved notes yet, Sir.")
        else respond("Here are your saved notes: " + notes.lines().joinToString(". "))
    }

    private fun clearMemories() {
        prefs.edit().remove("notes").apply()
        respond("Your saved notes have been cleared, Sir.")
    }

    private fun searchWeb(query: String) {
        if (query.isBlank()) {
            respond("What should I search for, Sir?")
            return
        }
        respond("Searching the web for $query.")
        openUrl("https://www.google.com/search?q=" + Uri.encode(query))
    }

    private fun showHelp() {
        respond("You can say: open YouTube, open Chrome, open Settings, search for space news, what time is it, remember my homework is due Friday, or what do you remember. More features can be added later.")
    }

    private fun openRequestedApp(name: String) {
        when {
            name.contains("chrome") || name.contains("browser") ->
                launchPackage("com.android.chrome", "Chrome", "https://www.google.com")
            name.contains("youtube") ->
                launchPackage("com.google.android.youtube", "YouTube", null)
            name.contains("calculator") ->
                launchPackage("com.google.android.calculator", "Calculator", null)
            name.contains("setting") -> {
                respond("Opening Settings, Sir.")
                startActivity(Intent(Settings.ACTION_SETTINGS))
            }
            name.contains("maps") ->
                launchPackage("com.google.android.apps.maps", "Google Maps", "https://maps.google.com")
            name.contains("gmail") ->
                launchPackage("com.google.android.gm", "Gmail", "https://mail.google.com")
            else -> respond("I can't find a shortcut for $name yet. Try Chrome, YouTube, Maps, Gmail, Calculator or Settings.")
        }
    }

    private fun launchPackage(packageName: String, label: String, fallbackUrl: String?) {
        val launch = packageManager.getLaunchIntentForPackage(packageName)
        if (launch == null) {
            if (fallbackUrl != null) {
                respond("$label isn't installed. Opening its website instead.")
                openUrl(fallbackUrl)
            } else respond("$label isn't available on this device.")
        } else {
            respond("Opening $label, Sir.")
            try { startActivity(launch) } catch (_: Exception) { respond("I couldn't open $label.") }
        }
    }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            respond("I couldn't open a browser on this device.")
        }
    }

    private fun respond(message: String) {
        statusText.text = message
        addLog("JARVIS: $message")
        if (ttsReady) textToSpeech?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "jarvis-response")
    }

    private fun addLog(line: String) {
        conversationText.append("$line\\n\\n")
        saveHistory()
        conversationScroll.post { conversationScroll.fullScroll(ScrollView.FOCUS_DOWN) }
    }

    private fun saveHistory() {
        val history = conversationText.text.toString().takeLast(MAX_HISTORY_CHARS)
        prefs.edit().putString("history", history).apply()
    }

    override fun onInit(status: Int) {
        ttsReady = status == TextToSpeech.SUCCESS
        if (ttsReady) {
            val result = textToSpeech?.setLanguage(Locale.getDefault())
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                statusText.text = "Voice output language isn't installed. Text commands still work."
            }
        }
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
        speechRecognizer?.cancel()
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
        private const val MAX_HISTORY_CHARS = 12000
        private const val WRAP = LinearLayout.LayoutParams.WRAP_CONTENT
    }
}
