package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.crypto.CryptoEngine
import com.example.db.MessageEntity
import com.example.db.SecureVaultDatabase
import com.example.db.SecureMessengerRepository
import com.example.ui.theme.*
import com.example.viewmodel.SecureMessengerViewModel
import com.example.viewmodel.SecureMessengerViewModelFactory
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize Room Database & Repository
        val db = SecureVaultDatabase.getDatabase(this)
        val repository = SecureMessengerRepository(db.messageDao())

        // Setup ViewModel
        val viewModel = ViewModelProvider(
            this,
            SecureMessengerViewModelFactory(repository)
        )[SecureMessengerViewModel::class.java]

        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize()
                ) { innerPadding ->
                    SecureMessengerApp(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

enum class Tab {
    VPN, CHAT, VAULT
}

@Composable
fun SecureMessengerApp(
    viewModel: SecureMessengerViewModel,
    modifier: Modifier = Modifier
) {
    var currentTab by remember { mutableStateOf(Tab.CHAT) }
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val isVpnActive by viewModel.isVpnActive.collectAsStateWithLifecycle()
    val vpnIp by viewModel.vpnIpAddress.collectAsStateWithLifecycle()

    val currentFingerprint = if (activeUser == "Alice") viewModel.aliceFingerprint else viewModel.bobFingerprint

    val configuration = LocalConfiguration.current
    val isWideScreen = configuration.screenWidthDp >= 720

    if (isWideScreen) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .background(SlateDarkBg)
                .drawBehind {
                    // Mesh Gradient Background Decoration - Top Left Indigo glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x266366F1), Color.Transparent),
                            center = Offset(-size.width * 0.1f, -size.height * 0.05f),
                            radius = size.width * 0.95f
                        ),
                        radius = size.width * 0.95f,
                        center = Offset(-size.width * 0.1f, -size.height * 0.05f)
                    )
                    // Mesh Gradient Background Decoration - Bottom Right Cyan glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x2606B6D4), Color.Transparent),
                            center = Offset(size.width * 1.1f, size.height * 1.05f),
                            radius = size.width * 0.85f
                        ),
                        radius = size.width * 0.85f,
                        center = Offset(size.width * 1.1f, size.height * 1.05f)
                    )
                }
        ) {
            // --- SIDE NAVIGATION RAIL FOR PC ---
            SecureNavigationRail(
                currentTab = currentTab,
                onTabSelected = { currentTab = it },
                activeUser = activeUser,
                onSwitchUser = { viewModel.switchActiveUser() }
            )

            // Right side column
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                // --- GLOBAL ENCRYPTED HEADER ---
                HeaderSection(
                    activeUser = activeUser,
                    currentFingerprint = currentFingerprint,
                    isVpnActive = isVpnActive,
                    vpnIp = vpnIp,
                    onSwitchUser = { viewModel.switchActiveUser() },
                    onToggleVpn = { viewModel.toggleVpn() }
                )

                // --- ACTIVE VIEWPORT (TABS) ---
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when (currentTab) {
                        Tab.VPN -> VpnControlView(viewModel, isWideScreen = true)
                        Tab.CHAT -> ChatView(viewModel, isWideScreen = true)
                        Tab.VAULT -> VaultView(viewModel, isWideScreen = true)
                    }
                }
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(SlateDarkBg)
                .drawBehind {
                    // Mesh Gradient Background Decoration - Top Left Indigo glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x266366F1), Color.Transparent),
                            center = Offset(-size.width * 0.1f, -size.height * 0.05f),
                            radius = size.width * 0.95f
                        ),
                        radius = size.width * 0.95f,
                        center = Offset(-size.width * 0.1f, -size.height * 0.05f)
                    )
                    // Mesh Gradient Background Decoration - Bottom Right Cyan glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x2606B6D4), Color.Transparent),
                            center = Offset(size.width * 1.1f, size.height * 1.05f),
                            radius = size.width * 0.85f
                        ),
                        radius = size.width * 0.85f,
                        center = Offset(size.width * 1.1f, size.height * 1.05f)
                    )
                }
        ) {
            // --- 1. GLOBAL ENCRYPTED HEADER ---
            HeaderSection(
                activeUser = activeUser,
                currentFingerprint = currentFingerprint,
                isVpnActive = isVpnActive,
                vpnIp = vpnIp,
                onSwitchUser = { viewModel.switchActiveUser() },
                onToggleVpn = { viewModel.toggleVpn() }
            )

            // --- 2. ACTIVE VIEWPORT (TABS) ---
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (currentTab) {
                    Tab.VPN -> VpnControlView(viewModel, isWideScreen = false)
                    Tab.CHAT -> ChatView(viewModel, isWideScreen = false)
                    Tab.VAULT -> VaultView(viewModel, isWideScreen = false)
                }
            }

            // --- 3. BOTTOM NAVIGATION ---
            SecureBottomNav(
                currentTab = currentTab,
                onTabSelected = { currentTab = it }
            )
        }
    }
}

