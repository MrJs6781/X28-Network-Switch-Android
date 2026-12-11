package app.x28switch

import android.net.Network
import android.util.Base64
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.Proxy
import java.net.SocketTimeoutException
import java.net.URL
import java.security.MessageDigest
import java.util.UUID

enum class Op(val label: String, val code: String?) {
    MCI("همراه اول", "43211"),
    IRANCELL("ایرانسل", "43235"),
    RIGHTEL("رایتل", "43220"),
    AUTO("خودکار", null),
}

data class OpState(val mode: Int, val op: String, val radio: String, val raw: String) {
    val name: String
        get() = when {
            op.isEmpty() -> "ثبت شبکه تأیید نشد"
            op == "43211" || op.contains("MCI", true) -> "همراه اول"
            op == "43235" || op.contains("Irancell", true) -> "ایرانسل"
            op == "43220" || op.contains("Rightel", true) -> "رایتل"
            else -> op
        }

    fun matches(t: Op) =
        if (t == Op.AUTO) mode == 0 && op.isNotEmpty()
        else mode == 1 && (op == t.code || name == t.label)

    companion object {
        private val rx = Regex("""\+COPS:\s*(\d+)(?:\s*,\s*\d+\s*,\s*['" ]?([^'",\r\n]+)['"]?(?:\s*,\s*(\d+))?)?""")
        fun parse(raw: String): OpState {
            val m = rx.find(raw) ?: error("پاسخ وضعیت شبکه قابل تشخیص نبود.")
            return OpState(m.groupValues[1].toInt(), m.groupValues[2].trim(), m.groupValues[3], raw)
        }
    }
}

/** پروتکل بر اساس فریمور ZLT X28 نسخه ۱.۵.۰ (مطابق ابزار ویندوزی KingMatrix1989). */
class X28Client(base: String, private val net: Network?) {
    private val root = base.trimEnd('/')
    private val url = URL("$root/cgi-bin/http.cgi")
    private var session = ""
    private var token = ""
    var authed = false
        private set

    private fun req(cmd: Int, method: String, extra: Map<String, Any> = emptyMap(), timeoutMs: Int = 12000): JSONObject {
        val body = JSONObject().put("cmd", cmd).put("method", method).put("sessionId", session).put("language", "EN")
        if (method == "POST" && token.isNotEmpty()) body.put("token", token)
        extra.forEach { (k, v) -> body.put(k, v) }
        val c = (net?.openConnection(url) ?: url.openConnection(Proxy.NO_PROXY)) as HttpURLConnection
        c.requestMethod = "POST"
        c.instanceFollowRedirects = false
        c.connectTimeout = 8000
        c.readTimeout = timeoutMs
        c.doOutput = true
        c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
        c.setRequestProperty("Referer", "$root/index.html")
        c.setRequestProperty("X-Requested-With", "XMLHttpRequest")
        c.setRequestProperty("Connection", "close")
        val text = try {
            c.outputStream.use { it.write(body.toString().toByteArray()) }
            if (c.responseCode !in 200..299) error("پاسخ HTTP مودم: ${c.responseCode}")
            c.inputStream.bufferedReader().use { it.readText() }
        } catch (e: SocketTimeoutException) {
            error("مودم پاسخ نداد؛ ممکن است دستور اعمال شده باشد.")
        } finally {
            c.disconnect()
        }
        if (text.length > 1_000_000) error("پاسخ مودم بیش از حد بزرگ است.")
        val r = try { JSONObject(text) } catch (e: Exception) { error("پاسخ مودم JSON معتبر نیست.") }
        val msg = r.optString("message")
        if (msg == "NO_AUTH" || msg == "LOGIN_TIMEOUT") { authed = false; error("نشست منقضی شده؛ دوباره متصل شوید.") }
        if (r.optString("login_fail") == "fail" || r.optString("login_fail2") == "fail")
            error("ورود رد شد یا موقتاً قفل است. تلاش مجدد خودکار انجام نشد.")
        if (!r.optString("success").equals("true", true) || r.optString("cmd") != cmd.toString())
            error("مودم دستور را نپذیرفت.")
        return r
    }

    private fun sha256(s: String) =
        MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }

    fun connect(user: String, pass: String) {
        authed = false; session = ""; token = ""
        val ch = req(232, "GET")
        val lt = ch.optString("netx_login_time").toIntOrNull()
        if (ch.optString("buffer") == "0" && lt != null && lt in 0..179)
            error("ورود موقتاً قفل است. ${180 - lt} ثانیه صبر کنید.")
        val sid = UUID.randomUUID().toString().replace("-", "") + UUID.randomUUID().toString().replace("-", "")
        session = sid
        val r = req(100, "POST", mapOf(
            "sessionId" to sid, "username" to user,
            "passwd" to sha256(ch.optString("token") + pass),
            "isAutoUpgrade" to "0", "subcmd" to 0,
        ))
        session = r.optString("sessionId")
        if (session.isEmpty()) error("مودم شناسه نشست نداد.")
        authed = true
    }

    private fun at(cmd: String, selection: Boolean = false): String {
        token = req(233, "GET").optString("token")
        val b64 = Base64.encodeToString(cmd.toByteArray(Charsets.US_ASCII), Base64.NO_WRAP)
        val raw = req(270, "POST", mapOf("atInfo" to b64), if (selection) 100_000 else 12_000).optString("flag")
        if (Regex("(?im)^\\s*(?:ERROR|\\+CME ERROR|\\+CMS ERROR)").containsMatchIn(raw))
            error("ماژول رادیویی دستور را رد کرد.\nدستور: $cmd\nپاسخ: ${raw.trim()}")
        return raw
    }

    fun state() = OpState.parse(at("AT+COPS?"))

    fun select(op: Op) {
        val cmd = if (op == Op.AUTO) "AT+COPS=0" else "AT+COPS=1,2,\"${op.code}\""
        val raw = at(cmd, selection = true)
        if (!Regex("(?im)^\\s*OK\\s*$").containsMatchIn(raw)) error("تأیید OK از مودم دریافت نشد.")
    }
}
