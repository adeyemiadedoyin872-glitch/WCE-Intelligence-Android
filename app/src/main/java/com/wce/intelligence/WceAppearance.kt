package com.wce.intelligence

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

var WceDarkTheme by mutableStateOf(true)

val WceTextColor: Color
    get() = if (WceDarkTheme) Color.White else Color(0xFF142B43)

val WceSecondaryText: Color
    get() = if (WceDarkTheme) Color(0xFFB5CBE0) else Color(0xFF526A82)

val WceGlassColor: Color
    get() = if (WceDarkTheme) Color(0xFF1B3856) else Color(0xFFEAF3FC)

val WceBackgroundColor: Color
    get() = if (WceDarkTheme) Color(0xFF08182B) else Color(0xFFF1F6FC)

fun loadWceTheme(context: android.content.Context): Boolean {
    return context.getSharedPreferences("wce_appearance_settings", android.content.Context.MODE_PRIVATE)
        .getBoolean("dark_theme", true)
}

fun saveWceTheme(context: android.content.Context, dark: Boolean) {
    context.getSharedPreferences("wce_appearance_settings", android.content.Context.MODE_PRIVATE)
        .edit()
        .putBoolean("dark_theme", dark)
        .apply()
}