@Composable
fun SecureNavigationRail(
    currentTab: Tab,
    onTabSelected: (Tab) -> Unit,
    activeUser: String,
    onSwitchUser: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxHeight()
            .width(100.dp)
            .padding(12.dp),
        colors = CardDefaults.cardColors(containerColor = GlassBgStrong),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, GlassBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // App Logo Icon
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(CyanAccent.copy(alpha = 0.15f))
                        .border(1.dp, CyanAccent.copy(alpha = 0.3f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = "Folder.1 Logo",
                        tint = CyanAccent,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                SecureRailItem(
                    icon = Icons.Default.Shield,
                    label = "VPN",
                    isActive = currentTab == Tab.VPN,
                    onClick = { onTabSelected(Tab.VPN) }
                )
                SecureRailItem(
                    icon = Icons.Default.Chat,
                    label = "CHAT",
                    isActive = currentTab == Tab.CHAT,
                    onClick = { onTabSelected(Tab.CHAT) }
                )
                SecureRailItem(
                    icon = Icons.Default.Folder,
                    label = "VAULT",
                    isActive = currentTab == Tab.VAULT,
                    onClick = { onTabSelected(Tab.VAULT) }
                )
            }

            // switch user bottom block
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(IndigoPrimary.copy(alpha = 0.15f))
                        .border(1.dp, IndigoPrimary.copy(alpha = 0.3f), CircleShape)
                        .clickable { onSwitchUser() }
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = activeUser.take(1).uppercase(),
                        color = CyanAccent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Text(
                    text = activeUser.uppercase(),
                    color = TextMuted,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun SecureRailItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val activeBgColor = CyanAccent.copy(alpha = 0.12f)
    val color = if (isActive) CyanAccent else TextMuted

    Box(
        modifier = Modifier
            .fillMaxWidth(0.85f)
            .clip(RoundedCornerShape(16.dp))
            .background(if (isActive) activeBgColor else Color.Transparent)
            .clickable { onClick() }
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = color,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                color = color,
                fontSize = 11.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
fun HeaderSection(
    activeUser: String,
    currentFingerprint: String,
    isVpnActive: Boolean,
    vpnIp: String,
    onSwitchUser: () -> Unit,
    onToggleVpn: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "Pulse")
    val alphaPulse by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "PulseAlpha"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        colors = CardDefaults.cardColors(containerColor = GlassBgStrong),
        border = BorderStroke(1.dp, GlassBorder),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Device Profile
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (isVpnActive) EmeraldSolid else SecureGold)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "TERMINAL: ",
                        color = TextMuted,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = activeUser.uppercase(),
                        color = IndigoLight,
                        fontSize = 14.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black
                    )
                }

                // HOT SWAP TRIGGER
                Button(
                    onClick = onSwitchUser,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GlassBgStrong,
                        contentColor = CyanAccent
                    ),
                    border = BorderStroke(1.dp, GlassBorder),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = "Switch profile",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        "SWITCH PERSONA",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // RSA E2E Key ID
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "RSA-2048 IDENTITY KEY FINGERPRINT",
                        color = TextMuted,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = currentFingerprint,
                        color = TextLight,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }

                // VPN Badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isVpnActive) EmeraldBgAccent else ErrorRed.copy(alpha = 0.1f))
                        .border(1.dp, if (isVpnActive) EmeraldBorderAccent else ErrorRed.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                        .clickable { onToggleVpn() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(
                                if (isVpnActive) EmeraldSolid.copy(alpha = alphaPulse)
                                else ErrorRed.copy(alpha = alphaPulse)
                            )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isVpnActive) "VPN: $vpnIp" else "VPN: UNPROTECTED",
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = if (isVpnActive) EmeraldAccent else ErrorRed
                    )
                }
            }
        }
    }
}

