package com.wce.intelligence

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Navy = Color(0xFF071426)
private val Blue = Color(0xFF268BFF)
private val Green = Color(0xFF22C982)
private val Red = Color(0xFFFF5268)
private val Glass = Color(0xFF142A43)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { WceApp() }
    }
}

@Composable
fun WceApp() {
    var page by remember { mutableStateOf("Home") }
    MaterialTheme(colorScheme = darkColorScheme(
        primary = Blue, secondary = Green, background = Navy, surface = Glass
    )) {
        Scaffold(
            containerColor = Navy,
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF0C1D31)) {
                    val items = listOf(
                        "Home" to Icons.Default.Home,
                        "Charts" to Icons.Default.ShowChart,
                        "Analytics" to Icons.Default.Analytics,
                        "Journal" to Icons.Default.MenuBook,
                        "Settings" to Icons.Default.Settings
                    )
                    items.forEach { (name, icon) ->
                        NavigationBarItem(
                            selected = page == name,
                            onClick = { page = name },
                            icon = { Icon(icon, contentDescription = name) },
                            label = { Text(name) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Blue,
                                selectedTextColor = Color.White,
                                indicatorColor = Blue.copy(alpha = .16f),
                                unselectedIconColor = Color.LightGray,
                                unselectedTextColor = Color.LightGray
                            )
                        )
                    }
                }
            }
        ) { padding ->
            AnimatedContent(
                targetState = page,
                modifier = Modifier.padding(padding),
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "page-transition"
            ) { current ->
                when (current) {
                    "Home" -> HomeScreen()
                    "Charts" -> PlaceholderScreen("Charts", "Live charts and asset selection")
                    "Analytics" -> PlaceholderScreen("Analytics", "Daily, monthly and yearly performance")
                    "Journal" -> PlaceholderScreen("Permanent Journal", "All completed trades, across every season")
                    else -> PlaceholderScreen("Settings", "Connection, engine and system settings")
                }
            }
        }
    }
}

@Composable
fun HomeScreen() {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF0A203A), Navy))
        ),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("WCE", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text("INTELLIGENCE", color = Blue, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("Control Centre", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Text("Your trading intelligence workspace", color = Color.LightGray)
        }
        item {
            GlassPanel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CloudOff, null, tint = Red)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Termux engine", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("Not connected yet", color = Red, fontSize = 13.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    Text("INACTIVE", color = Red, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Spacer(Modifier.height(14.dp))
                Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.PlayArrow, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Start engine — connection required")
                }
                Text("The app is not connected to your Termux engine yet.", color = Color.LightGray, fontSize = 12.sp)
            }
        }
        item {
            GlassPanel {
                Text("SIGNAL WORKSPACE", color = Blue, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Text("Strategy: Original WCE  •  Market: OTC", color = Color.White)
                Text("Asset: Select after engine connection", color = Color.LightGray)
                Text("Expiry: Select after engine connection", color = Color.LightGray)
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.HourglassEmpty, null, tint = Color.Yellow)
                    Spacer(Modifier.width(8.dp))
                    Text("WAIT", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                }
            }
        }
        item {
            GlassPanel {
                Text("CORE MODULES", color = Blue, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Text("Original WCE   •   Heiken Ashi WCE   •   SMC", color = Color.White)
                Text("One shared engine for the app and Telegram.", color = Color.LightGray, fontSize = 12.sp)
            }
        }
        item {
            Text("Charts, analytics, permanent journal and settings are being prepared.", color = Color.LightGray, fontSize = 12.sp)
        }
    }
}

@Composable
fun GlassPanel(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = Glass.copy(alpha = .78f),
        tonalElevation = 8.dp,
        shadowElevation = 8.dp
    ) {
        Column(Modifier.padding(18.dp), content = content)
    }
}

@Composable
fun PlaceholderScreen(title: String, description: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text(description, color = Color.LightGray)
        Spacer(Modifier.height(18.dp))
        Text("Under development", color = Blue, fontWeight = FontWeight.SemiBold)
    }
}
