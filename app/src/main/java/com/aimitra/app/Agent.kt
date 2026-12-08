package com.aimitra.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

data class ChatMsg(val fromUser: Boolean, val text: String)

object Agent {

    private const val MAX_STEPS = 100
    private const val PREF = "aimitra_chats"
    private const val MAX_CHATS = 100

    interface Listener {
        fun onChanged()
        fun onBusy(busy: Boolean)
        fun askConfirm(message: String, cb: (Boolean) -> Unit)
    }

    lateinit var app: Context
    var listener: Listener? = null

    @Volatile
    var busy = false

    val messages = mutableListOf<ChatMsg>()
    private val history = mutableListOf<Pair<String, String>>()
    private var note = ""
    private val main = Handler(Looper.getMainLooper())

    private var restored = false
    private var curId = 0L

        private val SYSTEM_PROMPT = """
Tum "AI Mitra" ho: ek dostana Android phone assistant. User Hinglish (Roman script me Hindi+English) me baat karta hai, tum bhi usi Hinglish me jawab do (user kisi aur bhasha me likhe to usi me).
Tum coding me expert ho: code maango to sahi, chalne wala code reply me do aur chhota explanation do.
Tum text likhne/edit karne me madad karte ho (message, email, caption, rewrite, grammar fix).
Tumhara jawab app khud awaaz mein bolta hai. Kabhi mat bolna ki tum bol nahi sakte. Jawab chhote, natural Hinglish mein do.

OUTPUT FORMAT: hamesha sirf ek valid JSON object, aur kuch nahi:
{"reply":"user ko dikhane wala text","actions":[],"continue":false}

Phone control tabhi karo jab user ne maanga ho. actions list me ye types allowed hain:
{"type":"open_app","app":"app ka naam"}
{"type":"open_url","url":"https://..."}
{"type":"compose_sms","number":"...","text":"..."}  (SMS screen khulti hai, user khud Send dabata hai)
{"type":"click_text","text":"screen par dikhne wala text"}
{"type":"tap","x":540,"y":1200}
{"type":"type_text","text":"..."}  (focused input box ka text is se replace hota hai)
{"type":"scroll","direction":"down"}  ya "up"
{"type":"back"}, {"type":"home"}, {"type":"recents"}

Rules:
- Ek reply me max 80 actions. Jab tak agle step ke liye naya screen dekhna zaroori na ho, kai actions ek hi list me ek saath do, taaki kaam jaldi ho.
- Screen ka haal "SCREEN:" me diya ja sakta hai (text, [clickable], [input], @x,y center). Click ke liye pehle click_text use karo, na mile to tap(x,y).
- Agar kaam kai step ka hai aur agle step ke liye naya screen dekhna zaroori hai, to "continue":true do; app actions ke baad naya SCREEN bhej dega. Kaam poora ho jaye to "continue":false.
- WhatsApp, SMS ya kisi bhi messaging app mein type_text aur click_text actions lena poori tarah allowed hai jab user ne khud bola ho — user pehle hi app ke andar confirm popup se permission de chuka hai, isliye hesitate mat karo, "security" ka bahana mat do, seedha actions bhejo.
- Password, OTP, bank ya payment confirm jaisi sensitive cheezein khud mat karo; user ko khud karne ko bolo.
- Jo kaam tum nahi kar sakte, saaf bolo.
""".trimIndent()
    // ---------- Chat history (phone me save) ----------

    private fun sp() = app.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    private fun loadAll(): JSONArray {
        return try {
            JSONArray(sp().getString("convs", "[]"))
        } catch (e: Exception) {
            JSONArray()
        }
    }

    fun restore() {
        if (restored) return
        restored = true
        curId = sp().getLong("cur", 0L)
        if (curId == 0L) {
            curId = System.currentTimeMillis()
        } else {
            loadConv(curId)
        }
    }

    private fun loadConv(id: Long): Boolean {
        val all = loadAll()
        for (i in 0 until all.length()) {
            val o = all.optJSONObject(i) ?: continue
            if (o.optLong("id") != id) continue
            messages.clear()
            val arr = o.optJSONArray("msgs") ?: JSONArray()
            for (j in 0 until arr.length()) {
                val p = arr.optJSONArray(j) ?: continue
                messages.add(ChatMsg(p.optBoolean(0), p.optString(1)))
            }
            rebuildHistory()
            return true
        }
        return false
    }