// --- TAB 1: VPN CONTROL VIEW ---
@Composable
fun VpnControlView(viewModel: SecureMessengerViewModel, isWideScreen: Boolean = false) {
    val isVpnActive by viewModel.isVpnActive.collectAsStateWithLifecycle()
    val serverLocation by viewModel.vpnServerLocation.collectAsStateWithLifecycle()
    val protocol by viewModel.vpnProtocol.collectAsStateWithLifecycle()
    val ipAddress by viewModel.vpnIpAddress.collectAsStateWithLifecycle()
    val latency by viewModel.vpnLatency.collectAsStateWithLifecycle()
    val uploadSpeed by viewModel.vpnUploadSpeed.collectAsStateWithLifecycle()
    val downloadSpeed by viewModel.vpnDownloadSpeed.collectAsStateWithLifecycle()
    val logs by viewModel.vpnTrafficLogs.collectAsStateWithLifecycle()

    val logListState = rememberLazyListState()

    // Auto-scroll linter/terminal logs to bottom when they change
    LaunchedEffect(logs.size) {
        if (logs.isNotEmpty()) {
            logListState.animateScrollToItem(logs.size - 1)
        }
    }

    if (isWideScreen) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // LEFT COLUMN: Controls & Speedometers
            Column(
                modifier = Modifier
                    .weight(1.2f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                VpnRouterSwitchCard(viewModel, isVpnActive, serverLocation)
                PeerGatewayCard(viewModel)
                VpnSpeedometersRow(uploadSpeed, downloadSpeed)
                VpnSpecsCard(ipAddress, protocol, isVpnActive, latency)
            }

            // RIGHT COLUMN: Terminal Logs (Full height monitor)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                VpnTerminalLogsCard(viewModel, logs, logListState, maxHeightDp = null)
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { VpnRouterSwitchCard(viewModel, isVpnActive, serverLocation) }
            item { PeerGatewayCard(viewModel) }
            item { VpnSpeedometersRow(uploadSpeed, downloadSpeed) }
            item { VpnSpecsCard(ipAddress, protocol, isVpnActive, latency) }
            item { VpnTerminalLogsCard(viewModel, logs, logListState, maxHeightDp = 180.dp) }
        }
    }
}

