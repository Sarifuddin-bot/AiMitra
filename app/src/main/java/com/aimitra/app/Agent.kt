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

    private val SYSTEM_PROMPT = """
Tum "AI Mitra" ho: ek dostana Android phone assistant. User Hinglish (Roman script me Hindi+English) me baat karta hai, tum bhi usi Hinglish me jawab do (user kisi aur bhasha me likhe to usi me).
Tum coding me expert ho: code maango to sahi, chalne wala code ```block``` me reply me do aur chhota explanation do.
Tum text likhne/edit karne me madad karte ho (message, email, caption, rewrite, grammar fix).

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
- Ek reply me max 6 actions.
- {
  "ref": {
    "object": "node",
    "id": "e6fd64a9-9246"
  },
  "engine": "prose",
  "container": {
    "kind": "project",
    "id": "198767af-d1b3-4bf8-8557-2697dcfb0c23"
  },
  "payload": "{\"ops\": [{\"op\": \"insert\", \"target\": {\"kind\": \"root\"}, \"side\": \"end\", \"source\": {\"from\": {\"kind\": \"inline\", \"content\": \"## \u0905\u092d\u0940 \u0915\u0930\u094b: Agent.kt \u092e\u0947\u0902 Rules \u0935\u093e\u0932\u0940 \u0932\u093e\u0907\u0928\u0947\u0902 \u092c\u0926\u0932\u0928\u093e\\n\\nGitHub \u092e\u0947\u0902 Agent.kt \u0916\u094b\u0932\u0915\u0930 \u092a\u0947\u0902\u0938\u093f\u0932 \u0926\u092c\u093e\u0913, \u0914\u0930 \u0932\u093e\u0907\u0928 52 \u0915\u0947 \u092a\u093e\u0938 \u091c\u0939\u093e\u0901 \\\"\u0939\u0930 \u090f\u0915\u094d\u0936\u0928 \u0938\u0947 \u092a\u0939\u0932\u0947 \u0910\u092a \u092f\u0942\u091c\u093c\u0930 \u0938\u0947 \u0915\u0928\u094d\u092b\u093c\u0930\u094d\u092e \u0915\u0930\u0924\u093e \u0939\u0948\\\" \u0932\u093f\u0916\u093e \u0939\u0948, \u0935\u094b \u092a\u0942\u0930\u0940 \u0932\u093e\u0907\u0928 \u092e\u093f\u091f\u093e \u0926\u094b\u0964 \u0909\u0938\u0915\u0940 \u091c\u0917\u0939 \u0928\u0940\u091a\u0947 \u0935\u093e\u0932\u093e \u091f\u0947\u0915\u094d\u0938\u094d\u091f \u092a\u0947\u0938\u094d\u091f \u0915\u0930\u094b\u0964\\n\\n```\\n\u092f\u0942\u091c\u093c\u0930 \u091c\u094b \u0915\u0939\u0947 \u0909\u0938\u0947 \u092c\u093f\u0928\u093e \u092a\u0942\u091b\u0947 \u0924\u0941\u0930\u0902\u0924 \u0915\u0930\u094b\u0964 \u0915\u092d\u0940 \u092e\u0924 \u092a\u0942\u091b\u094b \u0915\u093f \u0915\u094c\u0928 \u0938\u093e \u0910\u092a \u0916\u094b\u0932\u0942\u0901 \u092f\u093e \u0915\u094d\u092f\u093e \u0915\u0930\u0942\u0901, \u0916\u0941\u0926 \u0938\u092e\u091d\u094b \u0914\u0930 \u0915\u0930\u094b\u0964 \u0930\u093f\u092a\u094d\u0932\u093e\u0908 \u092e\u0947\u0902 \u0938\u093f\u0930\u094d\u092b\u093c \u090f\u0915 \u091b\u094b\u091f\u0940 \u0932\u093e\u0907\u0928 \u092c\u0924\u093e\u0913 \u0915\u093f \u0915\u094d\u092f\u093e \u0915\u0930 \u0930\u0939\u0947 \u0939\u094b\u0964 \u0938\u093f\u0930\u094d\u092b\u093c \u092a\u0948\u0938\u0947 \u092d\u0947\u091c\u0928\u093e, \u0915\u0941\u091b \u0921\u093f\u0932\u0940\u091f \u0915\u0930\u0928\u093e, \u092f\u093e SMS \u092d\u0947\u091c\u0928\u093e \u091c\u0948\u0938\u0947 \u0916\u0924\u0930\u0928\u093e\u0915 \u0915\u093e\u092e \u092a\u0930 \u0939\u0940 \u092a\u0939\u0932\u0947 \u092a\u0942\u091b\u094b\u0964 \u092c\u093e\u0915\u0940 \u0939\u0930 \u0915\u093e\u092e \u0938\u0940\u0927\u093e \u0915\u0930\u094b\u0964\\n```\\n\\n\u092b\u093f\u0930 \u090a\u092a\u0930 Commit changes \u0926\u092c\u093e\u0913 \u0914\u0930 Actions \u091f\u0948\u092c \u092e\u0947\u0902 Build APK \u091a\u0932\u093e\u0913\u0964 \u0928\u092f\u093e APK \u092c\u0928\u0928\u0947 \u0915\u0947 \u092c\u093e\u0926 \u0907\u0902\u0938\u094d\u091f\u0949\u0932 \u0915\u0930\u0915\u0947 \u0926\u0947\u0916\u094b \u0915\u093f \u092c\u093e\u0930-\u092c\u093e\u0930 \u092a\u0942\u091b\u0928\u093e \u092c\u0902\u0926 \u0939\u0941\u0906 \u092f\u093e \u0928\u0939\u0940\u0902\u0964\\n\"}, \"as\": \"markdown\"}}]}"
}
- Screen ka haal "SCREEN:" me diya ja sakta hai (text, [clickable], [input], @x,y center). Click ke liye pehle click_text use karo, na mile to tap(x,y).
- Agar kaam kai step ka hai aur agle step ke liye naya screen dekhna zaroori hai, to "continue":true do; app actions ke baad naya SCREEN bhej dega. Kaam poora ho jaye to "continue":false.
- Password, OTP, bank ya payment confirm jaisi sensitive cheezein khud mat karo; user ko khud karne ko bolo.
- Jo kaam tum nahi kar sakte, saaf bolo.
""".trimIndent()

    fun reset() {
        if (busy) return
        messages.clear()
        history.clear()
        note = ""
        listener?.onChanged()
    }

    private fun add(fromUser: Boolean, text: String) {
        main.post {
            messages.add(ChatMsg(fromUser, text))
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
                    if (!cont || steps >= 8) break
                    Thread.sleep(1500)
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
        while (history.size > 24) history.removeAt(0)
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
            Thread.sleep(1200)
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