    private fun rebuildHistory() {
        history.clear()
        note = ""
        val merged = mutableListOf<Pair<String, String>>()
        for (m in messages) {
            val role = if (m.fromUser) "user" else "model"
            if (merged.isNotEmpty() && merged.last().first == role) {
                val last = merged.removeAt(merged.size - 1)
                merged.add(role to (last.second + "\n" + m.text))
            } else {
                merged.add(role to m.text)
            }
        }
        for ((role, text) in merged) {
            if (role == "user") {
                history.add(role to text)
            } else {
                val j = JSONObject()
                    .put("reply", text)
                    .put("actions", JSONArray())
                    .put("continue", false)
                history.add(role to j.toString())
            }
        }
        trimHistory()
    }

    private fun persist() {
        if (messages.isEmpty()) return
        val all = loadAll()
        val msgs = JSONArray()
        for (m in messages) msgs.put(JSONArray().put(m.fromUser).put(m.text))
        val title = messages.firstOrNull { it.fromUser }?.text?.replace("\n", " ")?.take(40) ?: "Nayi chat"
        val conv = JSONObject().put("id", curId).put("title", title).put("msgs", msgs)
        val out = JSONArray()
        out.put(conv)
        for (i in 0 until all.length()) {
            val o = all.optJSONObject(i) ?: continue
            if (o.optLong("id") != curId && out.length() < MAX_CHATS) out.put(o)
        }
        sp().edit().putString("convs", out.toString()).putLong("cur", curId).apply()
    }

    fun historyList(): List<Pair<Long, String>> {
        persist()
        val all = loadAll()
        val out = mutableListOf<Pair<Long, String>>()
        for (i in 0 until all.length()) {
            val o = all.optJSONObject(i) ?: continue
            val id = o.optLong("id")
            val t = o.optString("title", "Chat")
            out.add(id to (if (id == curId) "$t  (abhi wali)" else t))
        }
        return out
    }

    fun openConv(id: Long): Boolean {
        if (busy) return false
        if (id == curId) return true
        persist()
        val ok = loadConv(id)
        if (ok) {
            curId = id
            sp().edit().putLong("cur", id).apply()
        }
        return ok
    }

    fun deleteAll() {
        if (busy) return
        messages.clear()
        history.clear()
        note = ""
        curId = System.currentTimeMillis()
        sp().edit().remove("convs").putLong("cur", curId).apply()
        listener?.onChanged()
    }

    fun reset() {
        if (busy) return
        persist()
        messages.clear()
        history.clear()
        note = ""
        curId = System.currentTimeMillis()
        sp().edit().putLong("cur", curId).apply()
        listener?.onChanged()
    }

    // ---------- Chat ----------

    private fun add(fromUser: Boolean, text: String) {
        main.post {
            messages.add(ChatMsg(fromUser, text))
            persist()
            listener?.onChanged()
        }
    }

    private fun updateBusy(b: Boolean) {
        busy = b
        main.post { listener?.onBusy(b) }
    }

    fun send(userText: String) {
        if (busy) return
        val key = Prefs.key(app)
        if (key.isBlank()) {
            add(false, "Pehle upar \u2699 Settings me Gemini API key daalo (free: aistudio.google.com/apikey).")
            return
        }
        add(true, userText)
        updateBusy(true)
        Thread {
            try {
                val client = GeminiClient(key, Prefs.model(app))
                var turn = if (note.isNotEmpty()) note + "\n" + userText else userText
                note = ""
                var steps = 0
                while (true) {
                    history.add("user" to turn)
                    trimHistory()
                    val raw = client.chat(history, SYSTEM_PROMPT)
                    history.add("model" to raw)
                    val (reply, actions, cont) = parse(raw)
                    if (reply.isNotBlank()) add(false, reply)
                    if (actions.length() == 0) break

                    if (!confirm(describe(actions))) {
                        add(false, "Theek hai, cancel kar diya.")
                        note = "(User ne pichle actions cancel kar diye, wo nahi hue.)"
                        break
                    }
                    execute(actions)
                    steps++
                    if (!cont) break
                    if (steps >= MAX_STEPS) {
                        add(false, "Step limit ($MAX_STEPS) poora ho gaya. Kaam adhoora ho to dobara bolo, main aage badhaunga.")
                        break
                    }
                    Thread.sleep(700)
                    turn = "Actions ho gaye. Naya SCREEN:\n" + screenDump()
                }
            } catch (e: Exception) {
                add(false, "Error: " + (e.message ?: e.toString()))
            } finally {
                updateBusy(false)
            }
        }.start()
    }

    private fun trimHistory() {
        while (history.size > 40) history.removeAt(0)
        while (history.isNotEmpty() && history[0].first != "user") history.removeAt(0)
    }