@Composable
fun VpnRouterSwitchCard(
    viewModel: SecureMessengerViewModel,
    isVpnActive: Boolean,
    serverLocation: String
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        colors = CardDefaults.cardColors(containerColor = GlassBgStrong),
        border = BorderStroke(1.dp, GlassBorder),
        shape = RoundedCornerShape(28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "CRYPTOGRAPHIC VPN ROUTER",
                color = TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            // GLOWING CANVAS BUTTON
            Box(
                modifier = Modifier
                    .size(130.dp)
                    .clickable { viewModel.toggleVpn() },
                contentAlignment = Alignment.Center
            ) {
                val glowColor = if (isVpnActive) CyanAccent else ErrorRed
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(glowColor.copy(alpha = 0.35f), Color.Transparent),
                            center = center,
                            radius = size.minDimension / 1.1f
                        )
                    )
                    drawCircle(
                        color = glowColor.copy(alpha = 0.12f),
                        radius = size.minDimension / 2.3f
                    )
                    drawCircle(
                        color = glowColor,
                        radius = size.minDimension / 2.3f,
                        style = Stroke(
                            width = 3.dp.toPx(),
                            pathEffect = if (isVpnActive) null else PathEffect.dashPathEffect(floatArrayOf(15f, 15f), 0f)
                        )
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = if (isVpnActive) Icons.Default.Shield else Icons.Default.Warning,
                        contentDescription = "VPN Lock Status",
                        tint = glowColor,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isVpnActive) "SECURE" else "BYPASSED",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        color = glowColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = if (isVpnActive) "TUNNEL ACTIVE ROUTING VIA:" else "WARNING: UNPROTECTED CHAT ROUTING",
                fontSize = 12.sp,
                color = if (isVpnActive) EmeraldAccent else SecureGold,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            if (isVpnActive) {
                Text(
                    text = serverLocation,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    color = TextLight,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

@Composable
fun PeerGatewayCard(viewModel: SecureMessengerViewModel) {
    val webSocketStatus by viewModel.webSocketStatus.collectAsStateWithLifecycle()
    val sessionKey by viewModel.sessionKey.collectAsStateWithLifecycle()
    var localSessionKey by remember(sessionKey) { mutableStateOf(sessionKey) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = GlassBgStrong),
        border = BorderStroke(1.dp, GlassBorder),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "REAL-TIME PEER GATEWAY",
                        color = TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        "Instant WebSocket Transmission",
                        color = TextLight,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Connection Status Chip
                val (statusText, statusColor) = when (webSocketStatus) {
                    "CONNECTED" -> "ONLINE" to EmeraldAccent
                    "CONNECTING" -> "CONNECTING" to SecureGold
                    else -> "OFFLINE" to ErrorRed
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(statusColor.copy(alpha = 0.12f))
                        .border(1.dp, statusColor.copy(alpha = 0.24f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = statusText,
                        color = statusColor,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "To establish an instant secure chat tunnel with another user, ensure both devices are set to the same SECURE CHANNEL ID below:",
                color = TextMuted,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = localSessionKey,
                    onValueChange = { localSessionKey = it },
                    label = { Text("SECURE CHANNEL ID", color = TextMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    textStyle = androidx.compose.ui.text.TextStyle(color = TextLight, fontFamily = FontFamily.Monospace, fontSize = 13.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanAccent,
                        unfocusedBorderColor = GlassBorder,
                        focusedContainerColor = SlateDeepBg.copy(alpha = 0.4f),
                        unfocusedContainerColor = SlateDeepBg.copy(alpha = 0.2f),
                        focusedLabelColor = CyanAccent,
                        unfocusedLabelColor = TextMuted
                    ),
                    shape = RoundedCornerShape(12.dp),
                    trailingIcon = {
                        if (localSessionKey != sessionKey) {
                            IconButton(
                                onClick = { viewModel.updateSessionKey(localSessionKey) }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Save Channel ID",
                                    tint = CyanAccent
                                )
                            }
                        }
                    }
                )

                Button(
                    onClick = { viewModel.connectWebSocket() },
                    colors = ButtonDefaults.buttonColors(containerColor = GlassBgStrong),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, GlassBorder),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Reconnect Gateway",
                        tint = TextLight,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun VpnSpeedometersRow(uploadSpeed: Double, downloadSpeed: Double) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Upload Card
        Card(
            modifier = Modifier.weight(1f),
            colors = CardDefaults.cardColors(containerColor = GlassBg),
            border = BorderStroke(1.dp, GlassBorder),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Upload", tint = CyanAccent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("SECURE OUT", color = TextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = String.format(Locale.US, "%.1f KB/s", uploadSpeed),
                    color = TextLight,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        // Download Card
        Card(
            modifier = Modifier.weight(1f),
            colors = CardDefaults.cardColors(containerColor = GlassBg),
            border = BorderStroke(1.dp, GlassBorder),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Download", tint = EmeraldAccent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("SECURE IN", color = TextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = String.format(Locale.US, "%.1f KB/s", downloadSpeed),
                    color = TextLight,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

@Composable
fun VpnSpecsCard(ipAddress: String, protocol: String, isVpnActive: Boolean, latency: Int) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = GlassBg),
        border = BorderStroke(1.dp, GlassBorder),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "CONNECTION TUNNEL SPECS",
                color = TextMuted,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))
            VpnSpecRow("ASSIGNED IP", ipAddress)
            VpnSpecRow("PROTOCOL", protocol)
            VpnSpecRow("TUNNEL PING", if (isVpnActive) "${latency}ms" else "N/A (EXPOSED)")
            VpnSpecRow("DATA PACKET INTEGRITY", "SHA-256 HMAC (VERIFIED)")
        }
    }
}

@Composable
fun VpnTerminalLogsCard(
    viewModel: SecureMessengerViewModel,
    logs: List<String>,
    logListState: androidx.compose.foundation.lazy.LazyListState,
    maxHeightDp: androidx.compose.ui.unit.Dp? = null
) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "CRYPTOGRAPHIC ROUTING LOGS",
                color = TextMuted,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = { viewModel.clearAll() }) {
                Icon(Icons.Default.Refresh, contentDescription = "Clear/Reset Logs", tint = TextMuted, modifier = Modifier.size(16.dp))
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        val boxModifier = Modifier
            .fillMaxWidth()
            .then(if (maxHeightDp != null) Modifier.height(maxHeightDp) else Modifier.fillMaxHeight())
            .clip(RoundedCornerShape(12.dp))
            .background(SlateDeepBg.copy(alpha = 0.6f))
            .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
            .padding(12.dp)

        Box(
            modifier = boxModifier
        ) {
            LazyColumn(
                state = logListState,
                modifier = Modifier.fillMaxSize()
            ) {
                items(logs) { log ->
                    val textColor = when {
                        log.startsWith("WARNING") -> SecureGold
                        log.startsWith("SYSTEM") -> CyanAccent
                        log.startsWith("OUTBOUND") || log.startsWith("FILE_XFER") -> EmeraldAccent
                        else -> EmeraldAccent
                    }
                    Text(
                        text = "> $log",
                        color = textColor,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun VpnSpecRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = TextMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
        Text(value, color = TextLight, fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
    }
}

// --- TAB 2: E2EE CHAT VIEW ---
@Composable
fun ChatView(viewModel: SecureMessengerViewModel, isWideScreen: Boolean = false) {
    val messages by viewModel.allMessages.collectAsStateWithLifecycle()
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val isVpnActive by viewModel.isVpnActive.collectAsStateWithLifecycle()

    var textInput by remember { mutableStateOf("") }
    val chatListState = rememberLazyListState()
    val keyboardController = LocalSoftwareKeyboardController.current

    // Auto scroll to latest message
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            chatListState.animateScrollToItem(messages.size - 1)
        }
    }

    val content = @Composable {
        Column(modifier = Modifier.fillMaxSize()) {
            // Live Chat list
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
            ) {
            if (messages.isEmpty()) {
                // Empty secure chat state
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "No secure messages",
                        tint = TextMuted.copy(alpha = 0.5f),
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "SECURE 2-PERSON TUNNEL",
                        color = TextLight,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Every packet is encrypted end-to-end using RSA-2048 identity keys before transit. Send your first tactical dispatch.",
                        color = TextMuted,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 16.sp
                    )
                }
            } else {
                LazyColumn(
                    state = chatListState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(messages) { message ->
                        val isSentByMe = message.sender == activeUser
                        ChatBubbleItem(
                            message = message,
                            isSentByMe = isSentByMe,
                            activeUser = activeUser,
                            viewModel = viewModel
                        )
                    }
                }
            }
        }

        // Tactical short dispatches shortcuts
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Rendezvous secure.", "Intel uploaded.", "Checking coordinates.", "Rotate keys immediately.").forEach { shortcut ->
                AssistChip(
                    onClick = { viewModel.sendMessage(shortcut) },
                    label = { Text(shortcut, fontSize = 11.sp, fontFamily = FontFamily.Monospace) },
                    colors = AssistChipDefaults.assistChipColors(
                        labelColor = TextLight,
                        containerColor = GlassBg
                    ),
                    border = BorderStroke(1.dp, GlassBorder)
                )
            }
        }

        // Bottom text bar
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            colors = CardDefaults.cardColors(containerColor = GlassBgStrong),
            border = BorderStroke(1.dp, GlassBorder),
            shape = RoundedCornerShape(32.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    placeholder = { Text("E2E encrypted transmission...", color = TextMuted, fontSize = 13.sp) },
                    colors = TextFieldDefaults.colors(
                        focusedTextColor = TextLight,
                        unfocusedTextColor = TextLight,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        if (textInput.isNotBlank()) {
                            viewModel.sendMessage(textInput)
                            textInput = ""
                            keyboardController?.hide()
                        }
                    }),
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = {
                        if (textInput.isNotBlank()) {
                            viewModel.sendMessage(textInput)
                            textInput = ""
                            keyboardController?.hide()
                        }
                    },
                    enabled = textInput.isNotBlank(),
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (textInput.isNotBlank()) IndigoPrimary else Color.Transparent)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send message",
                        tint = if (textInput.isNotBlank()) Color.White else TextMuted
                    )
                }
            }
        }
    }
    }

    if (isWideScreen) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = 760.dp)
                    .border(1.dp, GlassBorder.copy(alpha = 0.3f), RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                    .background(GlassBg.copy(alpha = 0.1f))
            ) {
                content()
            }
        }
    } else {
        content()
    }
}

