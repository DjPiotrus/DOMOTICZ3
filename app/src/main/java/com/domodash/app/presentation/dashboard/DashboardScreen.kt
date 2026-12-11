package com.domodash.app.presentation.dashboard

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.domodash.app.data.local.ServerConfig
import com.domodash.app.domain.model.Device
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun DashboardScreen(viewModel: DashboardViewModel) {
    val allDevices by viewModel.devices.collectAsState()
    val onlyFavorites by viewModel.onlyFavorites.collectAsState()
    val isConnected by viewModel.isConnected.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val serverConfig by viewModel.serverConfig.collectAsState()
    val isScreenDimmed by viewModel.isScreenDimmed.collectAsState()

    var showSettingsDialog by remember { mutableStateOf(false) }

    // Dynamiczna zmiana jasności okna Androida przy trybie wygaszacza
    val context = LocalContext.current
    LaunchedEffect(isScreenDimmed) {
        val window = (context as? Activity)?.window ?: return@LaunchedEffect
        val params = window.attributes
        params.screenBrightness = if (isScreenDimmed) 0.01f else -1.0f
        window.attributes = params
    }

    val displayedDevices = remember(allDevices, onlyFavorites) {
        if (onlyFavorites) allDevices.filter { it.isFavorite } else allDevices
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInteropFilter {
                viewModel.onUserOrMotionActivity()
                false
            }
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF121212)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                TopStatusBar(
                    isConnected = isConnected,
                    onlyFavorites = onlyFavorites,
                    wakeOnMotionEnabled = serverConfig.wakeOnMotionEnabled,
                    onToggleFavorites = { viewModel.toggleFavoritesFilter() },
                    onOpenSettings = {
                        viewModel.onUserOrMotionActivity()
                        showSettingsDialog = true
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (displayedDevices.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (isConnected) "Brak urządzeń do wyświetlenia" else "Brak połączenia z Domoticzem",
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = errorMessage ?: "Sprawdź adres IP serwera w ustawieniach (⚙️)",
                                color = Color.Gray,
                                fontSize = 16.sp
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 220.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(displayedDevices, key = { "${it::class.simpleName}_${it.idx}" }) { device ->
                            when (device) {
                                is Device.Switch -> SwitchTile(
                                    device = device,
                                    onClick = { viewModel.toggleSwitch(device) }
                                )
                                is Device.Thermostat -> ThermostatTile(
                                    device = device,
                                    onIncrease = { viewModel.changeThermostatSetpoint(device, +0.5) },
                                    onDecrease = { viewModel.changeThermostatSetpoint(device, -0.5) }
                                )
                                is Device.Scene -> SceneTile(
                                    device = device,
                                    onClick = { viewModel.triggerScene(device) }
                                )
                                is Device.Sensor -> SensorTile(device = device)
                            }
                        }
                    }
                }
            }
        }

        // Czarny wygaszacz OLED (Wake-on-Motion) z dyskretnym zegarem
        AnimatedVisibility(
            visible = isScreenDimmed,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            DimmedScreenOverlay(onWakeUp = { viewModel.onUserOrMotionActivity() })
        }
    }

    if (showSettingsDialog) {
        SettingsDialog(
            currentConfig = serverConfig,
            onDismiss = { showSettingsDialog = false },
            onSave = { url, user, pass, wakeMotion, dimTimeout, sensitivity ->
                viewModel.saveServerSettings(url, user, pass, wakeMotion, dimTimeout, sensitivity)
                showSettingsDialog = false
            }
        )
    }
}

@Composable
fun DimmedScreenOverlay(onWakeUp: () -> Unit) {
    var currentTime by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val formatter = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            currentTime = formatter.format(Date())
            delay(5000)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.94f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onWakeUp() },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = currentTime,
                fontSize = 84.sp,
                fontWeight = FontWeight.Light,
                color = Color.White.copy(alpha = 0.25f)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Podejdź lub dotknij, aby wybudzić",
                fontSize = 16.sp,
                color = Color.White.copy(alpha = 0.18f)
            )
        }
    }
}

