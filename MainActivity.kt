package com.example.jarvis

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.RecognitionListener
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var answer: TextView
    private lateinit var question: EditText
    private lateinit var status: TextView
    private var tts: TextToSpeech? = null
    private val worker = Executors.newSingleThreadExecutor()
    private val prefs by lazy { getSharedPreferences("jarvis", MODE_PRIVATE) }
    private val speechRequest = 41
    private var wakeMode = false
    private var waitingForCommand = false
    private var recognizer: SpeechRecognizer? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        answer = findViewById(R.id.answer)
        question = findViewById(R.id.question)
        status = findViewById(R.id.status)
        tts = TextToSpeech(this, this)

        findViewById<Button>(R.id.ask).setOnClickListener { handleCommand(question.text.toString().trim()) }
        findViewById<Button>(R.id.mic).setOnClickListener { startListening() }
        findViewById<Button>(R.id.settings).setOnClickListener { configureApi() }
        findViewById<Button>(R.id.apps).setOnClickListener { showAppChooserOrSearch() }
        findViewById<Button>(R.id.wake).setOnClickListener {
            if (wakeMode) stopWakeMode() else startWakeMode()
        }
    }

    override fun onInit(result: Int) {
        if (result == TextToSpeech.SUCCESS) {
            tts?.language = Locale("ur", "PK")
            // Select the deepest available installed voice; actual voice availability depends on the device/TTS engine.
            val voices = tts?.voices?.filter { it.locale.language == "ur" || it.locale.language == "en" }.orEmpty()
            val preferred = voices.firstOrNull { it.name.contains("male", true) || it.name.contains("deep", true) }
            if (preferred != null) tts?.voice = preferred
            tts?.setPitch(0.82f)
            tts?.setSpeechRate(0.92f)
        }
    }

    // Wake phrase detection works while JARVIS is open in the foreground.
    // Android may suspend microphone access in the background; this is not an always-on hotword service.
    private fun startWakeMode() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) { toast("Speech Recognition دستیاب نہیں۔"); return }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 7); return
        }
        wakeMode = true
        waitingForCommand = false
        findViewById<Button>(R.id.wake).text = "STOP JARVIS LISTENING"
        status.text = "LISTENING FOR ‘JARVIS’ • APP OPEN رکھیں"
        startWakeRecognition()
    }

    private fun stopWakeMode() {
        wakeMode = false
        waitingForCommand = false
        mainHandler.removeCallbacksAndMessages(null)
        try { recognizer?.cancel(); recognizer?.destroy() } catch (_: Exception) {}
        recognizer = null
        findViewById<Button>(R.id.wake).text = "SAY ‘JARVIS’ TO ACTIVATE"
        status.text = "ONLINE • READY"
    }

    private fun startWakeRecognition() {
        if (!wakeMode || isFinishing) return
        try {
            recognizer?.destroy()
            recognizer = SpeechRecognizer.createSpeechRecognizer(this)
            recognizer?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onError(error: Int) { if (wakeMode) mainHandler.postDelayed({ startWakeRecognition() }, 700) }
                override fun onResults(results: Bundle?) {
                    val heard = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    val normalized = heard.lowercase(Locale.ROOT)
                    if (wakeMode) {
                        val wakeIndex = normalized.indexOf("jarvis")
                        val urduWake = normalized.contains("جاروس") || normalized.contains("جارویس")
                        if (waitingForCommand) {
                            waitingForCommand = false
                            if (heard.isNotBlank()) { question.setText(heard); handleCommand(heard) }
                            status.text = "LISTENING FOR ‘JARVIS’"
                        } else if (wakeIndex >= 0 || urduWake) {
                            val command = if (wakeIndex >= 0) heard.substring(wakeIndex + 6).trim() else ""
                            if (command.isNotBlank()) { question.setText(command); handleCommand(command) }
                            else {
                                waitingForCommand = true
                                status.text = "YES, SIR. حکم دیں…"
                                speak("جی سر، حکم دیجیے")
                            }
                        }
                        mainHandler.postDelayed({ startWakeRecognition() }, 500)
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ur-PK")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ur-PK")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            recognizer?.startListening(intent)
        } catch (_: Exception) {
            if (wakeMode) mainHandler.postDelayed({ startWakeRecognition() }, 1200)
        }
    }

    private fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            toast("اس فون پر Speech Recognition دستیاب نہیں ہے۔")
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 7)
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ur-PK")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ur-PK")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "JARVIS سے بات کریں")
        }
        try { startActivityForResult(intent, speechRequest) } catch (_: Exception) { toast("مائیکروفون شروع نہیں ہو سکا۔") }
    }

    @Deprecated("Android callback")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == speechRequest && resultCode == RESULT_OK) {
            val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            question.setText(spoken)
            handleCommand(spoken)
        }
    }

    private fun handleCommand(raw: String) {
        if (raw.isBlank()) return
        val text = raw.trim()
        val lower = text.lowercase(Locale.ROOT)
        when {
            lower.contains("وقت") || lower.contains("time") -> {
                val now = java.text.SimpleDateFormat("hh:mm a", Locale("ur", "PK")).format(java.util.Date())
                answer.text = "اب وقت ہے $now"; speak("اب وقت ہے $now"); return
            }
            lower.contains("settings") || lower.contains("سیٹنگ") -> {
                startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)); return
            }
            lower.contains("call ") || lower.contains("کال ") -> {
                val number = text.substringAfter("call", text.substringAfter("کال", "")).trim()
                if (number.isNotBlank()) startActivity(Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:" + number)))
                else startActivity(Intent(Intent.ACTION_DIAL))
                return
            }
            lower.startsWith("google ") || lower.startsWith("گوگل ") || lower.contains("گوگل پر سرچ") -> {
                val query = text.removePrefix("google ").removePrefix("Google ").replace("گوگل پر سرچ کرو", "").trim().ifBlank { text }
                startActivity(Intent(Intent.ACTION_WEB_SEARCH).putExtra("query", query)); return
            }
            lower.startsWith("open ") || lower.startsWith("کھولو ") || lower.startsWith("اوپن ") -> {
                val appName = text.substringAfter(' ').trim()
                if (openApp(appName)) return
            }
        }
        val key = prefs.getString("api_key", "").orEmpty()
        val endpoint = prefs.getString("endpoint", "https://api.openai.com/v1/chat/completions").orEmpty()
        val model = prefs.getString("model", "gpt-4o-mini").orEmpty()
        if (key.isBlank()) {
            answer.text = "پہلے SETUP میں اپنی API key، endpoint اور model درج کریں۔\n\nآپ کا سوال: $text"
            speak("پہلے اپنی API key سیٹ کریں۔")
            return
        }
        status.text = "THINKING…"
        worker.execute {
            try {
                val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"; connectTimeout = 20000; readTimeout = 60000
                    doOutput = true
                    setRequestProperty("Authorization", "Bearer $key")
                    setRequestProperty("Content-Type", "application/json")
                }
                val body = JSONObject().put("model", model).put("messages", JSONArray()
                    .put(JSONObject().put("role", "system").put("content", "آپ JARVIS ہیں، ایک ذہین، شائستہ اور مددگار اردو وائس اسسٹنٹ۔ ہر جواب قدرتی اردو میں دیں۔ صارف رومن اردو یا انگریزی میں بات کرے تب بھی اردو میں جواب دیں۔ مختصر اور واضح رہیں۔"))
                    .put(JSONObject().put("role", "user").put("content", text)))
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
                val response = stream.bufferedReader().use { it.readText() }
                if (conn.responseCode !in 200..299) throw Exception(JSONObject(response).optString("error", response))
                val reply = JSONObject(response).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
                runOnUiThread { answer.text = reply; status.text = "ONLINE • READY"; speak(reply) }
                conn.disconnect()
            } catch (e: Exception) {
                runOnUiThread { status.text = "CONNECTION ERROR"; answer.text = "API سے رابطہ نہیں ہو سکا: ${e.message}\nEndpoint، API key اور model چیک کریں۔" }
            }
        }
    }

    private fun configureApi() {
        val box = android.widget.LinearLayout(this).apply { orientation = android.widget.LinearLayout.VERTICAL; setPadding(32, 8, 32, 0) }
        val endpoint = EditText(this).apply { hint = "API endpoint"; setText(prefs.getString("endpoint", "https://api.openai.com/v1/chat/completions")) }
        val model = EditText(this).apply { hint = "Model (مثلاً gpt-4o-mini)"; setText(prefs.getString("model", "gpt-4o-mini")) }
        val key = EditText(this).apply { hint = "API key"; inputType = 129; setText(prefs.getString("api_key", "")) }
        box.addView(endpoint); box.addView(model); box.addView(key)
        android.app.AlertDialog.Builder(this).setTitle("JARVIS API Setup").setView(box)
            .setPositiveButton("SAVE") { _, _ ->
                prefs.edit().putString("endpoint", endpoint.text.toString().trim()).putString("model", model.text.toString().trim()).putString("api_key", key.text.toString().trim()).apply()
                toast("API settings اس ڈیوائس پر محفوظ ہو گئیں۔")
            }.setNegativeButton("CANCEL", null).show()
    }

    private fun openApp(name: String): Boolean {
        val pm = packageManager
        val apps = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        val match = apps.firstOrNull { it.loadLabel(pm).toString().contains(name, true) }
        val launch = match?.activityInfo?.let { pm.getLaunchIntentForPackage(it.packageName) }
        if (launch != null) { startActivity(launch); return true }
        toast("یہ ایپ نہیں ملی۔ ایپ کا نام انگریزی میں بول کر دیکھیں۔")
        return false
    }

    private fun showAppChooserOrSearch() {
        val apps = packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .sortedBy { it.loadLabel(packageManager).toString().lowercase() }
        val labels = apps.map { it.loadLabel(packageManager).toString() }.toTypedArray()
        android.app.AlertDialog.Builder(this).setTitle("اپنی ایپ منتخب کریں")
            .setItems(labels) { _, which ->
                val pkg = apps[which].activityInfo.packageName
                packageManager.getLaunchIntentForPackage(pkg)?.let { startActivity(it) }
            }.setNeutralButton("Google Search") { _, _ ->
                val q = EditText(this).apply { hint = "کیا سرچ کرنا ہے؟" }
                android.app.AlertDialog.Builder(this).setTitle("Google Search").setView(q)
                    .setPositiveButton("SEARCH") { _, _ -> startActivity(Intent(Intent.ACTION_WEB_SEARCH).putExtra("query", q.text.toString())) }
                    .setNegativeButton("CANCEL", null).show()
            }.setNegativeButton("CLOSE", null).show()
    }

    private fun speak(text: String) { tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis_reply") }
    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    override fun onDestroy() { stopWakeMode(); tts?.shutdown(); worker.shutdown(); super.onDestroy() }
}