@Composable
fun ChatBubbleItem(
    message: MessageEntity,
    isSentByMe: Boolean,
    activeUser: String,
    viewModel: SecureMessengerViewModel
) {
    var showCipherDetail by remember { mutableStateOf(false) }

    // Resolve text payload
    val decryptedText = remember(message, activeUser) {
        if (!message.isAttachment) {
            viewModel.decryptMessageText(message)
        } else {
            "📎 FILE TRANSFER: ${message.fileName}"
        }
    }

    val timeString = remember(message.timestamp) {
        SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(message.timestamp))
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isSentByMe) Alignment.End else Alignment.Start
    ) {
        // Sender info banner
        Text(
            text = "${message.sender.uppercase()} • $timeString",
            fontSize = 9.sp,
            color = TextMuted,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (isSentByMe) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.Top
        ) {
            if (!isSentByMe) {
                // Profile icon for recipient
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(GlassBgStrong)
                        .padding(2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = message.sender.take(1).uppercase(),
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp,
                        color = TextLight,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
            }

            // Main Message card
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isSentByMe) GlassIndigoAccent else GlassBg
                ),
                border = BorderStroke(
                    1.dp,
                    if (message.isAttachment) EmeraldBorderAccent
                    else if (isSentByMe) GlassBorderStrong
                    else GlassBorder
                ),
                shape = RoundedCornerShape(
                    topStart = 24.dp,
                    topEnd = 24.dp,
                    bottomStart = if (isSentByMe) 24.dp else 4.dp,
                    bottomEnd = if (isSentByMe) 4.dp else 24.dp
                ),
                modifier = Modifier
                    .widthIn(max = 280.dp)
                    .clickable { showCipherDetail = !showCipherDetail }
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    if (message.isAttachment) {
                        // FILE ATTACHMENT CARD BUBBLE
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Description, contentDescription = "File attachment", tint = EmeraldAccent, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = message.fileName ?: "payload.bin",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = EmeraldAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "E2E Encrypted Payload",
                                    fontSize = 10.sp,
                                    color = TextMuted,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Download control
                        if (!message.isDownloaded && message.recipient == activeUser) {
                            var isDownloading by remember { mutableStateOf(false) }
                            Button(
                                onClick = {
                                    isDownloading = true
                                    viewModel.downloadAndDecryptFile(message.id) {
                                        isDownloading = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSolid),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !isDownloading
                            ) {
                                if (isDownloading) {
                                    CircularProgressIndicator(color = SlateDarkBg, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Default.CloudDownload, contentDescription = "Download", tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("DECRYPT & DOWNLOAD", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White, fontFamily = FontFamily.Monospace)
                                }
                            }
                        } else if (message.isDownloaded || message.sender == activeUser) {
                            // Decrypted file viewer link
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(EmeraldBgAccent)
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = "Verified", tint = EmeraldAccent, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("DECRYPTED & SYNCED", fontSize = 10.sp, color = EmeraldAccent, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        // ORDINARY CHAT MESSAGE TEXT
                        Text(
                            text = decryptedText,
                            fontSize = 14.sp,
                            color = TextLight,
                            lineHeight = 18.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Dynamic decryption indicator
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (message.isAttachment && !message.isDownloaded && message.recipient == activeUser) Icons.Default.Lock else Icons.Default.LockOpen,
                                contentDescription = "E2EE Verified",
                                tint = if (message.isAttachment && !message.isDownloaded && message.recipient == activeUser) SecureGold else EmeraldAccent,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (message.isAttachment && !message.isDownloaded && message.recipient == activeUser) "AES-256 LOCKED" else "RSA-2048 E2EE",
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                color = if (message.isAttachment && !message.isDownloaded && message.recipient == activeUser) SecureGold else EmeraldAccent
                            )
                        }

                        Text(
                            text = "INFO",
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = TextMuted
                        )
                    }
                }
            }

            if (isSentByMe) {
                Spacer(modifier = Modifier.width(8.dp))
                // Profile icon for Sender (me)
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(CyanAccent.copy(alpha = 0.2f))
                        .padding(2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = activeUser.take(1).uppercase(),
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp,
                        color = CyanAccent,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // --- CRYPTOGRAPHIC DETAIL DRAWER (TRIGGERS ON CLICK) ---
        AnimatedVisibility(
            visible = showCipherDetail,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Card(
                modifier = Modifier
                    .widthIn(max = 300.dp)
                    .padding(vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = SlateDeepBg.copy(alpha = 0.85f)),
                border = BorderStroke(1.dp, GlassBorder),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        "END-TO-END CRYPTO PAYLOAD",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = SecureGold
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    CryptoMetadataItem("SENDER KEY", message.sender)
                    CryptoMetadataItem("RECIPIENT KEY", message.recipient)

                    Spacer(modifier = Modifier.height(4.dp))
                    Text("ENCRYPTED AES KEY (RSA CIPHERTEXT):", fontSize = 8.sp, color = TextMuted, fontFamily = FontFamily.Monospace)
                    Text(message.encryptedAesKey.take(64) + "...", fontSize = 8.sp, color = CyanAccent, fontFamily = FontFamily.Monospace, maxLines = 2, overflow = TextOverflow.Ellipsis)

                    Spacer(modifier = Modifier.height(4.dp))
                    Text("AES ENCRYPTION IV:", fontSize = 8.sp, color = TextMuted, fontFamily = FontFamily.Monospace)
                    Text(message.iv, fontSize = 8.sp, color = EmeraldAccent, fontFamily = FontFamily.Monospace)

                    Spacer(modifier = Modifier.height(4.dp))
                    Text("CIPHERTEXT PAYLOAD:", fontSize = 8.sp, color = TextMuted, fontFamily = FontFamily.Monospace)
                    Text(message.cipherText.take(128) + "...", fontSize = 8.sp, color = TextLight, fontFamily = FontFamily.Monospace, maxLines = 4, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun CryptoMetadataItem(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = TextMuted, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
        Text(value.uppercase(), color = TextLight, fontSize = 8.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
    }
}

// --- TAB 3: SECURE VAULT (FILES) ---
@Composable
fun VaultView(viewModel: SecureMessengerViewModel, isWideScreen: Boolean = false) {
    val messages by viewModel.allMessages.collectAsStateWithLifecycle()
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()

    var showSendPanel by remember { mutableStateOf(false) }
    var selectedTemplateIndex by remember { mutableStateOf(0) }
    var customFileName by remember { mutableStateOf("covert_brief.txt") }
    var customFileContent by remember { mutableStateOf("") }

    val templates = listOf(
        FileTemplate(
            name = "drone_blueprints.bin",
            display = "Drone Blueprints",
            desc = "TACTICAL DRONE DESIGN SYSTEM SCHEMATICS v3.2. Payload offsets: GPS Geneva: 46.2044 N, 6.1432 E."
        ),
        FileTemplate(
            name = "covert_briefing.txt",
            display = "Covert Briefing",
            desc = "Rendezvous scheduled at Safehouse Alpha. Maintain absolute radio silence. Standard emergency response triggers at 0600."
        ),
        FileTemplate(
            name = "vault_codes.json",
            display = "JSON Vault Codes",
            desc = "{\n  \"access_token\": \"OMEGA-6-SECURE\",\n  \"checksum\": \"sha256-e2e-rsa\",\n  \"clearance_level\": 5\n}"
        )
    )

    // Sync template text on selection
    LaunchedEffect(selectedTemplateIndex) {
        customFileName = templates[selectedTemplateIndex].name
        customFileContent = templates[selectedTemplateIndex].desc
    }

    val secureAttachments = remember(messages) {
        messages.filter { it.isAttachment }
    }

    val statusCard = @Composable {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            colors = CardDefaults.cardColors(containerColor = GlassBgStrong),
            border = BorderStroke(1.dp, GlassBorder),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "SECURE DOCUMENT VAULT",
                            color = SecureGold,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            "Cryptographically encrypted files",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.Folder,
                        contentDescription = "Vault",
                        tint = SecureGold,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Total Vault Files: ${secureAttachments.size}",
                    fontSize = 12.sp,
                    color = TextLight,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }

    val toggleButton = @Composable {
        Button(
            onClick = { showSendPanel = !showSendPanel },
            colors = ButtonDefaults.buttonColors(containerColor = if (showSendPanel) ErrorRed.copy(alpha = 0.25f) else IndigoPrimary),
            shape = RoundedCornerShape(14.dp),
            border = if (showSendPanel) BorderStroke(1.dp, ErrorRed) else null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = if (showSendPanel) Icons.Default.Warning else Icons.Default.AttachFile,
                contentDescription = "Toggle sending form",
                tint = if (showSendPanel) ErrorRed else Color.White
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (showSendPanel) "CLOSE TRANSMISSION MODAL" else "INITIALIZE SECURE FILE DISPATCH",
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = if (showSendPanel) ErrorRed else Color.White
            )
        }
    }

    val dispatchForm = @Composable {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = GlassBgStrong),
            border = BorderStroke(1.dp, GlassBorder),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "E2EE FILE DISPATCH CONTROLS",
                    color = CyanAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Select Template Row
                Text("SELECT DISPATCH TEMPLATE:", fontSize = 10.sp, color = TextMuted, fontFamily = FontFamily.Monospace)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    templates.forEachIndexed { idx, t ->
                        val active = idx == selectedTemplateIndex
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) IndigoPrimary.copy(alpha = 0.2f) else Color.Transparent)
                                .border(1.dp, if (active) IndigoPrimary else GlassBorder, RoundedCornerShape(8.dp))
                                .clickable { selectedTemplateIndex = idx }
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = t.display,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = if (active) IndigoLight else TextLight,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // File name input
                Text("VIRTUAL FILENAME:", fontSize = 10.sp, color = TextMuted, fontFamily = FontFamily.Monospace)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = customFileName,
                    onValueChange = { customFileName = it },
                    textStyle = androidx.compose.ui.text.TextStyle(color = TextLight, fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanAccent,
                        unfocusedBorderColor = TextMuted.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                // File contents
                Text("SECURE PLAINTEXT CONTENTS:", fontSize = 10.sp, color = TextMuted, fontFamily = FontFamily.Monospace)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = customFileContent,
                    onValueChange = { customFileContent = it },
                    textStyle = androidx.compose.ui.text.TextStyle(color = TextLight, fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanAccent,
                        unfocusedBorderColor = TextMuted.copy(alpha = 0.5f)
                    ),
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))

                // SEND BUTTON
                Button(
                    onClick = {
                        if (customFileName.isNotBlank() && customFileContent.isNotBlank()) {
                            viewModel.sendSecureFile(customFileName, customFileContent)
                            showSendPanel = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyanAccent),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = SlateDarkBg)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ENCRYPT & TRANSMIT FILE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SlateDarkBg, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }

    if (isWideScreen) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Left column: Info Status & Dispatch Controls
            Column(
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                statusCard()
                toggleButton()
                if (showSendPanel) {
                    dispatchForm()
                }
            }

            // Right column: DOCUMENT REGISTRY Files list
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "DOCUMENT REGISTRY",
                    color = TextMuted,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )

                if (secureAttachments.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = GlassBg),
                        border = BorderStroke(1.dp, GlassBorder)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "No files transferred inside this terminal session.",
                                color = TextMuted,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(secureAttachments) { fileMsg ->
                            FileAttachmentRegistryItem(
                                fileMsg = fileMsg,
                                activeUser = activeUser,
                                viewModel = viewModel
                            )
                        }
                        item {
                            Spacer(modifier = Modifier.height(24.dp))
                        }
                    }
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { statusCard() }
            item { toggleButton() }
            if (showSendPanel) {
                item { dispatchForm() }
            }
            item {
                Text(
                    "DOCUMENT REGISTRY",
                    color = TextMuted,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
            if (secureAttachments.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = GlassBg),
                        border = BorderStroke(1.dp, GlassBorder)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "No files transferred inside this terminal session.",
                                color = TextMuted,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(secureAttachments) { fileMsg ->
                    FileAttachmentRegistryItem(
                        fileMsg = fileMsg,
                        activeUser = activeUser,
                        viewModel = viewModel
                    )
                }
            }
            item {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
fun FileAttachmentRegistryItem(
    fileMsg: MessageEntity,
    activeUser: String,
    viewModel: SecureMessengerViewModel
) {
    var expandedViewer by remember { mutableStateOf(false) }

    val hasReadPermission = fileMsg.recipient == activeUser || fileMsg.sender == activeUser

    val decryptedContent = remember(fileMsg, activeUser) {
        if (hasReadPermission && (fileMsg.isDownloaded || fileMsg.sender == activeUser)) {
            viewModel.decryptMessageText(fileMsg)
        } else {
            "ENCRYPTED_DATA_LOCK"
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { if (fileMsg.isDownloaded || fileMsg.sender == activeUser) expandedViewer = !expandedViewer },
        colors = CardDefaults.cardColors(containerColor = GlassBg),
        border = BorderStroke(1.dp, if (expandedViewer) EmeraldBorderAccent else GlassBorder),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (fileMsg.isDownloaded || fileMsg.sender == activeUser) Icons.Default.Description else Icons.Default.Lock,
                        contentDescription = "File Status",
                        tint = if (fileMsg.isDownloaded || fileMsg.sender == activeUser) EmeraldAccent else SecureGold,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = fileMsg.fileName ?: "unknown_file.bin",
                            color = TextLight,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "FROM: ${fileMsg.sender.uppercase()}  |  TO: ${fileMsg.recipient.uppercase()}",
                            color = TextMuted,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // Checksum Tag
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(SlateDeepBg)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "SHA-256: " + (fileMsg.fileChecksum?.take(6) ?: "N/A").uppercase(),
                        color = EmeraldAccent,
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Permissions block
            if (!hasReadPermission) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(ErrorRed.copy(alpha = 0.1f))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Warning, contentDescription = "No keys", tint = ErrorRed, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "DECRYPTION BLOCKED: This session key belongs only to ${fileMsg.recipient}.",
                        fontSize = 10.sp,
                        color = ErrorRed,
                        fontFamily = FontFamily.Monospace
                    )
                }
            } else if (!fileMsg.isDownloaded && fileMsg.sender != activeUser) {
                // Decrypt / Download Action
                var isDownloading by remember { mutableStateOf(false) }
                Button(
                    onClick = {
                        isDownloading = true
                        viewModel.downloadAndDecryptFile(fileMsg.id) {
                            isDownloading = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSolid),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isDownloading
                ) {
                    if (isDownloading) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.CloudDownload, contentDescription = "Sync", tint = Color.White, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("DOWNLOAD & CRYPTO-DECRYPT", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White, fontFamily = FontFamily.Monospace)
                    }
                }
            } else {
                // Decrypted & click to toggle view hint
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, contentDescription = "Unlocked", tint = EmeraldAccent, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("DECRYPTED SECURE COPY", fontSize = 10.sp, color = EmeraldAccent, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = if (expandedViewer) "CLICK TO COLLAPSE" else "CLICK TO READ FILE",
                        fontSize = 9.sp,
                        color = TextMuted,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            // Expanded Viewer Drawer
            AnimatedVisibility(
                visible = expandedViewer,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Spacer(modifier = Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(SlateDeepBg)
                        .border(1.dp, GlassBorder, RoundedCornerShape(8.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        "FILE TERMINAL OUTPUT (PLAINTEXT):",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = CyanAccent
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = decryptedContent,
                        color = EmeraldAccent,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = TextMuted.copy(alpha = 0.2f))
                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "INTEGRITY SIGNATURE: ${fileMsg.fileChecksum}",
                        color = TextMuted,
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

data class FileTemplate(
    val name: String,
    val display: String,
    val desc: String
)

// --- 3. CUSTOM Material 3 BOTTOM NAVIGATION ---
@Composable
fun SecureBottomNav(
    currentTab: Tab,
    onTabSelected: (Tab) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        colors = CardDefaults.cardColors(containerColor = GlassBgStrong),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, GlassBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SecureNavItem(
                icon = Icons.Default.Shield,
                label = "VPN Tunnel",
                isActive = currentTab == Tab.VPN,
                onClick = { onTabSelected(Tab.VPN) }
            )
            SecureNavItem(
                icon = Icons.Default.Chat,
                label = "E2EE Chat",
                isActive = currentTab == Tab.CHAT,
                onClick = { onTabSelected(Tab.CHAT) }
            )
            SecureNavItem(
                icon = Icons.Default.Folder,
                label = "Vault Files",
                isActive = currentTab == Tab.VAULT,
                onClick = { onTabSelected(Tab.VAULT) }
            )
        }
    }
}

@Composable
fun SecureNavItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val duration = 250
    val activeBgColor = CyanAccent.copy(alpha = 0.12f)
    val color = if (isActive) CyanAccent else TextMuted

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isActive) activeBgColor else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = color,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                color = color,
                fontSize = 10.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}
