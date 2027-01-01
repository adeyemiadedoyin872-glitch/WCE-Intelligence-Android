package com.wce.intelligence

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val AUTO_SETTINGS_STORE = "wce_auto_execution_settings"

data class AutoExecutionRiskSettings(
    val fixedStake: Double = 0.0,
    val startingBalance: Double = 30000.0,
    val targetBalance: Double = 0.0
)

fun loadAutoExecutionRiskSettings(context: Context): AutoExecutionRiskSettings {
    val prefs = context.getSharedPreferences(AUTO_SETTINGS_STORE, Context.MODE_PRIVATE)
    return AutoExecutionRiskSettings(
        prefs.getString("fixed_stake", "0")?.toDoubleOrNull() ?: 0.0,
        prefs.getString("starting_balance", "30000")?.toDoubleOrNull() ?: 30000.0,
        prefs.getString("target_balance", "0")?.toDoubleOrNull() ?: 0.0
    )
}

fun saveAutoExecutionRiskSettings(context: Context, settings: AutoExecutionRiskSettings) {
    context.getSharedPreferences(AUTO_SETTINGS_STORE, Context.MODE_PRIVATE).edit()
        .putString("fixed_stake", settings.fixedStake.toString())
        .putString("starting_balance", settings.startingBalance.toString())
        .putString("target_balance", settings.targetBalance.toString())
        .apply()
}

@Composable
fun AutoExecutionRiskSettingsCard() {
    val context = LocalContext.current
    val initial = remember { loadAutoExecutionRiskSettings(context) }

    var stake by remember { mutableStateOf(if (initial.fixedStake > 0) initial.fixedStake.toString() else "") }
    var starting by remember { mutableStateOf(initial.startingBalance.toString()) }
    var target by remember { mutableStateOf(if (initial.targetBalance > 0) initial.targetBalance.toString() else "") }
    var saved by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Enter your stake and target balance.") }

    val stakeValue = stake.toDoubleOrNull()
    val startingValue = starting.toDoubleOrNull()
    val targetValue = target.toDoubleOrNull()

    val valid = stakeValue != null && startingValue != null && targetValue != null &&
        stakeValue > 0 && startingValue > 0 &&
        targetValue > startingValue && stakeValue <= startingValue

    LiquidGlassSurface {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "AUTOMATIC EXECUTION SETTINGS",
                color = WceTextColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                "Configure your session before enabling automatic execution.",
                color = Muted,
                fontSize = 11.sp
            )

            OutlinedTextField(
                value = stake,
                onValueChange = { stake = it; saved = false },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Fixed stake per trade") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )

            OutlinedTextField(
                value = starting,
                onValueChange = { starting = it; saved = false },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Starting balance") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )

            OutlinedTextField(
                value = target,
                onValueChange = { target = it; saved = false },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Target balance") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )

            Text("SESSION SAFETY LIMITS", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text("Maximum trades: 15", color = WceTextColor, fontSize = 12.sp)
            Text("Maximum consecutive losses: 4", color = WceTextColor, fontSize = 12.sp)
            Text("Rest after a limit: 5 hours", color = WceTextColor, fontSize = 12.sp)

            if (!valid) {
                Text(
                    "Stake and balance must be positive. Stake cannot exceed starting balance, and target must exceed starting balance.",
                    color = Red,
                    fontSize = 10.sp
                )
            }

            Button(
                onClick = {
                    saveAutoExecutionRiskSettings(
                        context,
                        AutoExecutionRiskSettings(stakeValue!!, startingValue!!, targetValue!!)
                    )
                    saved = true
                    message = "Risk settings saved successfully."
                },
                enabled = valid && !saved,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Blue)
            ) {
                Text("SAVE SETTINGS", color = androidx.compose.ui.graphics.Color.White, fontWeight = FontWeight.Bold)
            }

            Text(message, color = if (saved) Green else Muted, fontSize = 10.sp)
        }
    }
}
