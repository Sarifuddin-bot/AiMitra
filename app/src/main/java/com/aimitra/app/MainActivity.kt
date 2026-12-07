Container:
  Kind: project
  Create:
    Name: MainActivity.kt - AI Mitra (voice toggle ke saath)
    Doc:
      Markdown: # MainActivity.kt (poori file)
        │ 
        │ GitHub me MainActivity.kt kholo, pencil dabao, purana sab select karke mita do, aur neeche ka poora code paste karo. Phir Commit changes dabao.
        │ 
        │ Badlav: upar bar me 🔊/🔇 button aaya hai. 🔊 ON ho to har reply bolega (type kiya ho ya mic se), 🔇 pe chup rahega.
        │ 
        │ ```kotlin
        │ package com.aimitra.app
        │ 
        │ import android.Manifest
        │ import android.app.Activity
        │ import android.app.AlertDialog
        │ import android.content.Intent
        │ import android.content.pm.PackageManager
        │ import android.graphics.Color
        │ import android.graphics.Typeface
        │ import android.graphics.drawable.GradientDrawable
        │ import android.os.Bundle
        │ import android.provider.Settings
        │ import android.text.InputType
        │ import android.view.Gravity
        │ import android.view.View
        │ import android.view.ViewGroup
        │ import android.widget.Button
        │ import android.widget.EditText
        │ import android.widget.LinearLayout
        │ import android.widget.ScrollView
        │ import android.widget.TextView
        │ import android.widget.Toast
        │ 
        │ class MainActivity : Activity(), Agent.Listener {
        │ 
        │     private lateinit var list: LinearLayout
        │     private lateinit var scroll: ScrollView
        │     private lateinit var input: EditText
        │     private lateinit var sendBtn: Button
        │     private lateinit var micBtn: Button
        │     private lateinit var status: TextView
        │     private lateinit var voice: VoiceHelper
        │ 
        │     private var spokenMode = false
        │     private var lastCount = 0
        │     private var voiceOn = true
        │     private lateinit var speakBtn: Button
        │ 
        │     override fun onCreate(savedInstanceState: Bundle?) {
        │         super.onCreate(savedInstanceState)
        │         Agent.app = applicationContext
        │         Agent.listener = this
        │         voice = VoiceHelper(
        │             this,
        │             onText = { text ->
        │                 if (!Agent.busy) {
        │                     spokenMode = true
        │                     Agent.send(text)
        │                 }
        │             },
        │             onProblem = { msg ->
        │                 Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        │             },
        │             onListening = { on ->
        │                 micBtn.text = if (on) "\uD83D\uDD34" else "\uD83C\uDFA4"
        │             }
        │         )
        │         buildUi()
        │         lastCount = Agent.messages.size
        │         render()
        │         if (Prefs.key(this).isBlank()) showSettings()
        │     }
        │ 
        │     override fun onResume() {
        │         super.onResume()
        │         Agent.listener = this
        │         val on = AIAccessibilityService.instance != null
        │         status.text = if (on) "\uD83D\uDFE2 Phone control ON"
        │         else "\uD83D\uDD34 Phone control OFF \u2014 yahan tap karke Accessibility me AI Mitra ON karo"
        │         status.setTextColor(Color.parseColor(if (on) "#1B7F3B" else "#B3261E"))
        │         onBusy(Agent.busy)
        │         render()
        │     }
        │ 
        │     override fun onPause() {
        │         voice.stopSpeaking()
        │         super.onPause()
        │     }
        │ 
        │     override fun onDestroy() {
        │         if (Agent.listener === this) Agent.listener = null
        │         voice.release()
        │         super.onDestroy()
        │     }
        │ 
        │     private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
        │ 
        │     private fun buildUi() {
        │         val root = LinearLayout(this).apply {
        │             orientation = LinearLayout.VERTICAL
        │             setBackgroundColor(Color.parseColor("#F5F5FA"))
        │             fitsSystemWindows = true
        │         }
        │ 
        │         val bar = LinearLayout(this).apply {
        │             orientation = LinearLayout.HORIZONTAL
        │             gravity = Gravity.CENTER_VERTICAL
        │             setPadding(dp(16), dp(8), dp(8), dp(8))
        │         }
        │         val title = TextView(this).apply {
        │             text = "\u2728 AI Mitra"
        │             textSize = 20f
        │             setTypeface(null, Typeface.BOLD)
        │             setTextColor(Color.parseColor("#2B2B3A"))
        │         }
        │         bar.addView(title, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        │         speakBtn = Button(this).apply {
        │             text = "\uD83D\uDD0A"
        │             setOnClickListener {
        │                 voiceOn = !voiceOn
        │                 text = if (voiceOn) "\uD83D\uDD0A" else "\uD83D\uDD07"
        │                 if (!voiceOn) voice.stopSpeaking()
        │             }
        │         }
        │         val newBtn = Button(this).apply {
        │             text = "Naya"
        │             setOnClickListener { Agent.reset() }
        │         }
        │         val setBtn = Button(this).apply {
        │             text = "\u2699"
        │             setOnClickListener { showSettings() }
        │         }
        │         bar.addView(speakBtn)
        │         bar.addView(newBtn)
        │         bar.addView(setBtn)
        │         root.addView(bar)
        │ 
        │         status = TextView(this).apply {
        │             textSize = 13f
        │             setPadding(dp(16), dp(6), dp(16), dp(6))
        │             setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        │         }
        │         root.addView(status)
        │ 
        │         scroll = ScrollView(this)
        │         list = LinearLayout(this).apply {
        │             orientation = LinearLayout.VERTICAL
        │             setPadding(dp(12), dp(8), dp(12), dp(8))
        │         }
        │         scroll.addView(list)
        │         root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        │ 
        │         val row = LinearLayout(this).apply {
        │             orientation = LinearLayout.HORIZONTAL
        │             gravity = Gravity.CENTER_VERTICAL
        │             setPadding(dp(8), dp(4), dp(8), dp(8))
        │         }
        │         input = EditText(this).apply {
        │             hint = "Kuch bhi poocho ya bolo..."
        │             maxLines = 4
        │             inputType = InputType.TYPE_CLASS_TEXT or
        │                 InputType.TYPE_TEXT_FLAG_MULTI_LINE or
        │                 InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        │         }
        │         row.addView(input, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        │ 
        │         micBtn = Button(this).apply {
        │             text = "\uD83C\uDFA4"
        │             setOnClickListener { onMicClicked() }
        │         }
        │         row.addView(micBtn)
        │ 
        │         sendBtn = Button(this).apply {
        │             text = "Bhejo"
        │             setOnClickListener { doSend() }
        │         }
        │         row.addView(sendBtn)
        │         root.addView(row)
        │ 
        │         setContentView(root)
        │     }
        │ 
        │     private fun onMicClicked() {
        │         if (Agent.busy) return
        │         if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
        │             requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 101)
        │             return
        │         }
        │         voice.startListening()
        │     }
        │ 
        │     override fun onRequestPermissionsResult(
        │         requestCode: Int,
        │         permissions: Array<out String>,
        │         grantResults: IntArray
        │     ) {
        │         super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        │         if (requestCode == 101) {
        │             if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
        │                 voice.startListening()
        │             } else {
        │                 Toast.makeText(this, "Mic ki ijazat chahiye", Toast.LENGTH_SHORT).show()
        │             }
        │         }
        │     }
        │ 
        │     private fun doSend() {
        │         val t = input.text.toString().trim()
        │         if (t.isEmpty() || Agent.busy) return
        │         input.setText("")
        │         spokenMode = false
        │         voice.stopSpeaking()
        │         Agent.send(t)
        │     }
        │ 
        │     private fun render() {
        │         list.removeAllViews()
        │         if (Agent.messages.isEmpty()) {
        │             addBubble(
        │                 ChatMsg(
        │                     false,
        │                     "Namaste! Main AI Mitra hoon. Hinglish me baat karo, coding poocho, text likhwao/edit karwao, ya bolo \"YouTube kholo\". " +
        │                         "Phone control ke liye upar wale status par tap karke Accessibility ON karo."
        │                 )
        │             )
        │         }
        │         for (m in Agent.messages.toList()) addBubble(m)
        │         scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
        │     }
        │ 
        │     private fun addBubble(m: ChatMsg) {
        │         val tv = TextView(this).apply {
        │             text = m.text
        │             textSize = 15f
        │             setTextIsSelectable(true)
        │             setTextColor(if (m.fromUser) Color.WHITE else Color.parseColor("#1F1F2E"))
        │             setPadding(dp(12), dp(8), dp(12), dp(8))
        │             background = GradientDrawable().apply {
        │                 cornerRadius = dp(16).toFloat()
        │                 setColor(Color.parseColor(if (m.fromUser) "#6C4CF1" else "#FFFFFF"))
        │             }
        │         }
        │         val lp = LinearLayout.LayoutParams(
        │             ViewGroup.LayoutParams.WRAP_CONTENT,
        │             ViewGroup.LayoutParams.WRAP_CONTENT
        │         )
        │         lp.gravity = if (m.fromUser) Gravity.END else Gravity.START
        │         lp.setMargins(
        │             if (m.fromUser) dp(48) else 0,
        │             dp(4),
        │             if (m.fromUser) 0 else dp(48),
        │             dp(4)
        │         )
        │         list.addView(tv, lp)
        │     }
        │ 
        │     private fun showSettings() {
        │         val box = LinearLayout(this).apply {
        │             orientation = LinearLayout.VERTICAL
        │             setPadding(dp(20), dp(8), dp(20), 0)
        │         }
        │         val hint = TextView(this).apply {
        │             text = "Free Gemini API key: aistudio.google.com/apikey se banao."
        │             textSize = 13f
        │         }
        │         val keyEt = EditText(this).apply {
        │             setHint("Gemini API key")
        │             setText(Prefs.key(this@MainActivity))
        │             inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        │             setSingleLine()
        │         }
        │         val modelEt = EditText(this).apply {
        │             setHint("Model (default gemini-2.5-flash)")
        │             setText(Prefs.model(this@MainActivity))
        │             setSingleLine()
        │         }
        │         box.addView(hint)
        │         box.addView(keyEt)
        │         box.addView(modelEt)
        │         AlertDialog.Builder(this)
        │             .setTitle("Settings")
        │             .setView(box)
        │             .setPositiveButton("Save") { _, _ ->
        │                 Prefs.save(this, keyEt.text.toString(), modelEt.text.toString())
        │             }
        │             .setNegativeButton("Band", null)
        │             .show()
        │     }
        │ 
        │     // Naya AI jawab aaye to (voice ON ho to) use bolkar sunata hai
        │     private fun speakNewReply() {
        │         val msgs = Agent.messages.toList()
        │         if (msgs.size < lastCount) lastCount = msgs.size
        │         if (msgs.size > lastCount) {
        │             lastCount = msgs.size
        │             val last = msgs.last()
        │             if (voiceOn && !last.fromUser) {
        │                 val clean = last.text
        │                     .replace("*", "")
        │                     .replace("#", "")
        │                     .replace("`", "")
        │                 voice.speak(clean)
        │             }
        │         }
        │     }
        │ 
        │     // ---- Agent.Listener ----
        │     override fun onChanged() {
        │         render()
        │         speakNewReply()
        │     }
        │ 
        │     override fun onBusy(busy: Boolean) {
        │         sendBtn.isEnabled = !busy
        │         micBtn.isEnabled = !busy
        │         sendBtn.text = if (busy) "\u2026" else "Bhejo"
        │     }
        │ 
        │     override fun askConfirm(message: String, cb: (Boolean) -> Unit) {
        │         AlertDialog.Builder(this)
        │             .setTitle("Confirm karein")
        │             .setMessage(message)
        │             .setCancelable(false)
        │             .setPositiveButton("Haan, karo") { _, _ -> cb(true) }
        │             .setNegativeButton("Nahi") { _, _ -> cb(false) }
        │             .show()
        │     }
        │ }
        │ ```
        │ 
        │ ## Agent.kt me ek line (alag se)
        │ 
        │ Agent.kt ke Rules prompt me ye line jod do, taaki Gemini "audio support nahi hai" na bole:
        │ 
        │ `Tumhara jawab app khud awaaz mein bolta hai. Kabhi mat bolna ki tum bol nahi sakte. Jawab chhote, natural Hinglish mein do.`
        │