@Composable
fun SwitchTile(device: Device.Switch, onClick: () -> Unit) {
    val backgroundColor by animateColorAsState(
        targetValue = if (device.isOn) Color(0xFFF59E0B) else Color(0xFF1E1E24),
        label = "TileColor"
    )
    val contentColor = if (device.isOn) Color.Black else Color.White

    Box(
        modifier = Modifier
            .height(160.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(backgroundColor)
            .clickable { onClick() }
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (device.isOn) Icons.Rounded.Lightbulb else Icons.Rounded.LightbulbOutline,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = if (device.isOn) "ON" else "OFF",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = contentColor.copy(alpha = 0.85f)
                )
            }
            Text(
                text = device.name,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ThermostatTile(
    device: Device.Thermostat,
    onIncrease: () -> Unit,
    onDecrease: () -> Unit
) {
    Box(
        modifier = Modifier
            .height(160.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF1E293B))
            .padding(18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Thermostat,
                    contentDescription = null,
                    tint = Color(0xFF38BDF8),
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = "${String.format(Locale.US, "%.1f", device.currentSetpoint)}°C",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Text(
                text = device.name,
                fontSize = 18.sp,
                color = Color.LightGray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FilledTonalButton(
                    onClick = onDecrease,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("- 0.5°", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                FilledTonalButton(
                    onClick = onIncrease,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("+ 0.5°", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun SceneTile(device: Device.Scene, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(160.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF272732))
            .clickable { onClick() }
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayCircleFilled,
                contentDescription = null,
                tint = Color(0xFFA855F7),
                modifier = Modifier.size(42.dp)
            )
            Text(
                text = device.name,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SensorTile(device: Device.Sensor) {
    Box(
        modifier = Modifier
            .height(160.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF1E1E24))
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                imageVector = Icons.Rounded.Sensors,
                contentDescription = null,
                tint = Color(0xFF10B981),
                modifier = Modifier.size(38.dp)
            )
            Text(
                text = device.displayValue,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = device.name,
                fontSize = 18.sp,
                color = Color.Gray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TopStatusBar(
    isConnected: Boolean,
    onlyFavorites: Boolean,
    wakeOnMotionEnabled: Boolean,
    onToggleFavorites: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "DomoDash",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.width(20.dp))
            FilterChip(
                selected = onlyFavorites,
                onClick = onToggleFavorites,
                label = { Text("Ulubione", fontSize = 15.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = if (onlyFavorites) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (wakeOnMotionEnabled) {
                Icon(
                    imageVector = Icons.Rounded.Visibility,
                    contentDescription = "Wake-on-Motion aktywne",
                    tint = Color(0xFF38BDF8),
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(14.dp))
            }

            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (isConnected) Color(0xFF10B981) else Color(0xFFEF4444))
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isConnected) "Domoticz Online" else "Offline",
                color = Color.LightGray,
                fontSize = 16.sp
            )
            Spacer(modifier = Modifier.width(16.dp))
            IconButton(onClick = onOpenSettings) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Ustawienia",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Composable
fun SettingsDialog(
    currentConfig: ServerConfig,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Boolean, Int, Int) -> Unit
) {
    var url by remember { mutableStateOf(currentConfig.baseUrl) }
    var user by remember { mutableStateOf(currentConfig.username) }
    var pass by remember { mutableStateOf(currentConfig.password) }
    var wakeOnMotion by remember { mutableStateOf(currentConfig.wakeOnMotionEnabled) }
    var dimTimeout by remember { mutableStateOf(currentConfig.dimTimeoutSeconds.toString()) }
    var sensitivity by remember { mutableFloatStateOf(currentConfig.motionSensitivity.toFloat()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Konfiguracja DomoDash") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Adres URL (np. http://192.168.1.50:8080/)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = user,
                    onValueChange = { user = it },
                    label = { Text("Użytkownik (Basic Auth - opcjonalnie)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pass,
                    onValueChange = { pass = it },
                    label = { Text("Hasło (opcjonalnie)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Wybudzanie kamerą (Wake-on-Motion)")
                    Switch(checked = wakeOnMotion, onCheckedChange = { wakeOnMotion = it })
                }

                if (wakeOnMotion) {
                    OutlinedTextField(
                        value = dimTimeout,
                        onValueChange = { dimTimeout = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Czas do wygaszenia ekranu (sekundy)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Column {
                        Text("Czułość wykrywania ruchu: ${sensitivity.toInt()}%")
                        Slider(
                            value = sensitivity,
                            onValueChange = { sensitivity = it },
                            valueRange = 5f..95f
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val timeoutSec = dimTimeout.toIntOrNull() ?: 30
                    onSave(url, user, pass, wakeOnMotion, timeoutSec, sensitivity.toInt())
                }
            ) {
                Text("Zapisz")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Anuluj")
            }
        }
    )
}
