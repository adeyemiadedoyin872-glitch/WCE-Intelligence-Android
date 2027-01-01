package com.wce.intelligence

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

val Navy: Color get() = WceBackgroundColor
val Blue = Color(0xFF167DFF)
val Cyan = Color(0xFF20D9FF)
val Green = Color(0xFF00E58A)
val Red = Color(0xFFFF647A)
val Gold = Color(0xFFFFC52E)
val Glass: Color get() = WceGlassColor
val Muted: Color get() = WceSecondaryText

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(6, 18, 34)
        window.navigationBarColor = android.graphics.Color.rgb(6, 18, 34)
        setContent { WceApp() }
    }
}

@Composable
fun WceApp() {
    val context = LocalContext.current
    var darkTheme by remember { mutableStateOf(loadWceTheme(context)) }

    LaunchedEffect(darkTheme) {
        WceDarkTheme = darkTheme
        saveWceTheme(context, darkTheme)
    }
    SideEffect {
        (context as? android.app.Activity)?.window?.let { window ->
            val barColor = if (darkTheme) 0xFF061222.toInt() else 0xFFF1F6FC.toInt()
            window.statusBarColor = barColor
            window.navigationBarColor = barColor
            val flags = android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
                android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            window.decorView.systemUiVisibility =
                if (darkTheme) window.decorView.systemUiVisibility and flags.inv()
                else window.decorView.systemUiVisibility or flags
        }
    }

    var page by remember { mutableIntStateOf(0) }
    var strategy by remember { mutableIntStateOf(0) }
    var latestSignal by remember { mutableStateOf<WceSignalResult?>(null) }
    var market by remember { mutableIntStateOf(1) }
    var engineConnected by remember { mutableStateOf(false) }
    var engineChecking by remember { mutableStateOf(false) }
    var engineStatus by remember { mutableStateOf("Not connected") }
    val connectionScope = rememberCoroutineScope()


    val connectToEngine: () -> Unit = {
        if (!engineChecking) {
            engineChecking = true
            engineStatus = "Contacting local Termux server..."
            connectionScope.launch {
                val result = withContext(Dispatchers.IO) {
                    var connection: HttpURLConnection? = null
                    try {
                        connection = URL("http://127.0.0.1:8765/api/health")
                            .openConnection() as HttpURLConnection
                        connection.requestMethod = "GET"
                        connection.connectTimeout = 4000
                        connection.readTimeout = 4000
                        val code = connection.responseCode
                        val body = if (code in 200..299) {
                            connection.inputStream.bufferedReader().use { it.readText() }
                        } else ""
                        val json = JSONObject(body)
                        val valid = code == 200 &&
                            json.optString("service") == "WCE Intelligence" &&
                            json.optString("status") == "online"
                        Pair(valid, if (valid) "Local server responding" else "Unexpected server response")
                    } catch (e: Exception) {
                        Pair(false, "Cannot reach local Termux server")
                    } finally {
                        connection?.disconnect()
                    }
                }
                engineConnected = result.first
                engineStatus = result.second
                engineChecking = false
            }
        }
    }


    MaterialTheme(
        colorScheme = if (darkTheme) {
            darkColorScheme(background = Navy, surface = Glass, primary = Blue)
        } else {
            lightColorScheme(
                background = Navy,
                surface = Glass,
                primary = Blue,
                onBackground = WceTextColor,
                onSurface = WceTextColor
            )
        }
    ) {
        Scaffold(
            containerColor = Navy,
            bottomBar = {
                NavigationBar(
                    modifier = Modifier
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .shadow(30.dp, RoundedCornerShape(30.dp))
                        .clip(RoundedCornerShape(30.dp))
                        .border(
                            1.dp,
                            Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.48f),
                                    Cyan.copy(alpha = 0.34f),
                                    Blue.copy(alpha = 0.20f),
                                    Color.White.copy(alpha = 0.12f)
                                )
                            ),
                            RoundedCornerShape(30.dp)
                        )
                        .background(
                            Brush.linearGradient(
                                if (darkTheme) listOf(Color(0xD91B3B5A), Color(0xCC102943), Color(0xD91A3A59))
                                else listOf(Color(0xF7E4F0FF), Color(0xF0C9DDF2), Color(0xF7B7D2EC))
                            )
                        )
                        .border(
                            1.dp,
                            Brush.linearGradient(
                                listOf(
                                    if (darkTheme) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.95f),
                                    Blue.copy(alpha = if (darkTheme) 0.48f else 0.30f),
                                    if (darkTheme) Color.White.copy(alpha = 0.07f) else Color(0xFFB5D2EF)
                                )
                            ),
                            RoundedCornerShape(24.dp)
                        ),
                    containerColor = Color.Transparent,
                    contentColor = WceTextColor,
                    tonalElevation = 0.dp
                ) {
                    val items = listOf(
                        Triple("Home", Icons.Default.Home, 0),
                        Triple("Charts", Icons.Default.ShowChart, 1),
                        Triple("Analytics", Icons.Default.Analytics, 2),
                        Triple("Journal", Icons.Default.MenuBook, 3),
                        Triple("Settings", Icons.Default.Settings, 4)
                    )
                    items.forEach { item ->
                        NavigationBarItem(
                            selected = page == item.third,
                            onClick = { page = item.third },
                            icon = {
                                val iconScale by animateFloatAsState(
                                    targetValue = if (page == item.third) 1.35f else 1f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    ),
                                    label = "WCE navigation icon"
                                )
                                Icon(
                                    item.second,
                                    contentDescription = item.first,
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                                )
                            },
                            label = { Text(item.first, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = if (darkTheme) Cyan else Blue,
                                selectedTextColor = if (darkTheme) Cyan else Blue,
                                indicatorColor = Blue.copy(alpha = if (darkTheme) 0.48f else 0.28f),
                                unselectedIconColor = if (darkTheme) Color(0xFFB8D8F0) else Color(0xFF526B86),
                                unselectedTextColor = if (darkTheme) Color(0xFFB8D8F0) else Color(0xFF526B86)
                            )
                        )
                    }
                }
            }
        ) { padding ->
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Navy)
                    .padding(padding)
            ) {
                AnimatedContent(
                    targetState = page,
                    transitionSpec = {
                        (fadeIn() + slideInHorizontally(
                            initialOffsetX = { it / 14 },
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessLow
                            )
                        )) togetherWith
                        (fadeOut() + slideOutHorizontally(
                            targetOffsetX = { -it / 14 },
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessLow
                            )
                        ))
                    },
                    label = "WCE pages"
                ) { selected ->
                    when (selected) {
                        0 -> HomeScreen(
                            strategy, { strategy = it },
                            market, { market = it },
                            engineConnected, engineChecking, engineStatus, connectToEngine,
                            { latestSignal = it }
                        )
                        1 -> ChartScreen(latestSignal)
                        2 -> AnalyticsScreen()
                        3 -> JournalScreen()
                        else -> SettingsScreen(darkTheme, { darkTheme = it })
                    }
                }
            }
        }
    }
}


