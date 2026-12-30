package com.wce.intelligence

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

@Composable
fun PairingScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var accessKey by remember { mutableStateOf("") }
    var paired by remember { mutableStateOf(SecureKeyStore.isPaired(context)) }
    var checking by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf(if (paired) "Secure key is saved on this device" else "No Android key paired") }

    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("SECURITY CENTRE", color = Cyan, fontSize = 11.sp)
        Text("Secure Pairing", color = WceTextColor, fontSize = 27.sp)
        Text("Connect this app to your private Termux engine.", color = Muted, fontSize = 13.sp)

        LiquidGlassSurface {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Security, null, tint = Green)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(if (paired) "ANDROID KEY SAVED" else "PAIRING REQUIRED", color = WceTextColor)
                    Text(message, color = Muted, fontSize = 11.sp)
                }
            }

            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = accessKey,
                onValueChange = { accessKey = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Private Android access key") },
                placeholder = { Text("Paste key from Termux") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                enabled = !checking,
                shape = RoundedCornerShape(13.dp)
            )

            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    if (accessKey.isNotBlank() && !checking) {
                        checking = true
                        message = "Verifying key with Termux..."
                        scope.launch {
                            val valid = withContext(Dispatchers.IO) {
                                var connection: HttpURLConnection? = null
                                try {
                                    connection = URL("http://127.0.0.1:8765/api/cooldowns")
                                        .openConnection() as HttpURLConnection
                                    connection.requestMethod = "GET"
                                    connection.setRequestProperty("X-WCE-App-Key", accessKey.trim())
                                    connection.connectTimeout = 5000
                                    connection.readTimeout = 5000
                                    connection.responseCode == 200
                                } catch (_: Exception) {
                                    false
                                } finally {
                                    connection?.disconnect()
                                }
                            }

                            if (valid) {
                                SecureKeyStore.save(context, accessKey.trim())
                                paired = true
                                message = "Key verified and stored securely"
                                accessKey = ""
                            } else {
                                message = "Verification failed. Check the key and ensure Termux engine is running."
                            }
                            checking = false
                        }
                    }
                },
                enabled = accessKey.isNotBlank() && !checking,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(13.dp)
            ) {
                Icon(Icons.Default.Lock, null)
                Spacer(Modifier.width(8.dp))
                Text(if (checking) "Verifying..." else "Verify & Pair")
            }

            if (paired) {
                OutlinedButton(
                    onClick = {
                        SecureKeyStore.clear(context)
                        paired = false
                        message = "Android key removed from this device"
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(13.dp)
                ) {
                    Icon(Icons.Default.LinkOff, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Disconnect & Remove Key")
                }
            }
        }

        LiquidGlassSurface {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Lock, null, tint = Green)
                Spacer(Modifier.width(10.dp))
                Text("AES-GCM encryption · Android Keystore", color = WceTextColor, fontSize = 12.sp)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Your key is encrypted on this device. It is not included in the APK or uploaded to GitHub.",
                color = Muted,
                fontSize = 11.sp
            )
        }
    }
}