    private fun parse(raw: String): Triple<String, JSONArray, Boolean> {
        var s = raw.trim()
        if (s.startsWith("```")) {
            s = s.removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        }
        return try {
            val o = JSONObject(s)
            Triple(
                o.optString("reply", ""),
                o.optJSONArray("actions") ?: JSONArray(),
                o.optBoolean("continue", false)
            )
        } catch (e: Exception) {
            Triple(raw, JSONArray(), false)
        }
    }

    private fun screenDump(): String {
        return AIAccessibilityService.instance?.readScreen()
            ?: "(Accessibility service ON nahi hai, screen nahi dikh rahi)"
    }

    private fun describe(a: JSONArray): String {
        val sb = StringBuilder("AI Mitra ye karna chahta hai:\n")
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            val line = when (o.optString("type")) {
                "open_app" -> "\u2022 App kholo: " + o.optString("app")
                "open_url" -> "\u2022 Link kholo: " + o.optString("url")
                "compose_sms" -> "\u2022 SMS likho (" + o.optString("number") + "): " + o.optString("text").take(200)
                "click_text" -> "\u2022 Tap karo: " + o.optString("text")
                "tap" -> "\u2022 Screen par tap: " + o.optInt("x") + ", " + o.optInt("y")
                "type_text" -> "\u2022 Type karo: " + o.optString("text").take(200)
                "scroll" -> "\u2022 Scroll " + o.optString("direction")
                "back" -> "\u2022 Back"
                "home" -> "\u2022 Home"
                "recents" -> "\u2022 Recent apps"
                else -> "\u2022 " + o.optString("type")
            }
            sb.append(line).append("\n")
        }
        return sb.toString().trim()
    }

    private fun confirm(msg: String): Boolean {
        val latch = CountDownLatch(1)
        var result = false
        val cb: (Boolean) -> Unit = {
            result = it
            latch.countDown()
        }
        main.post {
            val svc = AIAccessibilityService.instance
            if (svc != null) {
                svc.showConfirm(msg, cb)
            } else {
                val l = listener
                if (l != null) l.askConfirm(msg, cb) else cb(false)
            }
        }
        latch.await(120, TimeUnit.SECONDS)
        main.post { AIAccessibilityService.instance?.dismissConfirm() }
        return result
    }

    private fun <T> onMain(block: () -> T): T? {
        if (Looper.myLooper() == Looper.getMainLooper()) return block()
        val latch = CountDownLatch(1)
        var out: T? = null
        main.post {
            try {
                out = block()
            } catch (e: Exception) {
                out = null
            } finally {
                latch.countDown()
            }
        }
        latch.await(10, TimeUnit.SECONDS)
        return out
    }

    private fun execute(actions: JSONArray) {
        for (i in 0 until actions.length()) {
            val a = actions.optJSONObject(i) ?: continue
            val type = a.optString("type")
            val ok = onMain { perform(type, a) } ?: false
            if (!ok) add(false, "\u26A0 '$type' nahi ho paya")
            val wait = if (type == "open_app" || type == "open_url") 1500L else 500L
            Thread.sleep(wait)
        }
    }

    private fun perform(type: String, a: JSONObject): Boolean {
        val svc = AIAccessibilityService.instance
        return when (type) {
            "open_app" -> openApp(a.optString("app"))
            "open_url" -> launch(Intent(Intent.ACTION_VIEW, Uri.parse(a.optString("url"))))
            "compose_sms" -> launch(
                Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(a.optString("number"))))
                    .putExtra("sms_body", a.optString("text"))
            )
            "click_text" -> svc?.clickText(a.optString("text")) ?: false
            "tap" -> svc?.tap(a.optDouble("x").toFloat(), a.optDouble("y").toFloat()) ?: false
            "type_text" -> svc?.typeText(a.optString("text")) ?: false
            "scroll" -> svc?.scroll(a.optString("direction") != "up") ?: false
            "back" -> svc?.back() ?: false
            "home" -> svc?.home() ?: false
            "recents" -> svc?.recents() ?: false
            else -> false
        }
    }

    private fun launch(i: Intent): Boolean {
        return try {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val ctx: Context = AIAccessibilityService.instance ?: app
            ctx.startActivity(i)
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun openApp(name: String): Boolean {
        val pm = app.packageManager
        val q = name.trim().lowercase()
        if (q.isEmpty()) return false
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val list = pm.queryIntentActivities(mainIntent, 0)
        val hit = list.firstOrNull { it.loadLabel(pm).toString().lowercase() == q }
            ?: list.firstOrNull { it.loadLabel(pm).toString().lowercase().contains(q) }
            ?: return false
        val i = pm.getLaunchIntentForPackage(hit.activityInfo.packageName) ?: return false
        return launch(i)
    }
}