@Composable
fun SettingsScreen(darkTheme: Boolean, onThemeChange: (Boolean) -> Unit) {
    var security by remember { mutableStateOf(false) }

    if (security) {
        Column(Modifier.fillMaxSize()) {
            TextButton(onClick = { security = false }) {
                Icon(Icons.Default.ArrowBack, null)
                Text("Back to Settings")
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                PairingScreen()
            }
        }
    } else {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Cyan.copy(alpha = 0.13f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Settings, null, tint = Cyan, modifier = Modifier.size(23.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("WCE INTELLIGENCE", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                        Text("Settings", color = WceTextColor, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(Modifier.weight(1f))
                    Image(
                        painter = painterResource(R.drawable.wce_settings_robot),
                        contentDescription = "WCE Settings robot",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(58.dp)
                    )
                }
                Text("Personalize and manage your WCE experience.", color = Muted, fontSize = 12.sp)
            }

            item {
                LiquidGlassSurface {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Palette, null, tint = Blue, modifier = Modifier.size(21.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("APPEARANCE", color = WceTextColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("Choose your preferred app theme", color = Muted, fontSize = 11.sp)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (darkTheme) {
                            Button(onClick = { onThemeChange(true) }, Modifier.weight(1f).height(46.dp)) {
                                Icon(Icons.Default.DarkMode, null)
                                Text(" Dark")
                            }
                        } else {
                            OutlinedButton(onClick = { onThemeChange(true) }, Modifier.weight(1f).height(46.dp)) {
                                Icon(Icons.Default.DarkMode, null)
                                Text(" Dark")
                            }
                        }
                        if (!darkTheme) {
                            Button(onClick = { onThemeChange(false) }, Modifier.weight(1f).height(46.dp)) {
                                Icon(Icons.Default.LightMode, null)
                                Text(" Light")
                            }
                        } else {
                            OutlinedButton(onClick = { onThemeChange(false) }, Modifier.weight(1f).height(46.dp)) {
                                Icon(Icons.Default.LightMode, null)
                                Text(" Light")
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text("LIVE PREVIEW", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp)
                    Row(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(15.dp))
                            .background(if (darkTheme) Glass else Color(0xFFF4F8FD))
                            .border(1.dp, Blue.copy(alpha = 0.3f), RoundedCornerShape(15.dp))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("WCE Intelligence", color = if (darkTheme) Color.White else Color(0xFF142B43), fontWeight = FontWeight.Bold)
                            Text(if (darkTheme) "Dark liquid glass" else "Light liquid glass", color = if (darkTheme) Muted else Color(0xFF526A82), fontSize = 10.sp)
                        }
                        listOf(Blue, Green, Red, Cyan).forEach {
                            Box(Modifier.padding(start = 5.dp).size(11.dp).clip(CircleShape).background(it))
                        }
                    }
                    Text("Your selection applies throughout the app.", color = Muted, fontSize = 10.sp)
                }
            }

            item {
                LiquidGlassSurface {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(38.dp).clip(RoundedCornerShape(12.dp))
                                .background(Green.copy(alpha = 0.13f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Security, null, tint = Green)
                        }
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f)) {
                            Text("SECURITY & PAIRING", color = WceTextColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Encrypted connection to your Termux engine", color = Muted, fontSize = 10.sp)
                        }
                        Icon(Icons.Default.ChevronRight, null, tint = Muted)
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { security = true },
                        Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Lock, null)
                        Text("  Open Security Centre")
                    }
                }
            }

            item {
                LiquidGlassSurface {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Rule, null, tint = Cyan, modifier = Modifier.size(21.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("WCE TRADING RULES", color = WceTextColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("Discipline before every entry", color = Muted, fontSize = 11.sp)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    listOf(
                        "Maximum 4 trades in one day.",
                        "After 2 losses, stop. One optional third trade is allowed only when calm and the setup is highly valid; then stop.",
                        "Never trade without a valid setup or when emotionally unsettled.",
                        "After losses across 3 trading days, take one full day off."
                    ).forEachIndexed { index, rule ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 5.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text("${index + 1}.", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                            Text(rule, color = WceTextColor, fontSize = 11.sp, modifier = Modifier.padding(start = 9.dp).weight(1f))
                        }
                    }
                    Text("These are discipline reminders, not automated trading controls.", color = Muted, fontSize = 9.sp)
                }
            }

            item {
                AutoExecutionRiskSettingsCard()
            }

            item {
                LiquidGlassSurface {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Info, null, tint = Blue, modifier = Modifier.size(21.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("ABOUT WCE", color = WceTextColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.wce_master_logo),
                            contentDescription = "WCE Intelligence master logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(104.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("WCE Intelligence", color = WceTextColor, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Android application · Local Termux integration", color = Muted, fontSize = 11.sp)
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.09f))
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Application version", color = Muted, fontSize = 11.sp)
                        Spacer(Modifier.weight(1f))
                        Text("0.2.0", color = Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun HomeScreen(
    strategy: Int,
    onStrategy: (Int) -> Unit,
    market: Int,
    onMarket: (Int) -> Unit,
    engineConnected: Boolean,
    engineChecking: Boolean,
    engineStatus: String,
    onConnect: () -> Unit,
    onSignalResult: (WceSignalResult) -> Unit
) {
    val context = LocalContext.current
    val signalScope = rememberCoroutineScope()
    var asset by remember { mutableStateOf("EUR/USD OTC") }
    var expiry by remember { mutableIntStateOf(1) }
    var generating by remember { mutableStateOf(false) }
    var signalResult by remember { mutableStateOf<WceSignalResult?>(null) }
    var signalError by remember { mutableStateOf("") }
    var performanceRecords by remember { mutableStateOf<List<WcePerformanceRecord>>(emptyList()) }
    var refreshingPerformance by remember { mutableStateOf(false) }
    var scanning by remember { mutableStateOf(false) }
    var scanResult by remember { mutableStateOf<WceScanResult?>(null) }
    var scanError by remember { mutableStateOf("") }

    val liveAssets = listOf(
        "EUR/USD", "GBP/USD", "AUD/USD", "AUD/CAD", "EUR/GBP",
        "EUR/AUD", "GBP/JPY", "AUD/JPY", "EUR/JPY", "EUR/CAD",
        "USD/JPY", "USD/CAD", "USD/CHF", "NZD/USD", "CAD/JPY"
    )
    val otcAssets = listOf(
        "EUR/USD OTC", "GBP/USD OTC", "AUD/USD OTC", "AUD/CAD OTC",
        "EUR/GBP OTC", "GBP/AUD OTC", "GBP/JPY OTC", "AUD/JPY OTC",
        "EUR/JPY OTC", "AUD/NZD OTC", "AUD/CHF OTC", "EUR/CHF OTC",
        "EUR/NZD OTC", "USD/JPY OTC", "USD/CAD OTC", "USD/CHF OTC",
        "NZD/USD OTC", "CAD/JPY OTC", "NZD/JPY OTC", "CHF/JPY OTC",
        "CAD/CHF OTC", "USD/RUB OTC", "EUR/RUB OTC", "EUR/HUF OTC",
        "CHF/NOK OTC", "GOLD OTC", "SILVER OTC", "US OIL OTC",
        "UK BRENT OTC", "USD/BRL OTC", "USD/INR OTC", "USD/PKR OTC",
        "USD/MXN OTC", "USD/IDR OTC", "USD/PHP OTC", "USD/EGP OTC",
        "USD/ARS OTC", "USD/BDT OTC", "USD/DZD OTC", "USD/THB OTC",
        "USD/VND OTC", "USD/MYR OTC", "USD/SGD OTC", "USD/CNH OTC",
        "USD/COP OTC", "USD/CLP OTC"
    )
    val availableAssets = if (market == 0) liveAssets else otcAssets
    val availableExpiries = if (market == 0 && strategy != 2) listOf(2, 5) else listOf(1, 2, 5)

    LaunchedEffect(market, strategy) {
        if (asset !in availableAssets) asset = availableAssets.first()
        if (expiry !in availableExpiries) expiry = availableExpiries.first()
    }

    LaunchedEffect(engineConnected) {
        if (engineConnected) {
            try {
                performanceRecords = SignalApi.loadAnalytics(context)
            } catch (_: Exception) {
                performanceRecords = emptyList()
            }
        } else {
            performanceRecords = emptyList()
        }
    }

    val settledPerformance = performanceRecords.filter {
        it.outcome == "WIN" || it.outcome == "LOSS"
    }
    var calendarMonth by remember {
        mutableStateOf(java.time.YearMonth.now(java.time.ZoneId.of("Africa/Lagos")))
    }

    LaunchedEffect(Unit) {
        while (true) {
            calendarMonth = java.time.YearMonth.now(java.time.ZoneId.of("Africa/Lagos"))
            kotlinx.coroutines.delay(60_000)
        }
    }
    val monthRecords = settledPerformance.filter { record ->
        record.settledAt?.take(10)?.let {
            runCatching { java.time.LocalDate.parse(it) }.getOrNull()
                ?.let { date -> java.time.YearMonth.from(date) == calendarMonth }
        } == true
    }
    val dailyRecords = monthRecords.mapNotNull { record ->
        record.settledAt?.take(10)?.let { raw ->
            runCatching { java.time.LocalDate.parse(raw) }.getOrNull()
                ?.let { date -> date to record }
        }
    }.groupBy({ it.first }, { it.second })
    val monthPnl = monthRecords.mapNotNull { it.pnl }.sum()
    val monthHasMissingPnl = monthRecords.any { it.pnl == null }
    val calendarOffset = calendarMonth.atDay(1).dayOfWeek.value - 1
    val calendarCells = (0 until 42).map { index ->
        val day = index - calendarOffset + 1
        if (day in 1..calendarMonth.lengthOfMonth()) day else null
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("WCE INTELLIGENCE", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Text("Command Centre", color = WceTextColor, fontSize = 29.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Your trading intelligence workspace", color = Muted, fontSize = 12.sp)
                    }
                    Box(
                        Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(23.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color(0x6636BFFF),
                                        Color(0x33206BBA),
                                        Color(0x5530E5FF)
                                    )
                                )
                            )
                            .border(
                                1.dp,
                                Brush.linearGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.55f),
                                        Cyan.copy(alpha = 0.45f),
                                        Blue.copy(alpha = 0.25f)
                                    )
                                ),
                                RoundedCornerShape(23.dp)
                            )
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.wce_master_logo),
                            contentDescription = "WCE Intelligence master logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                LiquidGlassSurface(
                    modifier = Modifier
                        .border(
                            1.dp,
                            Brush.linearGradient(
                                listOf(
                                    Cyan.copy(alpha = 0.42f),
                                    Blue.copy(alpha = 0.16f),
                                    Color.White.copy(alpha = 0.24f)
                                )
                            ),
                            RoundedCornerShape(25.dp)
                        )
                ) {
                    Text("CURRENT MARKET", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.8.sp)
                    Spacer(Modifier.height(7.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(asset, color = WceTextColor, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
                            Text(
                                if (market == 0) "LIVE MARKET" else "OTC MARKET",
                                color = if (market == 0) Green else Cyan,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            )
                        }
                        Box(
                            Modifier.clip(RoundedCornerShape(12.dp))
                                .background(Blue.copy(alpha = 0.18f))
                                .border(1.dp, Cyan.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 13.dp, vertical = 10.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("EXPIRY", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text("${expiry}M", color = WceTextColor, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        item {
            LiquidGlassSurface {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(52.dp)
                            .clip(RoundedCornerShape(17.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        (if (engineConnected) Green else Red).copy(alpha = 0.25f),
                                        (if (engineConnected) Cyan else Red).copy(alpha = 0.08f)
                                    )
                                )
                            )
                            .border(
                                1.dp,
                                (if (engineConnected) Green else Red).copy(alpha = 0.42f),
                                RoundedCornerShape(17.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (engineConnected) Icons.Default.CloudDone else Icons.Default.CloudOff,
                            null,
                            tint = if (engineConnected) Green else Red,
                            modifier = Modifier.size(25.dp)
                        )
                    }
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text("TERMUX ENGINE", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        Text(
                            if (engineChecking) "Checking connection..." else if (engineConnected) "Connected" else "Not connected",
                            color = WceTextColor, fontSize = 19.sp, fontWeight = FontWeight.Bold
                        )
                        Text(engineStatus, color = Muted, fontSize = 11.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Box(
                            Modifier.size(9.dp).clip(CircleShape)
                                .background(if (engineChecking) Gold else if (engineConnected) Green else Red)
                        )
                        Text(
                            if (engineChecking) "CHECKING" else if (engineConnected) "ONLINE" else "OFFLINE",
                            color = if (engineChecking) Gold else if (engineConnected) Green else Red,
                            fontSize = 9.sp, fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = if (WceDarkTheme) Color.White.copy(alpha = 0.08f) else Blue.copy(alpha = 0.16f))
                Spacer(Modifier.height(13.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Security, null, tint = Green, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("Local connection security", color = Muted, fontSize = 11.sp)
                    Spacer(Modifier.weight(1f))
                    Text("Loopback only", color = Green, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onConnect,
                    enabled = !engineChecking,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Blue,
                        disabledContainerColor = Blue.copy(alpha = 0.22f)
                    )
                ) {
                    Icon(Icons.Default.Link, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (engineChecking) "Checking..." else "Connect Termux Engine",
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    "SIGNAL WORKSPACE",
                    color = Cyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.sp
                )
                Text(
                    "Choose your trading intelligence",
                    color = WceTextColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Box(
                    Modifier
                        .padding(top = 3.dp)
                        .width(54.dp)
                        .height(2.dp)
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(Cyan, Blue, Color.Transparent)))
                )
            }
            LiquidGlassSurface {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("ANALYSIS ENGINE", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        Text("Strategy selection", color = WceTextColor, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                    Icon(Icons.Default.Tune, null, tint = Cyan, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.height(15.dp))
                Text("STRATEGY", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = if (WceDarkTheme) 0.035f else 0.45f))
                        .border(1.dp, Cyan.copy(alpha = 0.18f), RoundedCornerShape(16.dp))
                        .padding(5.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    SelectChip("Original WCE", strategy == 0, Modifier.weight(1f)) { onStrategy(0) }
                    SelectChip("Heiken Ashi", strategy == 1, Modifier.weight(1f)) { onStrategy(1) }
                    SelectChip("SMC", strategy == 2, Modifier.weight(0.65f)) { onStrategy(2) }
                }
                Spacer(Modifier.height(19.dp))
                HorizontalDivider(color = if (WceDarkTheme) Color.White.copy(alpha = 0.08f) else Blue.copy(alpha = 0.16f))
                Spacer(Modifier.height(15.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("MARKET MODE", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                    Spacer(Modifier.weight(1f))
                    Text(if (market == 0) "LIVE SESSION" else "OTC SESSION", color = if (market == 0) Green else Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    SelectChip("LIVE", market == 0, Modifier.weight(1f)) {
                        onMarket(0)
                        asset = liveAssets.first()
                        if (strategy != 2 && expiry == 1) expiry = 2
                    }
                    SelectChip("OTC", market == 1, Modifier.weight(1f)) {
                        onMarket(1)
                        asset = otcAssets.first()
                    }
                    Button(
                        onClick = {
                            if (!scanning) {
                                scanning = true
                                scanError = ""
                                scanResult = null
                                signalScope.launch {
                                    try {
                                        scanResult = SignalApi.scan(
                                            context,
                                            listOf("live", "ha", "smc")[strategy],
                                            if (market == 0) "live" else "otc",
                                            expiry
                                        )
                                    } catch (error: Exception) {
                                        scanError = error.message ?: "Market scan failed."
                                    } finally {
                                        scanning = false
                                    }
                                }
                            }
                        },
                        enabled = engineConnected && !scanning,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (scanning) "SCANNING..." else "SCAN")
                    }
                }
                Spacer(Modifier.height(19.dp))
                HorizontalDivider(color = if (WceDarkTheme) Color.White.copy(alpha = 0.08f) else Blue.copy(alpha = 0.16f))
                Spacer(Modifier.height(15.dp))
                Text("TRADE CONFIGURATION", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    WceMarketSelector(
                        asset = asset,
                        market = market,
                        liveAssets = liveAssets,
                        otcAssets = otcAssets,
                        modifier = Modifier.weight(1f),
                        onMarketChange = onMarket,
                        onAssetSelect = { asset = it }
                    )
                    ChoiceSelector(
                        "EXPIRY",
                        "$expiry Minute${if (expiry == 1) "" else "s"}",
                        availableExpiries.map { "$it Minute${if (it == 1) "" else "s"}" },
                        Modifier.weight(1f)
                    ) { selected ->
                        expiry = selected.substringBefore(" ").toInt()
                    }
                }
            }
        }

        if (scanResult != null || scanError.isNotBlank() || scanning) {
            item {
                LiquidGlassSurface {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "MARKET SCANNER",
                                color = Muted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                if (scanning) "ANALYSING..." else "SCAN RESULTS",
                                color = Cyan,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (scanning) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text(
                                "Checking ${if (market == 0) "LIVE" else "OTC"} markets with ${listOf("Original WCE", "Heiken Ashi", "SMC")[strategy]}...",
                                color = Muted,
                                fontSize = 12.sp
                            )
                        }

                        if (scanError.isNotBlank()) {
                            Text(scanError, color = Color.Red, fontSize = 12.sp)
                        }

                        scanResult?.let { result ->
                            Text(
                                "${result.candidates.size} candidates found • ${result.scanned} markets checked",
                                color = Muted,
                                fontSize = 11.sp
                            )
                            if (result.unavailable > 0) {
                                Text(
                                    "${result.unavailable} markets unavailable",
                                    color = Muted,
                                    fontSize = 10.sp
                                )
                            }

                            if (result.candidates.isEmpty()) {
                                Text(
                                    "No BUY or SELL candidates found. Try another scan later.",
                                    color = Muted,
                                    fontSize = 12.sp
                                )
                            } else {
                                result.candidates.forEach { candidate ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(
                                                if (WceDarkTheme) Color.White.copy(alpha = 0.045f)
                                                else Blue.copy(alpha = 0.045f)
                                            )
                                            .clickable {
                                                asset = candidate.market
                                            }
                                            .padding(horizontal = 12.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                candidate.market,
                                                color = if (WceDarkTheme) Color.White else Navy,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                "Strength ${candidate.strength}% • ${candidate.expiry}m",
                                                color = Muted,
                                                fontSize = 10.sp
                                            )
                                            if (!candidate.zoneWarning.isNullOrBlank()) {
                                                Text(
                                                    candidate.zoneWarning,
                                                    color = Muted,
                                                    fontSize = 9.sp
                                                )
                                            }
                                        }
                                        Text(
                                            candidate.signal,
                                            color = if (candidate.signal == "BUY") Green else Color(0xFFFF6B6B),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            LiquidGlassSurface {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        if (!generating) {
                            generating = true
                            signalError = ""
                            signalResult = null
                            signalScope.launch {
                                try {
                                    val generated = SignalApi.generate(
                                        context,
                                        listOf("live", "ha", "smc")[strategy],
                                        asset,
                                        expiry
                                    )
                                    signalResult = generated
                                    onSignalResult(generated)
                                } catch (e: Exception) {
                                    signalError = e.message ?: "Signal request failed."
                                } finally {
                                    generating = false
                                }
                            }
                        }
                    },
                    enabled = engineConnected && SecureKeyStore.isPaired(context) && !generating,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .shadow(12.dp, RoundedCornerShape(17.dp))
                        .border(
                            1.dp,
                            Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.48f),
                                    Cyan.copy(alpha = 0.48f),
                                    Blue.copy(alpha = 0.22f)
                                )
                            ),
                            RoundedCornerShape(17.dp)
                        ),
                    shape = RoundedCornerShape(17.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF167DFF),
                        disabledContainerColor = Blue.copy(alpha = 0.22f)
                    )
                ) {
                    Icon(if (generating) Icons.Default.Sync else Icons.Default.Bolt, null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (generating) "Analysing..." else "Generate Signal",
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                if (!engineConnected) {
                    Spacer(Modifier.height(7.dp))
                    Text("Connect the Termux engine before generating a signal.", color = Muted, fontSize = 10.sp)
                } else if (!SecureKeyStore.isPaired(context)) {
                    Spacer(Modifier.height(7.dp))
                    Text("Securely pair this app in Settings before generating signals.", color = Muted, fontSize = 10.sp)
                }
            }
        }
        }

        item {
            AutoExecutionPanel(engineConnected, market, listOf("live", "ha", "smc")[strategy], asset, expiry)
        }

        item {
            SectionHeading("SIGNAL PREVIEW", if (generating) "Analysing market data..." else "Live engine results")
            LiquidGlassSurface {
                val resultColor = when (signalResult?.signal) {
                    "BUY" -> Green
                    "SELL" -> Red
                    else -> Gold
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "ENGINE SIGNAL",
                        color = Muted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(23.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        resultColor.copy(alpha = 0.22f),
                                        resultColor.copy(alpha = 0.07f),
                                        Color.White.copy(alpha = if (WceDarkTheme) 0.035f else 0.35f)
                                    )
                                )
                            )
                            .border(
                                1.dp,
                                Brush.linearGradient(
                                    listOf(
                                        resultColor.copy(alpha = 0.75f),
                                        Cyan.copy(alpha = 0.28f),
                                        resultColor.copy(alpha = 0.25f)
                                    )
                                ),
                                RoundedCornerShape(23.dp)
                            )
                            .padding(vertical = 25.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                if (generating) Icons.Default.Sync else Icons.Default.Bolt,
                                null,
                                tint = resultColor,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(Modifier.height(5.dp))
                            Text(
                                signalResult?.signal ?: if (generating) "ANALYSING" else "WAIT",
                                color = resultColor,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 2.sp
                            )
                        }
                    }
                    Spacer(Modifier.height(9.dp))
                    Text(
                        when {
                            generating -> "Waiting for Termux analysis..."
                            signalResult != null -> "Analysis received from Termux"
                            signalError.isNotBlank() -> signalError
                            else -> "No signal generated yet"
                        },
                        color = if (signalError.isNotBlank()) Red else Muted,
                        fontSize = 11.sp
                    )
                }
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = if (WceDarkTheme) Color.White.copy(alpha = 0.08f) else Blue.copy(alpha = 0.16f))
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MiniInfo("STRATEGY", listOf("Original WCE", "Heiken Ashi", "SMC")[strategy])
                    MiniInfo("MARKET", if (market == 0) "LIVE" else "OTC")
                    MiniInfo("EXPIRY", "$expiry min")
                }
                if (signalResult != null) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf(
                            "ENGINE STRENGTH" to signalResult!!.strength.toString(),
                            "ASSET" to signalResult!!.market
                        ).forEach { (label, value) ->
                            Column(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Blue.copy(alpha = 0.10f))
                                    .border(1.dp, Blue.copy(alpha = 0.20f), RoundedCornerShape(14.dp))
                                    .padding(12.dp)
                            ) {
                                Text(label, color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    value,
                                    color = if (label == "ENGINE STRENGTH") Cyan else WceTextColor,
                                    fontSize = if (label == "ENGINE STRENGTH") 22.sp else 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                    if (signalResult!!.zoneWarning.isNotBlank() && signalResult!!.zoneWarning != "null") {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(13.dp))
                                .background(Gold.copy(alpha = 0.12f))
                                .border(1.dp, Gold.copy(alpha = 0.35f), RoundedCornerShape(13.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Warning, null, tint = Gold, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(9.dp))
                            Column(Modifier.weight(1f)) {
                                Text("ZONE / MARKET WARNING", color = Gold, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                                Spacer(Modifier.height(3.dp))
                                Text(signalResult!!.zoneWarning, color = WceTextColor, fontSize = 11.sp)
                            }
                        }
                    }
                    if (strategy == 2) {
                        val smc = signalResult!!.details
                        Spacer(Modifier.height(14.dp))
                        HorizontalDivider(color = if (WceDarkTheme) Color.White.copy(alpha = 0.08f) else Blue.copy(alpha = 0.16f))
                        Spacer(Modifier.height(12.dp))
                        Text("SMART MONEY ANALYSIS", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
                        Spacer(Modifier.height(10.dp))
                        Text("MARKET STRUCTURE", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text(smc.optString("market_structure", "Unavailable"), color = WceTextColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(9.dp))
                        Text("MARKET BIAS", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text(smc.optString("bias", "NEUTRAL"), color = when (smc.optString("bias")) {
                            "BULLISH" -> Green
                            "BEARISH" -> Red
                            else -> Gold
                        }, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(9.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            MiniInfo("BULLISH SCORE", smc.optInt("bullish_score", 0).toString())
                            MiniInfo("BEARISH SCORE", smc.optInt("bearish_score", 0).toString())
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("ZONE BEHAVIOUR", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text(smc.optString("zone_behavior", "Unconfirmed"), color = Gold, fontSize = 12.sp)
                        Spacer(Modifier.height(10.dp))
                        Text("DETECTED EVENTS", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        val events = smc.optJSONArray("events")
                        if (events == null || events.length() == 0) {
                            Text("No confirmed SMC events", color = Muted, fontSize = 11.sp)
                        } else {
                            for (i in 0 until events.length()) {
                                Text("• ${events.optString(i)}", color = WceTextColor, fontSize = 11.sp, modifier = Modifier.padding(top = 5.dp))
                            }
                        }
                    }
                }
                }
            }

        item {
            SectionHeading("CORE MODULES", "Your WCE environment")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModuleCard("Charts", "Market view", Icons.Default.ShowChart, Blue, Modifier.weight(1f))
                ModuleCard("Analytics", "Performance", Icons.Default.Analytics, Green, Modifier.weight(1f))
                ModuleCard("Journal", "Trade records", Icons.Default.MenuBook, Gold, Modifier.weight(1f))
            }
        }

        item {
            LiquidGlassSurface {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.VerifiedUser, null, tint = Green, modifier = Modifier.size(21.dp))
                    Spacer(Modifier.width(9.dp))
                    Column(Modifier.weight(1f)) {
                        Text("SYSTEM INTEGRITY", color = WceTextColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("App interface ready · Engine connection pending", color = Muted, fontSize = 10.sp)
                    }
                    Text("LOCAL", color = Green, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            LiquidGlassSurface {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("MONTHLY PROFIT", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                    Text(
                        when {
                            monthRecords.isEmpty() -> "NO RECORDS"
                            monthHasMissingPnl -> "Incomplete"
                            else -> String.format(java.util.Locale.US, "₦%,.0f", monthPnl)
                        },
                        color = if (monthPnl >= 0) Green else Red,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${calendarMonth.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${calendarMonth.year}" +
                                if (monthHasMissingPnl) " · Incomplete records" else " · Settled results",
                            color = Muted,
                            fontSize = 11.sp,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = {
                                if (engineConnected && !refreshingPerformance) {
                                    signalScope.launch {
                                        refreshingPerformance = true
                                        try {
                                            performanceRecords = SignalApi.loadAnalytics(context)
                                        } catch (_: Exception) {
                                            signalError = "Could not refresh journal data."
                                        } finally {
                                            refreshingPerformance = false
                                        }
                                    }
                                }
                            },
                            enabled = engineConnected && !refreshingPerformance
                        ) {
                            Text(if (refreshingPerformance) "Loading..." else "Refresh", color = Cyan)
                        }
                    }
                    HorizontalDivider(color = if (WceDarkTheme) Color.White.copy(alpha = 0.08f) else Blue.copy(alpha = 0.16f))
                    val weekdays = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")
                    Row {
                        weekdays.forEach { weekday ->
                            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                Text(weekday, color = Muted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    calendarCells.chunked(7).forEach { week ->
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            week.forEach { day ->
                                Box(
                                    Modifier.weight(1f).height(49.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(
                                            if (day == null) Color.Transparent
                                            else {
                                                val date = calendarMonth.atDay(day)
                                                val records = dailyRecords[date].orEmpty()
                                                val pnlValues = records.mapNotNull { it.pnl }
                                                when {
                                                    records.isEmpty() -> Blue.copy(alpha = 0.07f)
                                                    pnlValues.size != records.size -> Gold.copy(alpha = 0.13f)
                                                    pnlValues.sum() > 0 -> Green.copy(alpha = 0.16f)
                                                    pnlValues.sum() < 0 -> Red.copy(alpha = 0.16f)
                                                    else -> Muted.copy(alpha = 0.12f)
                                                }
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (day != null) {
                                        val records = dailyRecords[calendarMonth.atDay(day)].orEmpty()
                                        val pnlValues = records.mapNotNull { it.pnl }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("$day", color = WceTextColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            if (records.isNotEmpty()) {
                                                val complete = pnlValues.size == records.size
                                                Text(
                                                    if (!complete) "—" else
                                                        (if (pnlValues.sum() >= 0) "+" else "−") +
                                                            String.format(java.util.Locale.US, "%.0f", kotlin.math.abs(pnlValues.sum())),
                                                    color = if (!complete) Gold else if (pnlValues.sum() >= 0) Green else Red,
                                                    fontSize = 7.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("● Profit", color = Green, fontSize = 9.sp)
                        Text("● Loss", color = Red, fontSize = 9.sp)
                        Text("● Incomplete data", color = Gold, fontSize = 9.sp)
                    }
                }
            }
        }

    }
}

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val glassShape = RoundedCornerShape(25.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                shape = glassShape
                clip = true
                shadowElevation = 22.dp.toPx()
            }
            .background(
                Brush.linearGradient(
                    if (WceDarkTheme) {
                        listOf(
                            Color(0xC91B3C60),
                            Color(0xA9102038),
                            Color(0xC51A4164)
                        )
                    } else {
                        listOf(
                            Color(0xF7FFFFFF),
                            Color(0xEAF0F8FF),
                            Color(0xF7DCEBFA)
                        )
                    }
                )
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    if (WceDarkTheme) {
                        listOf(
                            Color.White.copy(alpha = 0.38f),
                            Cyan.copy(alpha = 0.30f),
                            Blue.copy(alpha = 0.48f),
                            Color.White.copy(alpha = 0.10f)
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = 0.95f),
                            Blue.copy(alpha = 0.35f),
                            Color(0xFFB5D2EF)
                        )
                    }
                ),
                glassShape
            )
            .padding(17.dp),
        content = content
    )
}

@Composable
fun SectionHeading(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Text(subtitle, color = Muted, fontSize = 12.sp)
    }
}

@Composable
fun SelectChip(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) Blue.copy(alpha = 0.38f) else if (WceDarkTheme) Color.White.copy(alpha = 0.075f) else Color(0xFFE1ECF8))
            .border(1.dp, if (selected) Cyan.copy(alpha = 0.90f) else if (WceDarkTheme) Color.White.copy(alpha = 0.16f) else Color(0xFFB5D2EF), RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 12.dp, horizontal = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (selected) Color.White else Muted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun SelectorBox(label: String, value: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(13.dp))
            .background(if (WceDarkTheme) Color.White.copy(alpha = 0.085f) else Color(0xFFEAF2FB))
            .border(1.dp, if (WceDarkTheme) Color.White.copy(alpha = 0.18f) else Color(0xFFB5D2EF), RoundedCornerShape(13.dp))
            .clickable { onClick() }
            .padding(12.dp)
    ) {
        Text(label, color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(Modifier.height(5.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(value, color = WceTextColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Icon(Icons.Default.ExpandMore, null, tint = Cyan, modifier = Modifier.size(18.dp))
        }
    }
}


@Composable
fun ChoiceSelector(
    label: String,
    value: String,
    options: List<String>,
    modifier: Modifier = Modifier,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        Column(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(13.dp))
                .background(if (WceDarkTheme) Color.White.copy(alpha = 0.085f) else Color(0xFFEAF2FB))
                .border(1.dp, if (WceDarkTheme) Color.White.copy(alpha = 0.18f) else Color(0xFFB5D2EF), RoundedCornerShape(13.dp))
                .clickable { expanded = true }
                .padding(12.dp)
        ) {
            Text(label, color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(Modifier.height(5.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(value, color = WceTextColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Icon(Icons.Default.ExpandMore, null, tint = Cyan, modifier = Modifier.size(18.dp))
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}


@Composable
fun WceMarketSelector(
    asset: String,
    market: Int,
    liveAssets: List<String>,
    otcAssets: List<String>,
    modifier: Modifier = Modifier,
    onMarketChange: (Int) -> Unit,
    onAssetSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var activeMarket by remember { mutableIntStateOf(market) }

    LaunchedEffect(market) {
        activeMarket = market
    }
    var search by remember { mutableStateOf("") }
    val favourites = remember { mutableStateListOf<String>() }

    val options = if (activeMarket == 0) liveAssets else otcAssets
    val filtered = options
        .filter { marketPairSearchText(it).contains(search.trim(), ignoreCase = true) }
        .sortedByDescending { it in favourites }

    Column(
        modifier
            .clip(RoundedCornerShape(13.dp))
            .background(if (WceDarkTheme) Color.White.copy(alpha = 0.085f) else Color(0xFFEAF2FB))
            .border(1.dp, if (WceDarkTheme) Color.White.copy(alpha = 0.18f) else Color(0xFFB5D2EF), RoundedCornerShape(13.dp))
            .clickable {
                activeMarket = market
                search = ""
                expanded = true
            }
            .padding(12.dp)
    ) {
        Text("ASSET", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(Modifier.height(5.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(asset, color = WceTextColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Icon(Icons.Default.ExpandMore, null, tint = Cyan, modifier = Modifier.size(18.dp))
        }
    }

    if (expanded) {
        AlertDialog(
            onDismissRequest = { expanded = false },
            containerColor = if (WceDarkTheme) Color(0xFF193B5B) else Color(0xFFF1F6FC),
            titleContentColor = WceTextColor,
            textContentColor = Muted,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Select Market", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = WceTextColor)

                    Row(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (WceDarkTheme) Color.White.copy(alpha = 0.085f) else Color(0xFFEAF2FB))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        listOf("LIVE", "OTC").forEachIndexed { index, label ->
                            Box(
                                Modifier.weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (activeMarket == index) Blue.copy(alpha = 0.48f) else Color.Transparent)
                                    .clickable { activeMarket = index; search = "" }
                                    .padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    label,
                                    color = if (activeMarket == index) Color.White else Muted,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("Search currency or pair...", color = Muted) },
                        leadingIcon = { Icon(Icons.Default.Search, null, tint = Cyan) },
                        trailingIcon = {
                            if (search.isNotEmpty()) {
                                IconButton(onClick = { search = "" }) {
                                    Icon(Icons.Default.Close, "Clear search", tint = Muted)
                                }
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = WceTextColor,
                            unfocusedTextColor = WceTextColor,
                            focusedBorderColor = Cyan,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.28f),
                            cursorColor = Cyan
                        )
                    )
                }
            },
            text = {
                Column {
                    Text(
                        "${filtered.size} pairs available",
                        color = Muted,
                        fontSize = 10.sp
                    )
                    Spacer(Modifier.height(8.dp))

                    if (filtered.isEmpty()) {
                        Box(
                            Modifier.fillMaxWidth().height(120.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No matching pairs found", color = Muted, fontSize = 13.sp)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            items(filtered, key = { it }) { pair ->
                                val selected = pair == asset
                                Row(
                                    Modifier.fillMaxWidth()
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(
                                            if (selected) Blue.copy(alpha = 0.18f)
                                            else if (WceDarkTheme) Color.White.copy(alpha = 0.075f) else Color(0xFFE1ECF8)
                                        )
                                        .clickable {
                                            onMarketChange(activeMarket)
                                            onAssetSelect(pair)
                                            expanded = false
                                        }
                                        .padding(horizontal = 11.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        marketPairFlags(pair),
                                        fontSize = 19.sp,
                                        modifier = Modifier.width(55.dp)
                                    )
                                    Text(
                                        pair,
                                        color = if (selected) Cyan else Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            if (pair in favourites) favourites.remove(pair)
                                            else favourites.add(pair)
                                        }
                                    ) {
                                        Icon(
                                            Icons.Default.Star,
                                            contentDescription = "Toggle favourite",
                                            tint = if (pair in favourites) Gold else Muted.copy(alpha = 0.45f),
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    if (selected) {
                                        Icon(Icons.Default.CheckCircle, null, tint = Green, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { expanded = false }) {
                    Text("CLOSE", color = Cyan)
                }
            }
        )
    }
}

fun marketPairFlags(pair: String): String {
    val flags = mapOf(
        "EUR" to "🇪🇺", "USD" to "🇺🇸", "GBP" to "🇬🇧",
        "JPY" to "🇯🇵", "AUD" to "🇦🇺", "CAD" to "🇨🇦",
        "CHF" to "🇨🇭", "NZD" to "🇳🇿", "RUB" to "🇷🇺",
        "HUF" to "🇭🇺", "NOK" to "🇳🇴", "BRL" to "🇧🇷",
        "INR" to "🇮🇳", "PKR" to "🇵🇰", "MXN" to "🇲🇽",
        "IDR" to "🇮🇩", "PHP" to "🇵🇭", "EGP" to "🇪🇬",
        "ARS" to "🇦🇷", "BDT" to "🇧🇩", "DZD" to "🇩🇿",
        "THB" to "🇹🇭", "VND" to "🇻🇳", "MYR" to "🇲🇾",
        "SGD" to "🇸🇬", "CNH" to "🇨🇳", "COP" to "🇨🇴",
        "CLP" to "🇨🇱"
    )
    val currencies = pair.removeSuffix(" OTC").split("/")
    return currencies.joinToString(" ") { flags[it] ?: "🌐" }
}

@Composable
fun MiniInfo(label: String, value: String) {
    Column {
        Text(label, color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Text(value, color = WceTextColor, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun ModuleCard(title: String, subtitle: String, icon: ImageVector, tint: Color, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(17.dp))
            .background(Glass.copy(alpha = 0.75f))
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(17.dp))
            .padding(12.dp)
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(23.dp))
        Spacer(Modifier.height(11.dp))
        Text(title, color = WceTextColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = Muted, fontSize = 9.sp)
    }
}

@Composable
fun PlaceholderScreen(title: String, description: String) {
    Box(
        Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassSurface {
            Icon(Icons.Default.AutoAwesome, null, tint = Cyan, modifier = Modifier.size(34.dp))
            Spacer(Modifier.height(14.dp))
            Text(title, color = WceTextColor, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(description, color = Muted, fontSize = 13.sp)
            Spacer(Modifier.height(17.dp))
            Text("Under development", color = Blue, fontWeight = FontWeight.SemiBold)
        }
    }
}



@Composable
fun JournalScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var records by remember { mutableStateOf<List<WceJournalRecord>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All") }
    var savingId by remember { mutableStateOf("") }
    var settlementSignalId by remember { mutableStateOf("") }
    var settlementOutcome by remember { mutableStateOf("WIN") }
    var stakeInput by remember { mutableStateOf("") }
    var payoutInput by remember { mutableStateOf("") }
    var showSettlementDialog by remember { mutableStateOf(false) }

    var deleteTargetId by remember { mutableStateOf("") }
    var deleteAllWait by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }

    fun refresh() {
        scope.launch {
            loading = true
            error = ""
            try {
                records = SignalApi.loadJournal(context)
            } catch (e: Exception) {
                error = e.message ?: "Could not load journal."
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) { refresh() }

    fun performWaitDeletion(signalId: String?) {
        deleting = true
        scope.launch {
            try {
                val removed = SignalApi.deleteWaitSignals(context, signalId)
                records = SignalApi.loadJournal(context)
                error = ""
            } catch (e: Exception) {
                error = e.message ?: "Could not delete WAIT signals."
            } finally {
                deleting = false
                showDeleteConfirm = false
                deleteTargetId = ""
                deleteAllWait = false
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { if (!deleting) showDeleteConfirm = false },
            title = { Text(if (deleteAllWait) "Delete all WAIT signals?" else "Delete this WAIT signal?") },
            text = {
                Text(
                    if (deleteAllWait)
                        "This will permanently delete all signals whose direction is WAIT. BUY and SELL signals will be protected."
                    else
                        "This will permanently delete this WAIT-direction signal. BUY and SELL signals will be protected."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { performWaitDeletion(if (deleteAllWait) null else deleteTargetId) },
                    enabled = !deleting
                ) { Text(if (deleting) "Deleting..." else "Delete", color = Red) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }, enabled = !deleting) {
                    Text("Cancel")
                }
            }
        )
    }


    if (showSettlementDialog) {
        AlertDialog(
            onDismissRequest = {
                if (savingId != settlementSignalId) showSettlementDialog = false
            },
            title = { Text("Record $settlementOutcome") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Enter the actual trade amount in Nigerian naira.", color = Muted)
                    OutlinedTextField(
                        value = stakeInput,
                        onValueChange = { stakeInput = it },
                        label = { Text("Stake (NGN)") },
                        singleLine = true
                    )
                    if (settlementOutcome == "WIN") {
                        OutlinedTextField(
                            value = payoutInput,
                            onValueChange = { payoutInput = it },
                            label = { Text("Payout percentage") },
                            singleLine = true
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = savingId != settlementSignalId,
                    onClick = {
                        val stake = stakeInput.toDoubleOrNull()
                        val payout = if (settlementOutcome == "WIN") payoutInput.toDoubleOrNull() else null
                        if (stake == null || !stake.isFinite() || stake <= 0) {
                            error = "Enter a valid stake greater than zero."
                        } else if (settlementOutcome == "WIN" &&
                            (payout == null || !payout.isFinite() || payout <= 0 || payout > 100)
                        ) {
                            error = "Enter a payout percentage above 0 and no more than 100."
                        } else {
                            val signalId = settlementSignalId
                            val outcome = settlementOutcome
                            savingId = signalId
                            scope.launch {
                                try {
                                    SignalApi.saveManualResult(context, signalId, outcome, stake, payout)
                                    records = SignalApi.loadJournal(context)
                                    showSettlementDialog = false
                                    error = ""
                                } catch (e: Exception) {
                                    error = e.message ?: "Could not save result."
                                } finally {
                                    savingId = ""
                                }
                            }
                        }
                    }
                ) { Text(if (savingId == settlementSignalId) "Saving..." else "Save result") }
            },
            dismissButton = {
                TextButton(
                    enabled = savingId != settlementSignalId,
                    onClick = { showSettlementDialog = false }
                ) { Text("Cancel") }
            }
        )
    }

    val visibleRecords = records.filter {
        filter == "All" || it.strategy.equals(filter, ignoreCase = true)
    }.reversed()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Cyan.copy(alpha = 0.13f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.History, null, tint = Cyan, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("WCE INTELLIGENCE", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.8.sp)
                    Text("PERMANENT RECORD", color = Muted, fontSize = 9.sp, letterSpacing = 1.2.sp)
                }
                Spacer(Modifier.weight(1f))
                Image(
                    painter = painterResource(R.drawable.wce_journal_robot),
                    contentDescription = "WCE Journal robot",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(58.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text("Trading Journal", color = WceTextColor, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
            Text("Every signal. Every decision. Preserved in your journal.", color = Muted, fontSize = 12.sp)
        }
        item {
            LiquidGlassSurface {
                val waitCount = records.count { it.direction.equals("WAIT", ignoreCase = true) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("SAVED SIGNALS", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp)
                        Text("${records.size}", color = WceTextColor, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Permanent journal records", color = Muted, fontSize = 9.sp)
                    }
                    TextButton(onClick = { refresh() }, enabled = !loading) {
                        if (loading) {
                            CircularProgressIndicator(modifier = Modifier.size(15.dp), color = Cyan, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Refresh, null, tint = Cyan)
                        }
                        Spacer(Modifier.width(5.dp))
                        Text(if (loading) "Loading" else "Refresh", color = Cyan)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("FILTER BY STRATEGY", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf("All", "Original WCE", "Heiken Ashi WCE", "SMC").forEach { option ->
                        SelectChip(option, filter == option) { filter = option }
                    }
                }
                if (waitCount > 0) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("$waitCount WAIT signals", color = Muted, fontSize = 10.sp, modifier = Modifier.weight(1f))
                        TextButton(
                            onClick = { deleteAllWait = true; showDeleteConfirm = true },
                            enabled = !deleting
                        ) {
                            Icon(Icons.Default.Delete, null, tint = Red, modifier = Modifier.size(16.dp))
                            Text("Clear WAIT signals", color = Red, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
        if (loading) {
            item { LiquidGlassSurface { CircularProgressIndicator(color = Cyan); Text("Loading your journal...", color = Muted) } }
        }
        if (error.isNotBlank()) {
            item { LiquidGlassSurface { Text(error, color = Red); Text("Check that Termux is running and the app is paired.", color = Muted, fontSize = 11.sp) } }
        }
        if (!loading && error.isBlank() && visibleRecords.isEmpty()) {
            item {
                LiquidGlassSurface {
                    Icon(Icons.Default.MenuBook, null, tint = Cyan, modifier = Modifier.size(34.dp))
                    Text("No journal records yet", color = WceTextColor, fontWeight = FontWeight.Bold)
                    Text("Generate signals from Home. They will appear here automatically.", color = Muted, fontSize = 12.sp)
                }
            }
        }
        items(visibleRecords.size) { index ->
            val record = visibleRecords[index]
            LiquidGlassSurface {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    val directionColor = when (record.direction.uppercase()) {
                        "BUY" -> Green
                        "SELL" -> Red
                        else -> Gold
                    }
                    val resultColor = when ((record.outcome ?: record.status).uppercase()) {
                        "WIN" -> Green
                        "LOSS" -> Red
                        "WAIT" -> Muted
                        "DRAW" -> Cyan
                        else -> Gold
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            record.strategy.uppercase(),
                            color = Cyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.7.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            Modifier.clip(RoundedCornerShape(8.dp))
                                .background(resultColor.copy(alpha = 0.13f))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                (record.outcome ?: record.status).uppercase(),
                                color = resultColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(record.market, color = WceTextColor, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                            Text("${record.expiry} min expiry  •  Strength ${record.strength}%", color = Muted, fontSize = 10.sp)
                        }
                        Box(
                            Modifier.clip(RoundedCornerShape(10.dp))
                                .background(directionColor.copy(alpha = 0.14f))
                                .padding(horizontal = 13.dp, vertical = 8.dp)
                        ) {
                            Text(
                                record.direction.uppercase(),
                                color = directionColor,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
                if (record.direction.equals("WAIT", ignoreCase = true)) {
                        TextButton(
                            onClick = {
                                deleteTargetId = record.signalId
                                deleteAllWait = false
                                showDeleteConfirm = true
                            },
                            enabled = !deleting
                        ) {
                            Icon(Icons.Default.Delete, null, tint = Red)
                            Text("Delete", color = Red, fontSize = 11.sp)
                        }
                    }
                }
                if (record.outcome == null && record.direction != "WAIT") {
                    Text("RECORD ACTUAL TRADE RESULT", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                settlementSignalId = record.signalId
                                settlementOutcome = "WIN"
                                stakeInput = ""
                                payoutInput = ""
                                showSettlementDialog = true
                            },
                            modifier = Modifier.weight(1f).height(44.dp),
                            enabled = savingId != record.signalId,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Green)
                        ) { Text("WIN", color = Navy, fontWeight = FontWeight.ExtraBold) }
                        Button(
                            onClick = {
                                settlementSignalId = record.signalId
                                settlementOutcome = "LOSS"
                                stakeInput = ""
                                payoutInput = ""
                                showSettlementDialog = true
                            },
                            modifier = Modifier.weight(1f).height(44.dp),
                            enabled = savingId != record.signalId,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Red)
                        ) { Text("LOSS", color = Color.White, fontWeight = FontWeight.ExtraBold) }
                        OutlinedButton(
                            onClick = {
                                settlementSignalId = record.signalId
                                settlementOutcome = "DRAW"
                                stakeInput = ""
                                payoutInput = ""
                                showSettlementDialog = true
                            },
                            modifier = Modifier.weight(1f).height(44.dp),
                            enabled = savingId != record.signalId,
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("DRAW", color = Cyan, fontWeight = FontWeight.Bold) }
                        OutlinedButton(
                            onClick = {
                                savingId = record.signalId
                                scope.launch {
                                    try {
                                        SignalApi.saveManualResult(context, record.signalId, "WAIT")
                                        records = records.map {
                                            if (it.signalId == record.signalId) it.copy(outcome = "WAIT", status = "WAIT") else it
                                        }
                                    } catch (e: Exception) { error = e.message ?: "Could not save result." }
                                    savingId = ""
                                }
                            },
                            modifier = Modifier.weight(1f).height(44.dp),
                            enabled = savingId != record.signalId,
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("WAIT", color = Muted, fontWeight = FontWeight.Bold) }
                    }
                    if (savingId == record.signalId) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Cyan)
                    }
                }
                if (record.outcome == "WIN" || record.outcome == "LOSS" || record.outcome == "DRAW") {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        (when (record.outcome) { "WIN" -> Green; "LOSS" -> Red; else -> Cyan }).copy(alpha = 0.12f),
                                        Color.White.copy(alpha = 0.035f)
                                    )
                                )
                            )
                            .border(
                                1.dp,
                                (when (record.outcome) { "WIN" -> Green; "LOSS" -> Red; else -> Cyan }).copy(alpha = 0.22f),
                                RoundedCornerShape(16.dp)
                            )
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AccountBalanceWallet, null, tint = Cyan, modifier = Modifier.size(17.dp))
                            Text("TRADE ACCOUNTING", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp, modifier = Modifier.padding(start = 7.dp).weight(1f))
                            Text(record.outcome.orEmpty(), color = when (record.outcome) { "WIN" -> Green; "LOSS" -> Red; else -> Cyan }, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text("STAKE", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text(record.stake?.let { "₦${String.format(java.util.Locale.US, "%,.2f", it)}" } ?: "Not recorded", color = WceTextColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Column(Modifier.weight(1f)) {
                                Text("PAYOUT", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text(record.payoutRate?.let { "$it%" } ?: "Not recorded", color = WceTextColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.09f))
                        if (record.pnl != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(if (record.outcome == "DRAW") "NET RESULT — DRAW" else "NET PROFIT / LOSS", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text("${if (record.outcome == "DRAW") "" else if (record.pnl >= 0) "+" else ""}₦${String.format(java.util.Locale.US, "%,.2f", record.pnl)}", color = if (record.outcome == "DRAW") Cyan else if (record.pnl >= 0) Green else Red, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        } else {
                            Text("Financial amounts were not recorded for this historical result.", color = Muted, fontSize = 10.sp)
                        }
                        record.settledAt?.let {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Schedule, null, tint = Muted, modifier = Modifier.size(13.dp))
                                Text("Settled: $it", color = Muted, fontSize = 9.sp, modifier = Modifier.padding(start = 5.dp))
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.035f))
                        .padding(horizontal = 9.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Fingerprint, null, tint = Muted, modifier = Modifier.size(13.dp))
                    Text(
                        "SIGNAL ID",
                        color = Muted,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        record.signalId,
                        color = WceTextColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }

@Composable
fun AnalyticsScreen() {
    val context = LocalContext.current
    val zone = remember { java.time.ZoneId.of("Africa/Lagos") }
    var records by remember { mutableStateOf<List<WcePerformanceRecord>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }
    var period by remember { mutableStateOf("All-time") }

    LaunchedEffect(Unit) {
        try {
            records = SignalApi.loadAnalytics(context)
        } catch (e: Exception) {
            error = e.message ?: "Could not load analytics."
        } finally {
            loading = false
        }
    }

    val today = java.time.LocalDate.now(zone)

    fun settlementDate(record: WcePerformanceRecord): java.time.LocalDate? {
        return try {
            record.settledAt?.let {
                java.time.Instant.parse(it).atZone(zone).toLocalDate()
            }
        } catch (_: Exception) {
            null
        }
    }

    val periodRecords = records.filter { record ->
        val date = settlementDate(record)
        when (period) {
            "Daily" -> date == today
            "Weekly" -> date != null &&
                !date.isBefore(today.with(java.time.DayOfWeek.MONDAY)) &&
                !date.isAfter(today)
            "Monthly" -> date != null &&
                date.year == today.year && date.month == today.month
            else -> true
        }
    }

    val wins = periodRecords.count { it.outcome == "WIN" }
    val losses = periodRecords.count { it.outcome == "LOSS" }
    val completed = wins + losses
    val rate = if (completed > 0) wins * 100.0 / completed else 0.0
    val monetaryRecords = periodRecords.filter { it.pnl != null }
    val missingFinancialCount = periodRecords.count { it.outcome in listOf("WIN", "LOSS") && it.pnl == null }
    val totalPnl = monetaryRecords.sumOf { it.pnl ?: 0.0 }

    fun money(value: Double): String =
        "₦" + String.format(java.util.Locale.US, "%,.2f", value)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(34.dp).clip(RoundedCornerShape(11.dp))
                            .background(Blue.copy(alpha = 0.18f))
                            .border(1.dp, Blue.copy(alpha = 0.30f), RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Analytics, null, tint = Cyan, modifier = Modifier.size(19.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("WCE INTELLIGENCE", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Text("PERFORMANCE CENTRE", color = Muted, fontSize = 9.sp, letterSpacing = 1.5.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    Image(
                        painter = painterResource(R.drawable.wce_analytics_robot),
                        contentDescription = "WCE Analytics robot",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(58.dp)
                    )
                }
                Text("Intelligence Analytics", color = WceTextColor, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                Text("Your trading performance, measured from the permanent ledger", color = Muted, fontSize = 12.sp)
            }
        }

        if (loading) {
            item {
                LiquidGlassSurface {
                    CircularProgressIndicator(color = Cyan)
                    Text("Calculating performance...", color = Muted)
                }
            }
        } else if (error.isNotBlank()) {
            item {
                LiquidGlassSurface {
                    Text(error, color = Red)
                    Text("Check Termux and secure pairing.", color = Muted, fontSize = 11.sp)
                }
            }
        } else {
            item {
                LiquidGlassSurface {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("PERFORMANCE PERIOD", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                            Text("Choose the reporting window", color = Muted, fontSize = 10.sp)
                        }
                        Icon(Icons.Default.CalendarMonth, null, tint = Cyan, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        listOf("Daily", "Weekly", "Monthly", "All-time").forEach { option ->
                            FilterChip(
                                selected = period == option,
                                onClick = { period = option },
                                label = { Text(option, fontSize = 10.sp, fontWeight = FontWeight.SemiBold) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Text(
                        when (period) {
                            "Daily" -> today.toString()
                            "Weekly" -> "Week starting ${today.with(java.time.DayOfWeek.MONDAY)}"
                            "Monthly" -> today.month.name.lowercase().replaceFirstChar { it.uppercase() } + " ${today.year}"
                            else -> "All recorded settlements"
                        },
                        color = Muted,
                        fontSize = 10.sp
                    )
                }
            }
            item {
                LiquidGlassSurface {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("WIN RATE", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
                            Text("Settled decision accuracy", color = Muted, fontSize = 10.sp)
                        }
                        Icon(Icons.Default.TrackChanges, null, tint = Cyan, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            "${"%.2f".format(java.util.Locale.US, rate)}%",
                            color = Cyan,
                            fontSize = 42.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("$completed decisions", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(bottom = 8.dp))
                    }
                    LinearProgressIndicator(
                        progress = { (rate / 100.0).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp)),
                        color = Cyan,
                        trackColor = Color.White.copy(alpha = 0.13f)
                    )
                    Text("Win rate uses settled WIN and LOSS only. DRAW is neutral; WAIT and pending signals are excluded.", color = Muted, fontSize = 10.sp)
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LiquidGlassSurface(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.TrendingUp, null, tint = Green, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("WINS", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                        }
                        Text("$wins", color = Green, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Successful", color = Muted, fontSize = 9.sp)
                    }
                    LiquidGlassSurface(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.TrendingDown, null, tint = Red, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("LOSSES", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                        }
                        Text("$losses", color = Red, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Unsuccessful", color = Muted, fontSize = 9.sp)
                    }
                }
            }

            item {
                LiquidGlassSurface {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("NET PROFIT / LOSS", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                            Text("Actual recorded financial results", color = Muted, fontSize = 10.sp)
                        }
                        Icon(
                            if (totalPnl >= 0) Icons.Default.AccountBalanceWallet else Icons.Default.Warning,
                            null,
                            tint = if (totalPnl >= 0) Green else Red,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                    Spacer(Modifier.height(7.dp))
                    Text(
                        money(totalPnl),
                        color = if (totalPnl >= 0) Green else Red,
                        fontSize = 31.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(if (totalPnl >= 0) Green else Red))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "${monetaryRecords.size} trades with recorded financial values",
                            color = Muted,
                            fontSize = 10.sp
                        )
                    }
                    if (missingFinancialCount > 0) {
                        Spacer(Modifier.height(7.dp))
                        Text(
                            "$missingFinancialCount historical results have no recorded stake or payout. They are excluded from monetary P&L.",
                            color = Gold,
                            fontSize = 10.sp,
                            lineHeight = 15.sp
                        )
                    }
                }
            }

            item {
                AnalyticsPnlCharts(records = periodRecords, period = period, zone = zone)
            }

            item {
                LiquidGlassSurface {
                    Text("STRATEGY PERFORMANCE", color = Cyan, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp)
                    Text("Compare results across your WCE engines", color = Muted, fontSize = 10.sp)
                    val strategies = periodRecords.map { it.strategy }.distinct().sorted()
                    if (strategies.isEmpty()) {
                        Text("No settled trades in this period.", color = Muted, fontSize = 12.sp)
                    }
                    strategies.forEach { name ->
                        val subset = periodRecords.filter { it.strategy == name }
                        val w = subset.count { it.outcome == "WIN" }
                        val l = subset.count { it.outcome == "LOSS" }
                        val total = w + l
                        val percent = if (total > 0) w * 100.0 / total else 0.0
                        val strategyPnl = subset.sumOf { it.pnl ?: 0.0 }
                        Column(
                            Modifier.fillMaxWidth()
                                .padding(top = 10.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = if (WceDarkTheme) 0.045f else 0.55f))
                                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                                .padding(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(name, color = WceTextColor, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Text(
                                    "${"%.1f".format(java.util.Locale.US, percent)}%",
                                    color = if (percent >= 50.0) Green else Red,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { if (total > 0) (w.toFloat() / total).coerceIn(0f, 1f) else 0f },
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                color = if (percent >= 50.0) Green else Red,
                                trackColor = Color.White.copy(alpha = 0.14f)
                            )
                            Spacer(Modifier.height(7.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("$w wins  •  $l losses", color = Muted, fontSize = 10.sp, modifier = Modifier.weight(1f))
                                Text(
                                    "Net P&L: ${money(strategyPnl)}",
                                    color = if (strategyPnl >= 0.0) Green else Red,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
            item {
                LiquidGlassSurface {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.VerifiedUser, null, tint = Cyan, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("ACCOUNTING & DATA INTEGRITY", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Default.CheckCircle, null, tint = Green, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("WIN-RATE RULE", color = WceTextColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text("Only WIN and LOSS count toward win rate. DRAW is neutral; WAIT and pending signals are excluded.", color = Muted, fontSize = 10.sp, lineHeight = 15.sp)
                        }
                    }
                    Spacer(Modifier.height(9.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Default.AccountBalance, null, tint = Gold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("FINANCIAL ACCURACY", color = WceTextColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text("Historical results without recorded stake and payout remain in win rate but are excluded from monetary P&L. Missing amounts are never treated as zero-value trades.", color = Muted, fontSize = 10.sp, lineHeight = 15.sp)
                        }
                    }
                    Spacer(Modifier.height(9.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Default.Schedule, null, tint = Cyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("REPORTING TIMEZONE", color = WceTextColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text("Daily, weekly and monthly reporting follows Nigeria time (Africa/Lagos).", color = Muted, fontSize = 10.sp, lineHeight = 15.sp)
                        }
                    }
                }
            }
        }
    }
}

private data class AnalyticsChartPoint(val label: String, val pnl: Double)

@Composable
private fun AnalyticsPnlCharts(
    records: List<WcePerformanceRecord>,
    period: String,
    zone: java.time.ZoneId
) {
    val points = remember(records, period, zone) {
        val dated = records.mapNotNull { record ->
            val pnl = record.pnl ?: return@mapNotNull null
            val instant = try {
                record.settledAt?.let { java.time.Instant.parse(it) }
            } catch (_: Exception) {
                null
            } ?: return@mapNotNull null
            Pair(instant, pnl)
        }.sortedBy { it.first }

        val grouped = linkedMapOf<String, AnalyticsChartPoint>()
        dated.forEachIndexed { index, entry ->
            val date = entry.first.atZone(zone).toLocalDate()
            val key: String
            val label: String
            when (period) {
                "Daily" -> {
                    key = "trade-$index"
                    label = "#${index + 1}"
                }
                "All-time" -> {
                    key = java.time.YearMonth.from(date).toString()
                    label = date.month.name.take(3) + " " + date.year.toString().takeLast(2)
                }
                else -> {
                    key = date.toString()
                    label = date.dayOfMonth.toString()
                }
            }
            val previous = grouped[key]
            grouped[key] = AnalyticsChartPoint(label, (previous?.pnl ?: 0.0) + entry.second)
        }
        grouped.values.toList()
    }

    if (points.isEmpty()) {
        LiquidGlassSurface {
            Text("FINANCIAL PERFORMANCE CHARTS", color = Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(
                "No trades with recorded financial amounts in this period. Historical results without stake and payout are not plotted as zero.",
                color = Muted,
                fontSize = 11.sp
            )
        }
        return
    }

    val cumulative = points.runningFold(0.0) { total, point -> total + point.pnl }.drop(1)
    val chartRange = when (period) {
        "Daily" -> "Each bar represents one settled trade"
        "Weekly", "Monthly" -> "Each bar represents one calendar day"
        else -> "Each bar represents one calendar month"
    }

    LiquidGlassSurface {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.BarChart, null, tint = Cyan, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Column {
                Text("NET P&L BY PERIOD", color = Cyan, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.7.sp)
                Text(chartRange, color = Muted, fontSize = 10.sp)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Best: ₦${String.format(java.util.Locale.US, "%,.2f", points.maxOf { it.pnl })}", color = Green, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            Text("Lowest: ₦${String.format(java.util.Locale.US, "%,.2f", points.minOf { it.pnl })}", color = Red, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        }
        Canvas(Modifier.fillMaxWidth().height(170.dp)) {
            val zeroY = size.height / 2f
            drawLine(
                color = Color.White.copy(alpha = 0.28f),
                start = Offset(0f, zeroY),
                end = Offset(size.width, zeroY),
                strokeWidth = 1.dp.toPx()
            )
            val maxAbs = (points.maxOfOrNull { kotlin.math.abs(it.pnl) } ?: 1.0).coerceAtLeast(1.0)
            val slot = size.width / points.size.toFloat()
            val barWidth = (slot * 0.52f).coerceAtLeast(3.dp.toPx())
            points.forEachIndexed { index, point ->
                val h = (kotlin.math.abs(point.pnl) / maxAbs * size.height * 0.42f).toFloat()
                drawRect(
                    color = if (point.pnl >= 0.0) Green else Red,
                    topLeft = Offset(
                        slot * index + (slot - barWidth) / 2f,
                        if (point.pnl >= 0.0) zeroY - h else zeroY
                    ),
                    size = Size(barWidth, h)
                )
            }
        }
        Text("Green = profit   •   Red = loss", color = Muted, fontSize = 10.sp)
    }

    LiquidGlassSurface {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.ShowChart, null, tint = Cyan, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Column {
                Text("CUMULATIVE P&L", color = Cyan, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.7.sp)
                Text("Running total in settlement order", color = Muted, fontSize = 10.sp)
            }
        }
        Text(
            "Current total: ₦${String.format(java.util.Locale.US, "%,.2f", cumulative.last())}",
            color = if (cumulative.last() >= 0) Green else Red,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
        Canvas(Modifier.fillMaxWidth().height(170.dp)) {
            val low = minOf(0.0, cumulative.minOrNull() ?: 0.0)
            val high = maxOf(0.0, cumulative.maxOrNull() ?: 0.0)
            val range = (high - low).coerceAtLeast(1.0)
            val zeroY = size.height - ((0.0 - low) / range * size.height).toFloat()
            drawLine(
                color = Color.White.copy(alpha = 0.24f),
                start = Offset(0f, zeroY),
                end = Offset(size.width, zeroY),
                strokeWidth = 1.dp.toPx()
            )
            val coordinates = cumulative.mapIndexed { index, value ->
                val x = if (cumulative.size == 1) size.width / 2f
                    else index.toFloat() / (cumulative.size - 1).toFloat() * size.width
                val y = size.height - ((value - low) / range * size.height).toFloat()
                Offset(x, y)
            }
            coordinates.zipWithNext().forEach { (start, end) ->
                drawLine(Cyan, start, end, strokeWidth = 2.5.dp.toPx())
            }
            coordinates.forEach {
                drawCircle(Cyan, radius = 3.dp.toPx(), center = it)
            }
        }
        Text(
            "${points.size} plotted periods • Final cumulative P&L: ₦${String.format(java.util.Locale.US, "%,.2f", cumulative.last())}",
            color = Muted,
            fontSize = 10.sp
        )
    }
}

private data class ChartCandle(
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double
)

@Composable
private fun ChartIndicator(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(15.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        color.copy(alpha = if (WceDarkTheme) 0.13f else 0.10f),
                        if (WceDarkTheme) Color.White.copy(alpha = 0.045f) else Color(0xFFF5F9FF)
                    )
                )
            )
            .border(1.dp, color.copy(alpha = 0.25f), RoundedCornerShape(15.dp))
            .padding(horizontal = 12.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                label,
                color = Muted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.45.sp,
                maxLines = 1
            )
        }
        Text(
            value,
            color = color,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}

@Composable
fun ChartScreen(result: WceSignalResult?) {
    val candles = remember(result) {
        buildList {
            val array = result?.candles
            if (array != null) {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    add(
                        ChartCandle(
                            item.optDouble("open"),
                            item.optDouble("high"),
                            item.optDouble("low"),
                            item.optDouble("close")
                        )
                    )
                }
            }
        }
    }

    val details = result?.details
    val isSmc = result?.strategy?.contains("SMC", ignoreCase = true) == true

    fun reading(key: String): String {
        val value = details?.optDouble(key, Double.NaN) ?: Double.NaN
        return if (value.isFinite()) String.format("%.5f", value) else "N/A"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(34.dp).clip(RoundedCornerShape(11.dp))
                            .background(Blue.copy(alpha = 0.18f))
                            .border(1.dp, Blue.copy(alpha = 0.30f), RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.ShowChart, null, tint = Cyan, modifier = Modifier.size(19.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("WCE INTELLIGENCE", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Text("MARKET ANALYSIS", color = Muted, fontSize = 9.sp, letterSpacing = 1.5.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    Image(
                        painter = painterResource(R.drawable.wce_charts_robot),
                        contentDescription = "WCE Charts robot",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(58.dp)
                    )
                }
                Text("Market Charts", color = WceTextColor, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                Text("Live price action, trend structure and engine indicators", color = Muted, fontSize = 12.sp)
            }
        }

        item {
            LiquidGlassSurface {
                if (result == null || candles.isEmpty()) {
                    Icon(Icons.Default.ShowChart, null, tint = Cyan, modifier = Modifier.size(38.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("CHART AWAITING DATA", color = WceTextColor, fontWeight = FontWeight.Bold)
                    Text("Generate a signal on Home to load real market candles here.", color = Muted, fontSize = 12.sp)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("SELECTED MARKET", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                                Text(result.market, color = WceTextColor, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        when (result.signal) {
                                            "BUY" -> Green.copy(alpha = 0.15f)
                                            "SELL" -> Red.copy(alpha = 0.15f)
                                            else -> Gold.copy(alpha = 0.15f)
                                        }
                                    )
                                    .border(
                                        1.dp,
                                        when (result.signal) {
                                            "BUY" -> Green.copy(alpha = 0.35f)
                                            "SELL" -> Red.copy(alpha = 0.35f)
                                            else -> Gold.copy(alpha = 0.35f)
                                        },
                                        RoundedCornerShape(12.dp)
                                    )
                                    .padding(horizontal = 17.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("WCE SIGNAL", color = Muted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                Text(
                                    result.signal,
                                    color = when (result.signal) {
                                        "BUY" -> Green
                                        "SELL" -> Red
                                        else -> Gold
                                    },
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.24f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "STRATEGY" to result.strategy,
                                "EXPIRY" to "${result.expiry} MIN",
                                "CANDLES" to candles.size.toString()
                            ).forEach { (label, value) ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(Blue.copy(alpha = 0.09f))
                                        .border(1.dp, Blue.copy(alpha = 0.18f), RoundedCornerShape(11.dp))
                                        .padding(12.dp)
                                ) {
                                    Text(label, color = Muted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(4.dp))
                                    Text(value, color = WceTextColor, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("MARKET CANDLES", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                        Spacer(Modifier.weight(1f))
                        Text("${candles.size} candles", color = Muted, fontSize = 10.sp)
                    }

                    Spacer(Modifier.height(8.dp))

                    Canvas(
                        Modifier.fillMaxWidth()
                            .height(310.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color(0xFF102B45),
                                        Color(0xFF081725),
                                        Color(0xFF102238)
                                    )
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(18.dp))
                            .padding(10.dp)
                    ) {
                        val minPrice = candles.minOf { it.low }
                        val maxPrice = candles.maxOf { it.high }
                        val range = (maxPrice - minPrice).coerceAtLeast(0.0000001)
                        val slot = size.width / candles.size
                        val bodyWidth = (slot * 0.58f).coerceIn(2f, 12f)

                        fun y(price: Double): Float =
                            size.height - (((price - minPrice) / range).toFloat() * size.height)

                        for (line in 0..4) {
                            val yy = size.height * line / 4f
                            drawLine(
                                Color.White.copy(alpha = 0.11f),
                                Offset(0f, yy),
                                Offset(size.width, yy),
                                strokeWidth = 1f
                            )
                        }

                        val fast = details?.optDouble("fast", Double.NaN) ?: Double.NaN
                        val slow = details?.optDouble("slow", Double.NaN) ?: Double.NaN

                        if (fast.isFinite() && fast in minPrice..maxPrice) {
                            val yy = y(fast)
                            drawLine(Blue, Offset(0f, yy), Offset(size.width, yy), 2f)
                        }
                        if (slow.isFinite() && slow in minPrice..maxPrice) {
                            val yy = y(slow)
                            drawLine(Color.White.copy(alpha = 0.85f), Offset(0f, yy), Offset(size.width, yy), 1.5f)
                        }

                        candles.forEachIndexed { index, candle ->
                            val x = slot * index + slot / 2f
                            val bullish = candle.close >= candle.open
                            val candleColor = if (bullish) Green else Red
                            val highY = y(candle.high)
                            val lowY = y(candle.low)
                            val openY = y(candle.open)
                            val closeY = y(candle.close)

                            drawLine(
                                candleColor,
                                Offset(x, highY),
                                Offset(x, lowY),
                                strokeWidth = 1.5f
                            )

                            val top = minOf(openY, closeY)
                            val bodyHeight = (kotlin.math.abs(closeY - openY)).coerceAtLeast(2f)
                            drawRect(
                                candleColor,
                                Offset(x - bodyWidth / 2f, top),
                                Size(bodyWidth, bodyHeight)
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            "Bullish" to Green,
                            "Bearish" to Red,
                            "Fast MA" to Blue,
                            "Slow MA" to Color.White
                        ).forEach { (label, tint) ->
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(tint.copy(alpha = 0.09f))
                                    .border(1.dp, tint.copy(alpha = 0.20f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 5.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    Modifier.size(6.dp).clip(CircleShape).background(tint)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(label, color = Muted, fontSize = 8.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                        }
                    }

                    Spacer(Modifier.height(17.dp))
                    Divider(color = Color.White.copy(alpha = 0.18f))
                    Spacer(Modifier.height(13.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (isSmc) "SMC ENGINE READINGS" else "TECHNICAL INDICATORS",
                                color = Cyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.1.sp
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                if (isSmc) "SMART MONEY" else "ENGINE DATA",
                                color = Muted,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            if (isSmc) "Market bias, structure and directional scores"
                            else "Moving averages, momentum and signal confirmation",
                            color = Muted,
                            fontSize = 10.sp
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    if (isSmc) {
                        ChartIndicator(
                            "MARKET BIAS",
                            details?.optString("bias", "N/A") ?: "N/A",
                            Blue,
                            Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ChartIndicator(
                                "BULLISH SCORE",
                                details?.optString("bullish_score", "N/A") ?: "N/A",
                                Green,
                                Modifier.weight(1f)
                            )
                            ChartIndicator(
                                "BEARISH SCORE",
                                details?.optString("bearish_score", "N/A") ?: "N/A",
                                Red,
                                Modifier.weight(1f)
                            )
                        }
                        ChartIndicator(
                            "MARKET STRUCTURE",
                            details?.optString("market_structure", "N/A") ?: "N/A",
                            Color.White,
                            Modifier.fillMaxWidth()
                        )
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ChartIndicator("FAST MA · 5", reading("fast"), Blue, Modifier.weight(1f))
                            ChartIndicator("SLOW MA · 20", reading("slow"), Color.White, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ChartIndicator("STOCHASTIC · 14", reading("stoch"), Gold, Modifier.weight(1f))
                            ChartIndicator("MACD", reading("macd"), if ((details?.optDouble("macd", 0.0) ?: 0.0) >= (details?.optDouble("macd_signal", 0.0) ?: 0.0)) Green else Red, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ChartIndicator("MACD SIGNAL", reading("macd_signal"), Cyan, Modifier.weight(1f))
                            if (result.strategy.contains("Heiken", ignoreCase = true)) {
                                ChartIndicator(
                                    "HEIKEN ASHI",
                                    details?.optString("heiken_ashi", "N/A") ?: "N/A",
                                    when (details?.optString("heiken_ashi")) {
                                        "BULLISH" -> Green
                                        "BEARISH" -> Red
                                        else -> Gold
                                    },
                                    Modifier.weight(1f)
                                )
                            } else {
                                ChartIndicator("WCE SIGNAL", result.signal, when (result.signal) {
                                    "BUY" -> Green
                                    "SELL" -> Red
                                    else -> Gold
                                }, Modifier.weight(1f))
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(13.dp))
                            .background(Blue.copy(alpha = 0.10f))
                            .border(1.dp, Blue.copy(alpha = 0.22f), RoundedCornerShape(13.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = Cyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(9.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "UNDERSTANDING INDICATORS",
                                color = Cyan,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                "These values are technical readings supplied by the WCE engine. They describe market conditions and signal inputs; they are not win-probability predictions or guarantees of a trade outcome.",
                                color = Muted,
                                fontSize = 10.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
fun marketPairSearchText(pair: String): String {
    val names = mapOf(
        "EUR" to "Euro", "USD" to "US Dollar American Dollar",
        "GBP" to "British Pound", "JPY" to "Japanese Yen",
        "AUD" to "Australian Dollar", "CAD" to "Canadian Dollar",
        "CHF" to "Swiss Franc", "NZD" to "New Zealand Dollar",
        "RUB" to "Russian Ruble", "HUF" to "Hungarian Forint",
        "NOK" to "Norwegian Krone", "BRL" to "Brazilian Real",
        "INR" to "Indian Rupee", "PKR" to "Pakistani Rupee",
        "MXN" to "Mexican Peso", "IDR" to "Indonesian Rupiah",
        "PHP" to "Philippine Peso", "EGP" to "Egyptian Pound",
        "ARS" to "Argentine Peso", "BDT" to "Bangladeshi Taka",
        "DZD" to "Algerian Dinar", "THB" to "Thai Baht",
        "VND" to "Vietnamese Dong", "MYR" to "Malaysian Ringgit",
        "SGD" to "Singapore Dollar", "CNH" to "Chinese Yuan",
        "COP" to "Colombian Peso", "CLP" to "Chilean Peso",
        "GOLD" to "Gold", "SILVER" to "Silver",
        "OIL" to "Oil", "BRENT" to "Brent Oil"
    )
    val codes = pair.removeSuffix(" OTC").split("/")
    return (listOf(pair) + codes.map { names[it] ?: it }).joinToString(" ")
}


@Composable
fun AutoExecutionPanel(
    engineConnected: Boolean,
    market: Int,
    strategy: String,
    asset: String,
    expiry: Int
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings = remember { loadAutoExecutionRiskSettings(context) }
    var execution by remember { mutableStateOf<JSONObject?>(null) }
    var guard by remember { mutableStateOf<JSONObject?>(null) }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    suspend fun refresh() {
        execution = SignalApi.loadExecutionStatus(context)
        guard = SignalApi.loadDisciplineStatus(context)
    }

    LaunchedEffect(engineConnected) {
        if (engineConnected) {
            while (true) {
                try {
                    refresh()
                } catch (e: Exception) {
                    message = e.message ?: "Status refresh failed."
                }
                delay(3000)
            }
        }
    }

    val active = execution?.optBoolean("running", false) == true ||
        guard?.optBoolean("active", false) == true
    val locked = guard?.optBoolean("locked", false) == true
    val order = guard?.optString("open_order_id").orEmpty()
    val remaining = guard?.optInt("remaining_lock_seconds", 0) ?: 0
    val countdown = "%02d:%02d:%02d".format(
        remaining / 3600, (remaining % 3600) / 60, remaining % 60
    )
    val valid = settings.fixedStake > 0 &&
        settings.startingBalance > 0 &&
        settings.targetBalance > settings.startingBalance &&
        settings.fixedStake <= settings.startingBalance
    val canStart = engineConnected && SecureKeyStore.isPaired(context) &&
        market == 1 && asset.endsWith("OTC", true) &&
        !active && !locked && !busy && valid

    LiquidGlassSurface {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Text("AUTO EXECUTION", color = if (WceDarkTheme) Color.White else Navy,
                fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(
                "DEMO OTC ONLY • MANUAL ASSET SELECTION",
                color = Muted, fontSize = 9.sp
            )
            Text(
                "Status: " + when {
                    locked -> "FIVE-HOUR LOCK"
                    order.isNotBlank() && order != "null" -> "ORDER OPEN • WAITING FOR SETTLEMENT"
                    active -> execution?.optString("status", "RUNNING") ?: "RUNNING"
                    else -> guard?.optString("status", "NOT STARTED") ?: "NOT STARTED"
                },
                color = if (locked) Gold else Muted, fontSize = 11.sp
            )
            if (locked) Text("Restart available in $countdown", color = Gold, fontSize = 12.sp)
            if (!valid) Text(
                "Set a valid fixed stake and target balance in Settings.",
                color = Gold, fontSize = 10.sp
            )
            if (market != 1 || !asset.endsWith("OTC", true)) {
                Text("Select an OTC asset before starting.", color = Gold, fontSize = 10.sp)
            }
            Text(
                "Selected: $asset • ${expiry}m • ${strategy.uppercase()}",
                color = Muted, fontSize = 10.sp
            )
            Text(
                "Balance: ₦${"%,.0f".format(settings.startingBalance)}  " +
                "Target: ₦${"%,.0f".format(settings.targetBalance)}  " +
                "Stake: ₦${"%,.0f".format(settings.fixedStake)}",
                color = Muted, fontSize = 10.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        scope.launch {
                            busy = true
                            message = ""
                            try {
                                SignalApi.startExecutionSession(
                                    context, strategy, asset, expiry,
                                    settings.startingBalance,
                                    settings.targetBalance,
                                    settings.fixedStake
                                )
                                refresh()
                            } catch (e: Exception) {
                                message = e.message ?: "Start failed."
                            } finally {
                                busy = false
                            }
                        }
                    },
                    enabled = canStart,
                    modifier = Modifier.weight(1f)
                ) { Text(if (busy) "PLEASE WAIT" else "START DEMO") }

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            busy = true
                            message = ""
                            try {
                                SignalApi.stopExecution(context)
                                refresh()
                            } catch (e: Exception) {
                                message = e.message ?: "Stop failed."
                            } finally {
                                busy = false
                            }
                        }
                    },
                    enabled = active && !busy,
                    modifier = Modifier.weight(1f)
                ) { Text("STOP") }
            }
            if (!engineConnected) Text("Connect the Termux engine first.", color = Muted, fontSize = 10.sp)
            if (message.isNotBlank()) Text(message, color = Red, fontSize = 10.sp)
        }
    }
}
