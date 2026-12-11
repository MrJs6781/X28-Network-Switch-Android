package app.x28switch

import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val vazir = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
)

private fun Typography.vazir() = Typography(
    displayLarge.copy(fontFamily = vazir), displayMedium.copy(fontFamily = vazir), displaySmall.copy(fontFamily = vazir),
    headlineLarge.copy(fontFamily = vazir), headlineMedium.copy(fontFamily = vazir), headlineSmall.copy(fontFamily = vazir),
    titleLarge.copy(fontFamily = vazir), titleMedium.copy(fontFamily = vazir), titleSmall.copy(fontFamily = vazir),
    bodyLarge.copy(fontFamily = vazir), bodyMedium.copy(fontFamily = vazir), bodySmall.copy(fontFamily = vazir),
    labelLarge.copy(fontFamily = vazir), labelMedium.copy(fontFamily = vazir), labelSmall.copy(fontFamily = vazir),
)

private val lightColors = lightColorScheme(
    primary = Color(0xFF0F766E), onPrimary = Color.White,
    primaryContainer = Color(0xFFCCF3EE), onPrimaryContainer = Color(0xFF00201D),
    background = Color(0xFFF3F8F8), surface = Color(0xFFF3F8F8),
    surfaceVariant = Color(0xFFDDE8E7), onSurfaceVariant = Color(0xFF3F4948),
)
private val darkColors = darkColorScheme(
    primary = Color(0xFF2DD4BF), onPrimary = Color(0xFF003731),
    primaryContainer = Color(0xFF0B3D38), onPrimaryContainer = Color(0xFFB4F0E8),
    background = Color(0xFF0B1514), surface = Color(0xFF0B1514),
    surfaceVariant = Color(0xFF1A2B2A), onSurfaceVariant = Color(0xFFB7C9C7),
)

private val accent = mapOf(
    Op.MCI to Color(0xFF2563EB), Op.IRANCELL to Color(0xFFF59E0B),
    Op.RIGHTEL to Color(0xFF9333EA), Op.AUTO to Color(0xFF10B981),
)

private val privateHttp = Regex("""^http://(10\.\d+\.\d+\.\d+|192\.168\.\d+\.\d+|172\.(1[6-9]|2\d|3[01])\.\d+\.\d+)/?$""")

/** اتصال را به وای‌فای می‌بندد تا با فعال بودن دیتای سیم‌کارت هم مودم پیدا شود. */
@Suppress("DEPRECATION")
private fun wifi(ctx: Context): Network? {
    val cm = ctx.getSystemService(ConnectivityManager::class.java)
    return cm.allNetworks.firstOrNull {
        cm.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("x28", MODE_PRIVATE)
        setContent { App(prefs) }
    }
}

@Composable
private fun App(prefs: SharedPreferences) {
    var theme by remember { mutableIntStateOf(prefs.getInt("theme", 0)) } // 0 سیستم، 1 روشن، 2 تیره
    val dark = when (theme) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
    MaterialTheme(
        colorScheme = if (dark) darkColors else lightColors,
        typography = Typography().vazir(),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Screen(prefs, theme) { theme = it; prefs.edit().putInt("theme", it).apply() }
            }
        }
    }
}

@Composable
private fun Screen(prefs: SharedPreferences, theme: Int, setTheme: (Int) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var address by remember { mutableStateOf(prefs.getString("address", "http://192.168.70.1")!!) }
    var user by remember { mutableStateOf(prefs.getString("user", "admin")!!) }
    var pass by remember { mutableStateOf("") }
    var client by remember { mutableStateOf<X28Client?>(null) }
    var state by remember { mutableStateOf<OpState?>(null) }
    var msg by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val ltr = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr)

    fun run(block: suspend () -> Unit) {
        scope.launch {
            busy = true
            try { withContext(Dispatchers.IO) { block() } }
            catch (e: Exception) { msg = e.message ?: e.toString() }
            finally { busy = false }
        }
    }

    fun connect() = run {
        if (!privateHttp.matches(address.trim())) error("آدرس باید http و IP خصوصی باشد (مثل http://192.168.70.1).")
        val net = wifi(ctx)
        if (net == null) msg = "وای‌فای پیدا نشد؛ تلاش با شبکه پیش‌فرض..."
        val c = X28Client(address.trim(), net)
        msg = "در حال ورود..."
        c.connect(user.trim(), pass)
        prefs.edit().putString("address", address.trim()).putString("user", user.trim()).apply()
        client = c
        state = c.state()
        msg = "اتصال برقرار شد."
    }

    fun refresh() = run { state = client!!.state(); msg = "وضعیت به‌روز شد." }

    fun switchTo(op: Op) = run {
        val c = client!!
        if (c.state().matches(op)) { msg = "${op.label} از قبل فعال است؛ دستوری ارسال نشد."; return@run }
        msg = "در حال ارسال دستور..."
        c.select(op)
        val end = System.currentTimeMillis() + 75_000
        var fails = 0
        repeat(12) {
            if (System.currentTimeMillis() >= end) return@repeat
            msg = "منتظر ثبت شبکه ${op.label}..."
            delay(5000)
            try {
                val s = c.state(); state = s; fails = 0
                if (s.matches(op)) { msg = "شبکه روی ${op.label} تنظیم شد."; return@run }
            } catch (e: Exception) {
                if (!c.authed || ++fails >= 2) throw e
            }
        }
        msg = "دستور ارسال شد ولی تأیید نهایی دریافت نشد. وضعیت را بررسی کنید."
    }

    val cardShape = RoundedCornerShape(20.dp)
    val cardColors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // سربرگ گرادیانی
        Box(
            Modifier.fillMaxWidth()
                .background(
                    Brush.linearGradient(listOf(Color(0xFF0F766E), Color(0xFF0EA5E9))),
                    RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp),
                )
                .padding(start = 20.dp, end = 12.dp, top = 28.dp, bottom = 28.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("تغییر اپراتور X28", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color.White)
                    TextButton(onClick = { setTheme((theme + 1) % 3) }) {
                        Text(listOf("تم: خودکار", "تم: روشن", "تم: تیره")[theme], color = Color.White)
                    }
                }
                Text("مدیریت ساده‌ی شبکه‌ی مودم از روی گوشی", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium)
            }
        }

        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Card(shape = cardShape, colors = cardColors) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(address, { address = it }, Modifier.fillMaxWidth(), label = { Text("آدرس مودم") },
                        textStyle = ltr, singleLine = true, shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
                    OutlinedTextField(user, { user = it }, Modifier.fillMaxWidth(), label = { Text("نام کاربری") },
                        textStyle = ltr, singleLine = true, shape = RoundedCornerShape(14.dp))
                    OutlinedTextField(pass, { pass = it }, Modifier.fillMaxWidth(), label = { Text("رمز عبور") },
                        textStyle = ltr, singleLine = true, shape = RoundedCornerShape(14.dp),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                    Button(
                        onClick = { connect() }, Modifier.fillMaxWidth().height(50.dp),
                        enabled = !busy, shape = RoundedCornerShape(14.dp),
                    ) { Text("اتصال و بررسی", fontWeight = FontWeight.Bold) }
                }
            }

            state?.let { s ->
                Card(
                    shape = cardShape,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("شبکه فعلی", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f))
                        Text(s.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(
                            if (s.mode == 0) "حالت: خودکار" else "حالت: دستی",
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            s.raw.trim(),
                            style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr),
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                        )
                    }
                }

                Text("انتخاب اپراتور", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                for (row in Op.entries.chunked(2)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (op in row) {
                            val active = s.matches(op)
                            val c = accent.getValue(op)
                            Card(
                                onClick = { switchTo(op) },
                                modifier = Modifier.weight(1f).height(84.dp),
                                enabled = !busy,
                                shape = cardShape,
                                colors = CardDefaults.cardColors(
                                    containerColor = if (active) c.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                ),
                                border = if (active) BorderStroke(2.dp, c) else null,
                            ) {
                                Column(
                                    Modifier.fillMaxSize().padding(12.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Box(Modifier.size(12.dp).background(c, CircleShape))
                                        Text(op.label, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                    }
                                    if (active) Text("فعال", style = MaterialTheme.typography.labelMedium, color = c)
                                }
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = { refresh() }, Modifier.fillMaxWidth(),
                    enabled = !busy, shape = RoundedCornerShape(14.dp),
                ) { Text("به‌روزرسانی وضعیت") }
            }

            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth().height(6.dp), strokeCap = androidx.compose.ui.graphics.StrokeCap.Round)
            if (msg.isNotEmpty()) {
                Card(shape = RoundedCornerShape(16.dp), colors = cardColors) {
                    Text(msg, Modifier.padding(14.dp).fillMaxWidth())
                }
            }
            Text(
                "هشدار: تغییر اپراتور ممکن است اینترنت را موقتاً قطع کند. ارتباط با مودم HTTP ساده است؛ فقط در شبکه مطمئن استفاده کنید. رایتل روی اتصال واقعی تست نشده است.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
